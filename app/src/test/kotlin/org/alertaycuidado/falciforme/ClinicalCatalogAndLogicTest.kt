package org.alertaycuidado.falciforme

import kotlinx.serialization.json.Json
import org.alertaycuidado.falciforme.data.backup.LocalBackupManager
import org.alertaycuidado.falciforme.data.backup.LocalBackupManager.toDto
import org.alertaycuidado.falciforme.data.backup.LocalBackupPayload
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.ReminderCategory
import org.alertaycuidado.falciforme.data.local.ReminderFrequency
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.data.local.VaccineControlRecord
import org.alertaycuidado.falciforme.data.local.VaccineRecordCategory
import org.alertaycuidado.falciforme.data.remote.Phase3ConnectivityRepository
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.domain.LabChartMetric
import org.alertaycuidado.falciforme.domain.Phase2ClinicalTools
import org.alertaycuidado.falciforme.domain.Phase3ClinicalEvaluator
import org.alertaycuidado.falciforme.domain.Phase4LabGuidanceEngine
import org.alertaycuidado.falciforme.domain.SosCoordinates
import org.alertaycuidado.falciforme.model.EmergencyCatalog
import org.alertaycuidado.falciforme.model.MedicationsCatalog
import org.alertaycuidado.falciforme.model.NewsFeedCatalog
import org.alertaycuidado.falciforme.model.NutritionAndRemediesCatalog
import org.alertaycuidado.falciforme.model.StagesClimateTravelCatalog
import org.alertaycuidado.falciforme.model.WeatherAltitudeSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.TimeZone

class ClinicalCatalogAndLogicTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private fun readClinicalAsset(fileName: String): String {
        val candidates = listOf(
            File("src/main/assets/clinical/$fileName"),
            File("app/src/main/assets/clinical/$fileName")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("No se encontró el archivo clínico offline: $fileName (cwd=${File(".").absolutePath})")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun emergencyCatalogJson_loadsAllRedYellowSpleenAndDoctorData() {
        val catalog = json.decodeFromString<EmergencyCatalog>(
            readClinicalAsset("emergencias_y_semaforo.json")
        )
        assertTrue(catalog.disclaimer.isNotBlank())
        assertTrue(catalog.sosConfig.voiceScriptTemplate.contains("{SPOKEN_NUMBER}"))
        assertTrue(catalog.countries.size >= 9)
        assertTrue(catalog.redAlerts.size >= 14)
        assertTrue(catalog.yellowAlerts.size >= 7)
        assertEquals(9, catalog.spleenPalpationSteps.size)
        assertTrue(catalog.thrombosisGuide.comparisonRows.isNotEmpty())
        assertTrue(catalog.doctorGuidelines.size >= 7)
    }

    @Test
    fun medicationsCatalogJson_loadsAllCategoriesIncludingBeyfortusOxbrytaAndCasgevy() {
        val catalog = json.decodeFromString<MedicationsCatalog>(
            readClinicalAsset("medicamentos_y_vacunas.json")
        )
        assertTrue(catalog.medications.isNotEmpty())
        val allNames = catalog.medications.joinToString(" | ") {
            "${it.genericNameDci} ${it.commercialNamesLatAm}"
        }.lowercase()
        assertTrue(allNames.contains("beyfortus"))
        assertTrue(allNames.contains("hidroxiurea"))
        assertTrue(allNames.contains("casgevy"))
        assertTrue(allNames.contains("oxbryta"))
        assertTrue(allNames.contains("etavopivat"))
        assertTrue(allNames.contains("mitapivat"))
        assertTrue(catalog.safeTransfusionPrinciples.isNotEmpty())
        assertTrue(catalog.regulatoryAgenciesLatAm.size >= 5)
    }

    @Test
    fun nutritionCatalogJson_loadsAll30RemediesAndFoodSafetyRules() {
        val catalog = json.decodeFromString<NutritionAndRemediesCatalog>(
            readClinicalAsset("nutricion_y_remedios.json")
        )
        assertTrue(catalog.metabolismCards.isNotEmpty())
        assertTrue(catalog.nutrientsAndFoods.size >= 6)
        assertEquals(6, catalog.foodSafetyRules.size)
        assertEquals(30, catalog.remediesTrafficLight.size)
        assertEquals(10, catalog.remediesTrafficLight.count { it.level == "VERDE" })
        assertEquals(10, catalog.remediesTrafficLight.count { it.level == "AMARILLO" })
        assertEquals(10, catalog.remediesTrafficLight.count { it.level == "ROJO" })
    }

    @Test
    fun stagesClimateTravelCatalogJson_loadsStagesGenotypesAltitudeAndChecklist() {
        val catalog = json.decodeFromString<StagesClimateTravelCatalog>(
            readClinicalAsset("etapas_clima_y_viajes.json")
        )
        assertEquals(5, catalog.genotypes.size)
        assertEquals(6, catalog.lifeStages.size)
        assertEquals(4, catalog.punnettSquares.size)
        assertTrue(catalog.altitudeGuide.cities.size >= 8)
        assertTrue(catalog.travelGuide.carryOnChecklist.isNotEmpty())
    }

    @Test
    fun hydrationCalculator_handlesInfantAndStandardWeights() {
        val infant = ClinicalCalculators.calculateHydration(weightKg = 6.0, isUnderSixMonths = true)
        assertTrue(infant.isInfantMilkOnly)

        val w10 = ClinicalCalculators.calculateHydration(weightKg = 10.0, isUnderSixMonths = false)
        assertFalse(w10.isInfantMilkOnly)
        assertEquals(1000, w10.normalMinMl)
        assertEquals(1400, w10.normalMaxMl)
        assertEquals(1400, w10.specialMinMl)
        assertEquals(1680, w10.specialMaxMl)

        val w25 = ClinicalCalculators.calculateHydration(weightKg = 25.0, isUnderSixMonths = false)
        assertEquals(1560, w25.normalMinMl)
        assertEquals(2640, w25.specialMaxMl)

        val w65 = ClinicalCalculators.calculateHydration(weightKg = 65.0, isUnderSixMonths = false)
        assertEquals(2520, w65.normalMinMl)
        assertEquals(4200, w65.specialMaxMl)
    }

    @Test
    fun transfusionRiskWindow_detects21DayDhtrWindowCorrectly() {
        val day9 = ClinicalCalculators.evaluateTransfusionRiskWindow(
            lastTransfusionDateIso = "2026-12-08",
            referenceDateIso = "2026-12-17"
        )
        assertNotNull(day9)
        assertEquals(9L, day9!!.daysSinceTransfusion)
        assertTrue(day9.isWithin21Days)
        assertTrue(day9.isPeakWindow4To21Days)

        val day2 = ClinicalCalculators.evaluateTransfusionRiskWindow(
            lastTransfusionDateIso = "2026-12-15",
            referenceDateIso = "2026-12-17"
        )
        assertNotNull(day2)
        assertTrue(day2!!.isWithin21Days)
        assertFalse(day2.isPeakWindow4To21Days)

        val day30 = ClinicalCalculators.evaluateTransfusionRiskWindow(
            lastTransfusionDateIso = "2026-11-17",
            referenceDateIso = "2026-12-17"
        )
        assertNotNull(day30)
        assertFalse(day30!!.isWithin21Days)

        assertNull(ClinicalCalculators.evaluateTransfusionRiskWindow("fecha-invalida", "2026-12-17"))
    }

    @Test
    fun sosMessage_includesGoogleMapsLinkAndNoIceWarning() {
        val profile = PatientProfile(
            nameOrInitials = "S. R.",
            ageYears = "6",
            genotype = "HbSS",
            baselineHbGdl = "8.1",
            allergies = "Penicilina"
        )
        val withCoords = Phase2ClinicalTools.buildSosEmergencyMessage(
            profile = profile,
            coordinates = SosCoordinates(19.432608, -99.133209, accuracyMeters = 18, ageMinutes = 0)
        )
        assertTrue(withCoords.contains("https://maps.google.com/?q=19.432608,-99.133209"))
        assertTrue(withCoords.contains("NUNCA aplicar hielo"))
        assertTrue(withCoords.contains("HbSS"))

        val withoutCoords = Phase2ClinicalTools.buildSosEmergencyMessage(profile, null)
        assertTrue(withoutCoords.contains("GPS no disponible"))
        assertTrue(withoutCoords.contains("NUNCA aplicar hielo"))
    }

    @Test
    fun whatsAppPhoneNormalization_handlesLatAmCodes() {
        assertEquals("525512345678", Phase2ClinicalTools.normalizeWhatsAppPhone("55 1234 5678", "MX"))
        assertEquals("573001234567", Phase2ClinicalTools.normalizeWhatsAppPhone("300 123 4567", "CO"))
        assertEquals("5215512345678", Phase2ClinicalTools.normalizeWhatsAppPhone("+52 1 55 1234 5678", "MX"))
        assertEquals("", Phase2ClinicalTools.normalizeWhatsAppPhone("   ", "MX"))
    }

    @Test
    fun painDiary_detectsFacesAndRedAlertZones() {
        assertEquals("😊", Phase2ClinicalTools.painFaceForIntensity(0).first)
        assertEquals("😭", Phase2ClinicalTools.painFaceForIntensity(10).first)
        assertNotNull(Phase2ClinicalTools.highRiskPainWarningForZone("Pecho / Costillas"))
        assertNotNull(Phase2ClinicalTools.highRiskPainWarningForZone("Cabeza"))
        assertNotNull(Phase2ClinicalTools.highRiskPainWarningForZone("Abdomen / Bazo"))
        assertNull(Phase2ClinicalTools.highRiskPainWarningForZone("Piernas / Rodillas"))
    }

    @Test
    fun reminderTrigger_computesDailySpecificAndAnnualSchedules() {
        val tz = TimeZone.getTimeZone("UTC")
        val nowCal = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 17, 10, 0, 0)
        }
        val nowMillis = nowCal.timeInMillis

        // Diario más tarde hoy -> mismo día 20:30
        val sameDay = Phase2ClinicalTools.computeNextReminderTriggerMillis(
            frequency = ReminderFrequency.DAILY,
            hour = 20,
            minute = 30,
            targetDateIso = "",
            nowMillis = nowMillis,
            timeZone = tz
        )!!
        val checkCal = Calendar.getInstance(tz).apply { timeInMillis = sameDay }
        assertEquals(17, checkCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(20, checkCal.get(Calendar.HOUR_OF_DAY))

        // Diario ya pasado hoy -> día siguiente 08:00
        val nextDay = Phase2ClinicalTools.computeNextReminderTriggerMillis(
            frequency = ReminderFrequency.DAILY,
            hour = 8,
            minute = 0,
            targetDateIso = "",
            nowMillis = nowMillis,
            timeZone = tz
        )!!
        checkCal.timeInMillis = nextDay
        assertEquals(18, checkCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, checkCal.get(Calendar.HOUR_OF_DAY))

        // Fecha específica pasada -> null; futura -> programada
        assertNull(
            Phase2ClinicalTools.computeNextReminderTriggerMillis(
                frequency = ReminderFrequency.SPECIFIC_DATE,
                hour = 9,
                minute = 0,
                targetDateIso = "2026-12-10",
                nowMillis = nowMillis,
                timeZone = tz
            )
        )
        assertNotNull(
            Phase2ClinicalTools.computeNextReminderTriggerMillis(
                frequency = ReminderFrequency.SPECIFIC_DATE,
                hour = 9,
                minute = 0,
                targetDateIso = "2026-12-25",
                nowMillis = nowMillis,
                timeZone = tz
            )
        )

        // Fecha anual ya pasada en 2026 -> 2027
        val nextAnnual = Phase2ClinicalTools.computeNextReminderTriggerMillis(
            frequency = ReminderFrequency.ANNUAL_DATE,
            hour = 10,
            minute = 0,
            targetDateIso = "2024-03-15",
            nowMillis = nowMillis,
            timeZone = tz
        )!!
        checkCal.timeInMillis = nextAnnual
        assertEquals(2027, checkCal.get(Calendar.YEAR))
        assertEquals(Calendar.MARCH, checkCal.get(Calendar.MONTH))
        assertEquals(15, checkCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun newsCatalogJson_loadsVerifiedArticlesAndMatchesRemoteTemplate() {
        val assetNews = json.decodeFromString<NewsFeedCatalog>(
            readClinicalAsset("noticias_y_avances.json")
        )
        assertTrue(assetNews.antiFraudBanner.isNotBlank())
        assertTrue(assetNews.articles.size >= 8)
        assertTrue(assetNews.articles.all { it.title.isNotBlank() && it.summary.isNotBlank() && it.source.isNotBlank() })
        val titlesJoined = assetNews.articles.joinToString(" | ") { it.title }.lowercase()
        assertTrue(titlesJoined.contains("casgevy"))
        assertTrue(titlesJoined.contains("oxbryta"))
        assertTrue(titlesJoined.contains("beyfortus"))
        assertTrue(titlesJoined.contains("oms"))

        val startArticle = assetNews.articles.first { it.id == "news_start_larginine_er_2026" }
        assertTrue(startArticle.summary.contains("futilidad"))
        assertTrue(startArticle.summary.contains("NO es un tratamiento estándar"))

        assertTrue(
            Phase3ConnectivityRepository.OFFICIAL_NEWS_FEED_URL.startsWith(
                "https://raw.githubusercontent.com/ralejandro797-svg/Falciformeapp/"
            )
        )
        assertTrue(Phase3ClinicalEvaluator.isValidHttpsFeedUrl(Phase3ConnectivityRepository.OFFICIAL_NEWS_FEED_URL))
        assertTrue(Phase3ClinicalEvaluator.isValidHttpsFeedUrl(Phase3ConnectivityRepository.OFFICIAL_NEWS_FEED_ROOT_FALLBACK_URL))

        val templateFile = listOf(
            File("remote_feed_template/noticias_falciforme.json"),
            File("../remote_feed_template/noticias_falciforme.json")
        ).firstOrNull { it.exists() }
        assertNotNull(templateFile)
        val templateNews = json.decodeFromString<NewsFeedCatalog>(templateFile!!.readText(Charsets.UTF_8))
        assertEquals(assetNews.articles.size, templateNews.articles.size)
        assertEquals(startArticle.summary, templateNews.articles.first { it.id == "news_start_larginine_er_2026" }.summary)
    }

    @Test
    fun weatherAltitudeEvaluator_detectsHighAltitudeColdHeatAndSafeWeather() {
        val bogotaCold = WeatherAltitudeSnapshot(
            locationLabel = "Bogotá, Colombia",
            latitude = 4.711,
            longitude = -74.072,
            elevationMeters = 2640.0,
            currentTempC = 8.5,
            apparentTempC = 6.0,
            humidityPct = 78,
            windSpeedKmh = 20.0,
            todayMinC = 5.0,
            todayMaxC = 19.0,
            tomorrowMinC = 6.0,
            tomorrowMaxC = 18.0,
            rainProbMaxPct = 40,
            fetchedAtLabel = "2026-12-17 21:00"
        )
        val evalCold = Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(bogotaCold)
        assertEquals("ROJO", evalCold.overallLevel)
        assertTrue(evalCold.alerts.any { it.title.contains("Gran Altitud") })
        assertTrue(evalCold.alerts.any { it.title.contains("Frío") })
        assertTrue(evalCold.alerts.any { it.title.contains("Cambio Brusco") })

        val hotSeaLevel = bogotaCold.copy(
            locationLabel = "Veracruz, México",
            elevationMeters = 10.0,
            currentTempC = 34.0,
            apparentTempC = 38.0,
            todayMinC = 26.0,
            todayMaxC = 36.0,
            tomorrowMinC = 26.0
        )
        val evalHot = Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(hotSeaLevel)
        assertEquals("ROJO", evalHot.overallLevel)
        assertTrue(evalHot.alerts.any { it.title.contains("Calor Extremo") })

        val mildSafe = bogotaCold.copy(
            locationLabel = "Lima, Perú",
            elevationMeters = 150.0,
            currentTempC = 21.0,
            apparentTempC = 21.0,
            todayMinC = 18.0,
            todayMaxC = 24.0,
            tomorrowMinC = 18.0,
            windSpeedKmh = 10.0,
            rainProbMaxPct = 10
        )
        val evalSafe = Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(mildSafe)
        assertEquals("VERDE", evalSafe.overallLevel)

        // CDMX (2,240 m) con madrugada de 7.5 °C: sin aclimatación -> AMARILLO (no ROJO falso por 7.5 °C)
        val cdmxWinterMorning = bogotaCold.copy(
            locationLabel = "Ciudad de México, México",
            elevationMeters = 2240.0,
            currentTempC = 19.0,
            apparentTempC = 18.5,
            todayMinC = 7.5,
            todayMaxC = 22.0,
            tomorrowMinC = 8.0,
            windSpeedKmh = 10.0,
            rainProbMaxPct = 10
        )
        val evalCdmxTraveler = Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(cdmxWinterMorning, homeAltitudeMeters = null)
        assertEquals("AMARILLO", evalCdmxTraveler.overallLevel)

        // Residente aclimatado a 2,240 m con clima templado -> VERDE (sin alerta de viaje diaria)
        val cdmxMild = cdmxWinterMorning.copy(todayMinC = 14.0, tomorrowMinC = 14.0, todayMaxC = 22.0)
        val evalCdmxResident = Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(cdmxMild, homeAltitudeMeters = 2240.0)
        assertEquals("VERDE", evalCdmxResident.overallLevel)
        assertTrue(evalCdmxResident.alerts.any { it.title.contains("Aclimatada") })

        // Residente de CDMX (2,240 m) que sube a La Paz (3,640 m, > +300 m) -> ROJO por gran ascenso
        val laPazTrip = cdmxMild.copy(locationLabel = "La Paz, Bolivia", elevationMeters = 3640.0)
        val evalLaPazTrip = Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(laPazTrip, homeAltitudeMeters = 2240.0)
        assertEquals("ROJO", evalLaPazTrip.overallLevel)
        assertTrue(evalLaPazTrip.alerts.any { it.title.contains("Gran Altitud") })
    }

    @Test
    fun openMeteoParsers_andHttpsValidator_workCorrectly() {
        assertTrue(Phase3ClinicalEvaluator.isValidHttpsFeedUrl("https://raw.githubusercontent.com/org/repo/main/noticias.json"))
        assertFalse(Phase3ClinicalEvaluator.isValidHttpsFeedUrl("http://insecure.example.com/noticias.json"))
        assertFalse(Phase3ClinicalEvaluator.isValidHttpsFeedUrl("not a url"))

        val forecastJson = """
            {
              "latitude": 19.4375,
              "longitude": -99.125,
              "elevation": 2240.0,
              "current": {
                "temperature_2m": 15.2,
                "apparent_temperature": 13.8,
                "relative_humidity_2m": 55,
                "wind_speed_10m": 12.4
              },
              "daily": {
                "temperature_2m_max": [22.5, 21.0],
                "temperature_2m_min": [8.1, 7.4],
                "precipitation_probability_max": [15, 20]
              }
            }
        """.trimIndent()
        val parsedForecast = Phase3ClinicalEvaluator.parseOpenMeteoForecastJson(
            rawJson = forecastJson,
            locationLabel = "Ciudad de México, México",
            fetchedAtLabel = "2026-12-17 21:10"
        )
        assertEquals(2240.0, parsedForecast.elevationMeters, 0.01)
        assertEquals(15.2, parsedForecast.currentTempC, 0.01)
        assertEquals(7.4, parsedForecast.tomorrowMinC!!, 0.01)

        val geoJson = """
            {
              "results": [
                {"name": "Oaxaca de Juárez", "latitude": 17.0654, "longitude": -96.7236, "country": "México", "admin1": "Oaxaca"}
              ]
            }
        """.trimIndent()
        val cities = Phase3ClinicalEvaluator.parseOpenMeteoGeocodingJson(geoJson)
        assertEquals(1, cities.size)
        assertEquals("Oaxaca de Juárez, Oaxaca, México", cities.first().displayLabel)
    }

    @Test
    fun phase4NumberParsers_handleThousandsCommasDecimalCommasAndShortUnits() {
        assertEquals(1200.0, Phase4LabGuidanceEngine.parseLabNumber("1,200")!!, 0.01)
        assertEquals(8.2, Phase4LabGuidanceEngine.parseLabNumber("8,2 g/dL")!!, 0.01)
        assertEquals(1250.5, Phase4LabGuidanceEngine.parseLabNumber("1,250.5")!!, 0.01)

        val ancShort = Phase4LabGuidanceEngine.parseNormalizedAncPerUl("1.2")!!
        assertEquals(1200.0, ancShort.first, 0.01)
        assertTrue(ancShort.second)

        val ancAbsolute = Phase4LabGuidanceEngine.parseNormalizedAncPerUl("2,400 /uL")!!
        assertEquals(2400.0, ancAbsolute.first, 0.01)
        assertFalse(ancAbsolute.second)

        val pltShort = Phase4LabGuidanceEngine.parseNormalizedPlateletsPerUl("75")!!
        assertEquals(75000.0, pltShort.first, 0.01)
        assertTrue(pltShort.second)

        val pltAbs = Phase4LabGuidanceEngine.parseNormalizedPlateletsPerUl("180,000")!!
        assertEquals(180000.0, pltAbs.first, 0.01)
        assertFalse(pltAbs.second)
    }

    @Test
    fun phase4Guidance_detectsSharpHbDropFerritinOverloadAndAncThresholds() {
        val baseProfile = PatientProfile(
            genotype = "HbSS",
            baselineHbGdl = "8.2",
            dailyMedications = "Hidroxiurea 300 mg/día · Ácido fólico"
        )

        val criticalLabs = listOf(
            LabResultRecord(
                id = 2,
                testDate = "2026-12-17",
                hbGdl = "6.0",
                reticulocytesPct = "1.2",
                ancNeutrophils = "0.85",
                platelets = "150",
                ferritinNgMl = "1480"
            ),
            LabResultRecord(
                id = 1,
                testDate = "2026-10-01",
                hbGdl = "8.1",
                ferritinNgMl = "1350"
            )
        )
        val criticalGuidance = Phase4LabGuidanceEngine.evaluateLabGuidance(
            profile = baseProfile,
            labs = criticalLabs,
            totalTransfusedUnits = 12,
            riskWindow = null
        )
        assertEquals("ROJO", criticalGuidance.overallLevel)
        assertTrue(criticalGuidance.insights.any { it.id == "hb_sharp_drop" && it.level == "ROJO" })
        assertTrue(criticalGuidance.insights.any { it.id == "ferritin_overload_watch" && it.level == "AMARILLO" })
        assertTrue(criticalGuidance.insights.any { it.id == "cytopenia_alert" && it.level == "ROJO" })

        val stableLabs = listOf(
            LabResultRecord(
                id = 3,
                testDate = "2026-12-17",
                hbGdl = "8.4",
                ancNeutrophils = "2400",
                platelets = "210",
                ferritinNgMl = "450"
            )
        )
        val stableGuidance = Phase4LabGuidanceEngine.evaluateLabGuidance(
            profile = baseProfile,
            labs = stableLabs,
            totalTransfusedUnits = 2,
            riskWindow = null
        )
        assertEquals("VERDE", stableGuidance.overallLevel)
        assertTrue(stableGuidance.insights.any { it.id == "hb_stable" })
        assertTrue(stableGuidance.insights.any { it.id == "hydroxyurea_anc_safe" })
    }

    @Test
    fun phase4TrendSeries_ordersPointsChronologicallyAndIncludesBaseline() {
        val profile = PatientProfile(baselineHbGdl = "8.2")
        val labs = listOf(
            LabResultRecord(id = 3, testDate = "2026-12-10", hbGdl = "8.5", ferritinNgMl = "1100"),
            LabResultRecord(id = 1, testDate = "2026-08-05", hbGdl = "7.9", ferritinNgMl = "800"),
            LabResultRecord(id = 2, testDate = "2026-10-15", hbGdl = "8.1", ferritinNgMl = "950")
        )
        val hbSeries = Phase4LabGuidanceEngine.buildTrendSeries(LabChartMetric.HEMOGLOBIN, labs, profile)
        assertEquals(3, hbSeries.points.size)
        assertEquals("2026-08-05", hbSeries.points[0].fullDateIso)
        assertEquals("2026-10-15", hbSeries.points[1].fullDateIso)
        assertEquals("2026-12-10", hbSeries.points[2].fullDateIso)
        assertEquals(8.2, hbSeries.primaryReferenceValue!!, 0.01)

        val ferrSeries = Phase4LabGuidanceEngine.buildTrendSeries(LabChartMetric.FERRITIN, labs, profile)
        assertEquals(1000.0, ferrSeries.primaryReferenceValue!!, 0.01)
    }

    @Test
    fun clinicalDateValidator_normalizesValidFormatsAndRejectsInvalidOrFutureDates() {
        val today = "2026-12-18"
        assertEquals("2026-12-18", ClinicalCalculators.normalizeValidClinicalDate("2026-12-18", false, today))
        assertEquals("2026-03-05", ClinicalCalculators.normalizeValidClinicalDate("2026-3-5", false, today))
        assertEquals("2026-12-15", ClinicalCalculators.normalizeValidClinicalDate("15/12/2026", false, today))
        assertEquals("2024-02-29", ClinicalCalculators.normalizeValidClinicalDate("2024-02-29", false, today))

        // Rechaza años bisiestos inexistentes, formatos ambiguos de 2 dígitos, textos o fechas futuras
        assertNull(ClinicalCalculators.normalizeValidClinicalDate("2026-02-29", false, today))
        assertNull(ClinicalCalculators.normalizeValidClinicalDate("15/12/26", false, today))
        assertNull(ClinicalCalculators.normalizeValidClinicalDate("ayer", false, today))
        assertNull(ClinicalCalculators.normalizeValidClinicalDate("2026-12-25", false, today))
        assertEquals("2026-12-25", ClinicalCalculators.normalizeValidClinicalDate("2026-12-25", true, today))
    }

    @Test
    fun generalNewsRssParser_extractsDeduplicatesClassifiesAndSortsItems() {
        val sampleRss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>Noticias falciformes</title>
                <item>
                  <title>Etavopivat avanza en ensayo clínico de anemia falciforme - MedNews</title>
                  <link>https://news.google.com/rss/articles/item-etavo</link>
                  <pubDate>Tue, 15 Dec 2026 14:26:14 GMT</pubDate>
                  <source url="https://mednews.example">MedNews</source>
                </item>
                <item>
                  <title>La terapia génica cura la anemia falciforme en un paciente - Genotipia</title>
                  <link>https://news.google.com/rss/articles/item-gen</link>
                  <pubDate>Sun, 20 Dec 2026 02:50:02 GMT</pubDate>
                  <source url="https://genotipia.example">Genotipia</source>
                </item>
                <item>
                  <title>La terapia génica cura la anemia falciforme en un paciente - OtraFuente</title>
                  <link>https://news.google.com/rss/articles/item-gen-dup</link>
                  <pubDate>Sun, 19 Dec 2026 02:50:02 GMT</pubDate>
                  <source url="https://otra.example">OtraFuente</source>
                </item>
                <item>
                  <title>Enlace inseguro que debe ignorarse - Blog</title>
                  <link>http://insecure.example/news</link>
                  <pubDate>Mon, 21 Dec 2026 10:00:00 GMT</pubDate>
                  <source url="http://insecure.example">Blog</source>
                </item>
                <item>
                  <title>Conmemoran el día mundial de la anemia falciforme - Diario</title>
                  <link>https://news.google.com/rss/articles/item-general</link>
                  <pubDate>Fri, 19 Jun 2026 07:00:00 GMT</pubDate>
                  <source url="https://diario.example">Diario</source>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val items = Phase3ClinicalEvaluator.parseGoogleNewsRssXml(sampleRss, maxItems = 10)
        // 5 entradas: 1 duplicada y 1 sin HTTPS => 3 válidas
        assertEquals(3, items.size)
        // Orden cronológico descendente
        assertEquals("2026-12-20", items[0].publishedDateIso)
        assertEquals("2026-12-15", items[1].publishedDateIso)
        assertEquals("2026-06-19", items[2].publishedDateIso)
        // Limpieza de sufijo " - Fuente"
        assertEquals("La terapia génica cura la anemia falciforme en un paciente", items[0].title)
        assertEquals("Genotipia", items[0].source)
        // Clasificación automática por tema
        assertTrue(items[0].topicTag.contains("Terapia Génica"))
        assertTrue(items[1].topicTag.contains("Medicamentos"))
        assertTrue(items[2].topicTag.contains("Noticias Generales"))
    }

    @Test
    fun birthDateAgeCalculator_computesMonthsYearsInfantAndRecommendedStage() {
        val refToday = "2026-12-21"

        val newborn = ClinicalCalculators.computeAgeFromBirthDate("2026-10-10", refToday)!!
        assertEquals(2, newborn.totalMonths)
        assertTrue(newborn.isUnderSixMonths)
        assertEquals("0_3_meses", newborn.recommendedStageId)
        assertEquals("2 meses", newborn.displayLabel)

        val infant9m = ClinicalCalculators.computeAgeFromBirthDate("2026-03-15", refToday)!!
        assertEquals(9, infant9m.totalMonths)
        assertFalse(infant9m.isUnderSixMonths)
        assertEquals("3_12_meses", infant9m.recommendedStageId)

        val child3y = ClinicalCalculators.computeAgeFromBirthDate("2023-06-01", refToday)!!
        assertEquals(3, child3y.years)
        assertEquals("1_5_anos", child3y.recommendedStageId)

        val teen15y = ClinicalCalculators.computeAgeFromBirthDate("2011-05-01", refToday)!!
        assertEquals(15, teen15y.years)
        assertEquals("adolescencia_13_17", teen15y.recommendedStageId)

        val adult25y = ClinicalCalculators.computeAgeFromBirthDate("2001-01-01", refToday)!!
        assertEquals(25, adult25y.years)
        assertEquals("adultez_18_mas", adult25y.recommendedStageId)

        // Fecha futura inválida
        assertNull(ClinicalCalculators.computeAgeFromBirthDate("2027-01-01", refToday))
    }

    @Test
    fun localBackupManager_roundTripSerializesAllRecordsCleanly() {
        val payload = LocalBackupPayload(
            schemaVersion = 1,
            exportedAtIso = "2026-12-21",
            profile = PatientProfile(
                nameOrInitials = "A.S.",
                birthDateIso = "2026-03-10",
                genotype = "HbSC",
                baselineHbGdl = "8.6"
            ).toDto(),
            labs = listOf(LabResultRecord(testDate = "2026-10-01", hbGdl = "8.4").toDto()),
            transfusions = listOf(TransfusionRecord(transfusionDate = "2026-12-01", transfusionType = "Simple", unitsCount = 1).toDto()),
            painEpisodes = listOf(PainEpisodeRecord(episodeDate = "2026-11-20", intensity = 5, bodyZone = "Manos / Pies / Dedos").toDto()),
            reminders = listOf(
                CareReminderRecord(
                    title = "Penicilina",
                    category = ReminderCategory.DAILY_MEDICATION,
                    frequency = ReminderFrequency.DAILY,
                    hour = 8,
                    minute = 0,
                    lastCompletedAt = "2026-12-21 08:02"
                ).toDto()
            ),
            vaccines = listOf(
                VaccineControlRecord(
                    vaccineName = "Beyfortus (nirsevimab)",
                    category = VaccineRecordCategory.VACCINE,
                    appliedDate = "2026-11-05",
                    isApplied = true
                ).toDto()
            ),
            checkedChecklistIds = listOf("travel_water", "travel_coat")
        )

        val encoded = LocalBackupManager.encodeBackupJson(payload)
        val decoded = LocalBackupManager.decodeBackupJson(encoded).getOrThrow()
        assertEquals("HbSC", decoded.profile.genotype)
        assertEquals("2026-03-10", decoded.profile.birthDateIso)
        assertEquals(1, decoded.labs.size)
        assertEquals(1, decoded.transfusions.size)
        assertEquals(1, decoded.painEpisodes.size)
        assertEquals(1, decoded.reminders.size)
        assertEquals("2026-12-21 08:02", decoded.reminders[0].lastCompletedAt)
        assertEquals(1, decoded.vaccines.size)
        assertEquals("Beyfortus (nirsevimab)", decoded.vaccines[0].vaccineName)
        assertEquals(2, decoded.checkedChecklistIds.size)
    }
}

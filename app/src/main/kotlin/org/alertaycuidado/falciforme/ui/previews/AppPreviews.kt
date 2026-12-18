package org.alertaycuidado.falciforme.ui.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.domain.Phase3ClinicalEvaluator
import org.alertaycuidado.falciforme.domain.TransfusionRiskWindow
import org.alertaycuidado.falciforme.model.ComparisonRow
import org.alertaycuidado.falciforme.model.DoctorGuidelineItem
import org.alertaycuidado.falciforme.model.DrinkItem
import org.alertaycuidado.falciforme.model.EmergencyCatalog
import org.alertaycuidado.falciforme.model.EmergencyCountry
import org.alertaycuidado.falciforme.model.HydrationGuide
import org.alertaycuidado.falciforme.model.NutritionAndRemediesCatalog
import org.alertaycuidado.falciforme.model.PalpationStep
import org.alertaycuidado.falciforme.model.RemedyEntry
import org.alertaycuidado.falciforme.model.SosConfig
import org.alertaycuidado.falciforme.model.ThrombosisComparisonGuide
import org.alertaycuidado.falciforme.model.TrafficLightAlert
import org.alertaycuidado.falciforme.model.WeatherAltitudeSnapshot
import org.alertaycuidado.falciforme.sos.SosAudioState
import org.alertaycuidado.falciforme.ui.screens.DoctorEmergencyOverlay
import org.alertaycuidado.falciforme.ui.screens.LabTrendsAndGuidancePanel
import org.alertaycuidado.falciforme.ui.screens.LiveWeatherAltitudeRadarPanel
import org.alertaycuidado.falciforme.ui.screens.NutritionAndRemediesScreen
import org.alertaycuidado.falciforme.ui.screens.PainEpisodeEntryForm
import org.alertaycuidado.falciforme.ui.screens.SosActiveOverlay
import org.alertaycuidado.falciforme.ui.screens.SosAndEmergencyScreen
import org.alertaycuidado.falciforme.ui.theme.AlertaYCuidadoFalciformeTheme

private val sampleProfile = PatientProfile(
    hasAcceptedDisclaimer = true,
    countryCode = "MX",
    nameOrInitials = "S. R.",
    ageYears = "6",
    weightKg = "21",
    genotype = "HbSS",
    baselineHbGdl = "8.1",
    baselineHbDate = "11/2026",
    bloodTypeAndPhenotype = "O+ · Rh C-, E-, Kell-",
    dailyMedications = "Hidroxiurea 300 mg/día · Ácido fólico",
    allergies = "Ninguna conocida",
    hematologistName = "Dra. Martínez (Hematología Pediátrica)",
    hematologistPhone = "5555551234",
    emergencyContactName = "R. Salinas",
    emergencyContactRelation = "Papá",
    emergencyContactPhone = "5555559876"
)

private val sampleCountry = EmergencyCountry(
    code = "MX",
    name = "México",
    flag = "🇲🇽",
    primaryNumber = "911",
    spokenNumber = "nueve uno uno",
    alternateInfo = "Cruz Roja: 065 / 911"
)

private val sampleEmergencyCatalog = EmergencyCatalog(
    disclaimer = "Guía educativa offline. No sustituye valoración médica.",
    sosConfig = SosConfig(
        voiceScriptTemplate = "Emergencia médica. Llame al {SPOKEN_NUMBER}.",
        doList = listOf("Abrigar al paciente", "Llamar a familiar o al 911"),
        dontList = listOf("NUNCA aplicar hielo ni agua fría"),
        lockScreenTip = "Configura tu Ficha Médica en Android."
    ),
    countries = listOf(sampleCountry),
    redAlerts = listOf(
        TrafficLightAlert(
            id = "fiebre",
            number = 1,
            title = "Fiebre >= 38.3 °C",
            summary = "Emergencia infecciosa por asplenia funcional.",
            whyDangerous = "Riesgo de sepsis por neumococo.",
            warningSigns = listOf("Temperatura >= 38.3 °C"),
            immediateActions = listOf("Ir de inmediato a Urgencias"),
            criticalDonts = listOf("No ocultar fiebre con analgésicos en casa"),
            source = "ASH / CDPH 2024"
        )
    ),
    yellowAlerts = listOf(
        TrafficLightAlert(
            id = "ictericia",
            number = 1,
            title = "Aumento de ictericia",
            summary = "Ojos o piel más amarillos de lo habitual.",
            whyDangerous = "Puede indicar mayor hemólisis o cálculo biliar.",
            warningSigns = listOf("Escleróticas más amarillas"),
            immediateActions = listOf("Llamar hoy a hematología"),
            criticalDonts = listOf("No dar remedios herbales"),
            source = "UCSF / CDPH 2024"
        )
    ),
    spleenIntroRule = "Practicar una vez al día cuando el niño esté sano.",
    spleenPalpationSteps = listOf(
        PalpationStep(1, "Lávese las manos", "Tibia las manos antes de tocar el abdomen.")
    ),
    thrombosisGuide = ThrombosisComparisonGuide(
        vasoOcclusionSummary = "Glóbulos en hoz taponan microvasos.",
        realThrombosisSummary = "Coágulos reales de fibrina y plaquetas.",
        triggers = listOf("Inmovilidad prolongada o vuelos largos"),
        comparisonRows = listOf(ComparisonRow("Zona", "Huesos/pulmón", "Una sola pierna / pulmón")),
        preventionTips = listOf("Mover tobillos y caminar cada hora"),
        ashAnticoagulationNote = "Requiere valoración hematológica."
    ),
    doctorGuidelines = listOf(
        DoctorGuidelineItem(
            number = 1,
            title = "Analgesia rápida (< 30 min)",
            bullets = listOf("No demorar control del dolor; considerar fentanilo intranasal si no hay IV.")
        )
    )
)

@Preview(showBackground = true)
@Composable
fun SosTabPreview() {
    AlertaYCuidadoFalciformeTheme {
        SosAndEmergencyScreen(
            catalog = sampleEmergencyCatalog,
            profile = sampleProfile,
            selectedCountry = sampleCountry,
            onSelectCountry = {},
            onSosHaptic = {},
            onActivateSos = {},
            onOpenDoctorScreen = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SosOverlayPreview() {
    AlertaYCuidadoFalciformeTheme {
        SosActiveOverlay(
            sosConfig = sampleEmergencyCatalog.sosConfig,
            profile = sampleProfile,
            country = sampleCountry,
            audioState = SosAudioState(
                isSilenced = false,
                isPlayingAlarmOrVoice = true,
                statusLabel = "Reproduciendo mensaje de auxilio por voz..."
            ),
            onSilenceSound = {},
            onRepeatVoice = {},
            onOpenDoctorScreen = {},
            onCloseSos = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DoctorCardPreview() {
    AlertaYCuidadoFalciformeTheme {
        DoctorEmergencyOverlay(
            profile = sampleProfile,
            lastTransfusion = TransfusionRecord(
                id = 1,
                transfusionDate = "2026-12-08",
                transfusionType = "Simple",
                unitsCount = 1
            ),
            transfusionRiskWindow = TransfusionRiskWindow(
                daysSinceTransfusion = 9,
                isWithin21Days = true,
                isPeakWindow4To21Days = true,
                lastDateFormatted = "2026-12-08"
            ),
            guidelines = sampleEmergencyCatalog.doctorGuidelines,
            onClose = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun HydrationRemediesPreview() {
    val sampleNutrition = NutritionAndRemediesCatalog(
        disclaimer = "Guía nutricional educativa.",
        metabolismCards = emptyList(),
        nutrientsAndFoods = emptyList(),
        foodSafetyRules = emptyList(),
        complicationDiets = emptyList(),
        sampleMenusLatAm = emptyList(),
        hydrationGuide = HydrationGuide(
            hyposthenuriaExplanation = "El riñón sigue orinando incluso con deshidratación.",
            safetyRules = listOf("Beber en sorbos constantes todo el día."),
            recommendedDrinks = listOf(DrinkItem("Agua natural", "Base diaria")),
            dehydratingDrinks = listOf(DrinkItem("Refrescos de cola", "Deshidratan"))
        ),
        remediesTrafficLight = listOf(
            RemedyEntry(
                id = "jamaica",
                number = 23,
                level = "ROJO",
                name = "Agua de jamaica concentrada abundante",
                explanationAndWhy = "Efecto diurético que acelera deshidratación.",
                safeUseOrDanger = "Evitar uso concentrado o diario."
            )
        )
    )
    AlertaYCuidadoFalciformeTheme {
        NutritionAndRemediesScreen(
            catalog = sampleNutrition,
            initialWeightKg = "21"
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PainDiaryPreview() {
    AlertaYCuidadoFalciformeTheme {
        PainEpisodeEntryForm(onAddPainEpisode = {})
    }
}

@Preview(showBackground = true)
@Composable
fun LiveWeatherRadarPreview() {
    val sampleSnapshot = WeatherAltitudeSnapshot(
        locationLabel = "Ciudad de México, México",
        latitude = 19.4326,
        longitude = -99.1332,
        elevationMeters = 2240.0,
        currentTempC = 14.0,
        apparentTempC = 12.5,
        humidityPct = 48,
        windSpeedKmh = 16.0,
        todayMinC = 7.5,
        todayMaxC = 22.0,
        tomorrowMinC = 8.0,
        tomorrowMaxC = 21.0,
        rainProbMaxPct = 10,
        fetchedAtLabel = "2026-12-17 21:00"
    )
    AlertaYCuidadoFalciformeTheme {
        LiveWeatherAltitudeRadarPanel(
            snapshot = sampleSnapshot,
            evaluation = Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(sampleSnapshot),
            isLoading = false,
            statusMessage = "Lectura de muestra",
            citySearchResults = emptyList(),
            onFetchByCoordinates = { _, _, _ -> },
            onSelectCity = {},
            onSearchCity = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LabTrendsAndGuidancePreview() {
    val sampleLabs = listOf(
        LabResultRecord(id = 1, testDate = "2026-06-10", hbGdl = "8.0", reticulocytesPct = "6.5", ancNeutrophils = "2300", ferritinNgMl = "780"),
        LabResultRecord(id = 2, testDate = "2026-09-12", hbGdl = "8.4", reticulocytesPct = "5.8", ancNeutrophils = "1950", ferritinNgMl = "960"),
        LabResultRecord(id = 3, testDate = "2026-11-20", hbGdl = "7.9", reticulocytesPct = "7.2", ancNeutrophils = "1400", ferritinNgMl = "1180"),
        LabResultRecord(id = 4, testDate = "2026-12-15", hbGdl = "8.3", reticulocytesPct = "5.5", ancNeutrophils = "2100", ferritinNgMl = "1120")
    )
    AlertaYCuidadoFalciformeTheme {
        LabTrendsAndGuidancePanel(
            profile = sampleProfile,
            labs = sampleLabs,
            totalTransfusedUnits = 12,
            riskWindow = null
        )
    }
}

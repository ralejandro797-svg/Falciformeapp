package org.alertaycuidado.falciforme.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.alertaycuidado.falciforme.model.EnvironmentalAlert
import org.alertaycuidado.falciforme.model.EnvironmentalEvaluation
import org.alertaycuidado.falciforme.model.GeneralNewsItem
import org.alertaycuidado.falciforme.model.LatAmPresetCity
import org.alertaycuidado.falciforme.model.NewsFeedCatalog
import org.alertaycuidado.falciforme.model.WeatherAltitudeSnapshot
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.min

/**
 * Evaluador clínico puro de Fase 3 para noticias y alertas ambientales (clima + altitud DEM)
 * sin dependencias del framework Android para poder probarse al 100% en JUnit.
 */
object Phase3ClinicalEvaluator {

    private val relaxedJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val presetCitiesLatAm: List<LatAmPresetCity> = listOf(
        LatAmPresetCity("Ciudad de México", "México", 19.4326, -99.1332),
        LatAmPresetCity("Toluca", "México", 19.2826, -99.6557),
        LatAmPresetCity("Puebla", "México", 19.0414, -98.2063),
        LatAmPresetCity("Guadalajara", "México", 20.6597, -103.3496),
        LatAmPresetCity("Monterrey", "México", 25.6866, -100.3161),
        LatAmPresetCity("Veracruz", "México", 19.1738, -96.1342),
        LatAmPresetCity("Cancún", "México", 21.1619, -86.8515),
        LatAmPresetCity("Bogotá", "Colombia", 4.7110, -74.0721),
        LatAmPresetCity("Medellín", "Colombia", 6.2442, -75.5812),
        LatAmPresetCity("Quito", "Ecuador", -0.1807, -78.4678),
        LatAmPresetCity("La Paz", "Bolivia", -16.4897, -68.1193),
        LatAmPresetCity("Lima", "Perú", -12.0464, -77.0428),
        LatAmPresetCity("Santiago", "Chile", -33.4489, -70.6693),
        LatAmPresetCity("Buenos Aires", "Argentina", -34.6037, -58.3816)
    )

    fun isValidHttpsFeedUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        val host = uri.host ?: return false
        return scheme == "https" && host.contains('.') && !host.startsWith('.')
    }

    fun mergeNewsCatalogs(seed: NewsFeedCatalog, remoteOrCached: NewsFeedCatalog?): NewsFeedCatalog {
        if (remoteOrCached == null || remoteOrCached.articles.isEmpty()) return seed
        val byId = LinkedHashMap<String, org.alertaycuidado.falciforme.model.NewsArticle>()
        seed.articles.forEach { byId[it.id] = it }
        remoteOrCached.articles.forEach { byId[it.id] = it }
        val sorted = byId.values.sortedByDescending { it.publishedDate }
        return NewsFeedCatalog(
            feedVersion = maxOf(seed.feedVersion, remoteOrCached.feedVersion),
            updatedAtIso = remoteOrCached.updatedAtIso.ifBlank { seed.updatedAtIso },
            antiFraudBanner = remoteOrCached.antiFraudBanner.ifBlank { seed.antiFraudBanner },
            articles = sorted
        )
    }

    fun parseOpenMeteoForecastJson(
        rawJson: String,
        locationLabel: String,
        fetchedAtLabel: String
    ): WeatherAltitudeSnapshot {
        val root = relaxedJson.parseToJsonElement(rawJson).jsonObject
        val lat = root["latitude"]?.jsonPrimitive?.doubleOrNull ?: 0.0
        val lon = root["longitude"]?.jsonPrimitive?.doubleOrNull ?: 0.0
        val elevation = root["elevation"]?.jsonPrimitive?.doubleOrNull ?: 0.0

        val current = root["current"]?.jsonObject
            ?: error("La respuesta meteorológica no incluye datos actuales.")
        val currentTemp = current["temperature_2m"]?.jsonPrimitive?.doubleOrNull
            ?: error("Falta temperatura actual.")
        val apparentTemp = current["apparent_temperature"]?.jsonPrimitive?.doubleOrNull ?: currentTemp
        val humidity = current["relative_humidity_2m"]?.jsonPrimitive?.intOrNull ?: 50
        val wind = current["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull ?: 0.0

        val daily = root["daily"]?.jsonObject
        val minArr = daily?.get("temperature_2m_min")?.jsonArray
        val maxArr = daily?.get("temperature_2m_max")?.jsonArray
        val rainArr = daily?.get("precipitation_probability_max")?.jsonArray

        val todayMin = minArr?.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: currentTemp
        val todayMax = maxArr?.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: currentTemp
        val tomorrowMin = minArr?.getOrNull(1)?.jsonPrimitive?.doubleOrNull
        val tomorrowMax = maxArr?.getOrNull(1)?.jsonPrimitive?.doubleOrNull
        val rainMax = rainArr?.getOrNull(0)?.jsonPrimitive?.intOrNull

        return WeatherAltitudeSnapshot(
            locationLabel = locationLabel,
            latitude = lat,
            longitude = lon,
            elevationMeters = elevation,
            currentTempC = currentTemp,
            apparentTempC = apparentTemp,
            humidityPct = humidity,
            windSpeedKmh = wind,
            todayMinC = todayMin,
            todayMaxC = todayMax,
            tomorrowMinC = tomorrowMin,
            tomorrowMaxC = tomorrowMax,
            rainProbMaxPct = rainMax,
            fetchedAtLabel = fetchedAtLabel
        )
    }

    fun parseOpenMeteoGeocodingJson(rawJson: String): List<LatAmPresetCity> {
        val root = relaxedJson.parseToJsonElement(rawJson).jsonObject
        val results = root["results"]?.jsonArray ?: return emptyList()
        return results.mapNotNull { elem ->
            val obj = elem.jsonObject
            val name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
            val lat = obj["latitude"]?.jsonPrimitive?.doubleOrNull
            val lon = obj["longitude"]?.jsonPrimitive?.doubleOrNull
            if (name.isEmpty() || lat == null || lon == null) return@mapNotNull null
            val admin1 = obj["admin1"]?.jsonPrimitive?.content?.trim().orEmpty()
            val country = obj["country"]?.jsonPrimitive?.content?.trim().orEmpty()
            val regionLabel = listOf(admin1, country).filter { it.isNotEmpty() }.joinToString(", ")
            LatAmPresetCity(
                name = name,
                country = regionLabel,
                latitude = lat,
                longitude = lon
            )
        }
    }

    fun evaluateWeatherAndAltitude(
        snapshot: WeatherAltitudeSnapshot,
        homeAltitudeMeters: Double? = null
    ): EnvironmentalEvaluation {
        val alerts = mutableListOf<EnvironmentalAlert>()

        // 1. Altitud sobre el nivel del mar (respetando si la persona ya está aclimatada aquí)
        val elevInt = snapshot.elevationMeters.toInt()
        val baseHomeAlt = homeAltitudeMeters
        val isAcclimatizedHere = baseHomeAlt != null &&
            snapshot.elevationMeters <= (baseHomeAlt + 300.0)

        if (baseHomeAlt != null && isAcclimatizedHere && snapshot.elevationMeters >= 1500.0) {
            val upperThreshold = (baseHomeAlt + 300.0).toInt()
            alerts.add(
                EnvironmentalAlert(
                    level = "VERDE",
                    title = "Altitud Habitual Aclimatada ($elevInt m s.n.m.)",
                    explanation = "Indicaste que vives a ~${baseHomeAlt.toInt()} m s.n.m., por lo que no se activa alerta aguda de viajero en tu ciudad. Si subes a un destino por encima de $upperThreshold m sí volverá a avisarte.",
                    actions = listOf(
                        "Mantén tu hidratación diaria fraccionada y abrigo habitual según la temperatura de hoy.",
                        "Si viajas a una ciudad más alta (>$upperThreshold m), consulta ese destino aquí antes de salir."
                    )
                )
            )
        } else {
            when {
                snapshot.elevationMeters >= 2500.0 -> {
                    alerts.add(
                        EnvironmentalAlert(
                            level = "ROJO",
                            title = "Gran Altitud ($elevInt m s.n.m.): Riesgo alto de hipoxia",
                            explanation = "A partir de 2,500 metros disminuye notablemente el oxígeno disponible, lo que favorece que los glóbulos rojos adopten forma de hoz, especialmente si vienes de baja altitud.",
                            actions = listOf(
                                "Si vives aquí de forma habitual y ya estás aclimatado, toca 'Vivo aquí' arriba para evitar alertas diarias innecesarias.",
                                "Si viajas desde nivel del mar o una ciudad más baja, consulta antes a tu hematólogo, evita ejercicio intenso las primeras 48–72 horas y duplica líquidos."
                            )
                        )
                    )
                }
                snapshot.elevationMeters >= 1500.0 -> {
                    alerts.add(
                        EnvironmentalAlert(
                            level = "AMARILLO",
                            title = "Altitud Moderada-Alta ($elevInt m s.n.m.): Precaución al viajar",
                            explanation = "Entre 1,500 y 2,499 m (como CDMX, Puebla, Medellín o Guadalajara alta) los viajeros no aclimatados pueden experimentar menor oxigenación en los primeros días.",
                            actions = listOf(
                                "Si vives aquí y ya estás aclimatado, toca 'Vivo aquí' arriba para marcar tu altitud habitual.",
                                "Si vienes de menor altitud, descansa el primer día sin esfuerzos físicos fuertes y mantén hidratación constante."
                            )
                        )
                    )
                }
            }
        }

        // 2. Frío y sensación térmica (rojo reservado para frío actual <= 10 °C o madrugada <= 5 °C)
        val effectiveCold = min(snapshot.currentTempC, snapshot.apparentTempC)
        val forecastLow = min(snapshot.todayMinC, snapshot.tomorrowMinC ?: snapshot.todayMinC)
        when {
            effectiveCold <= 10.0 || forecastLow <= 5.0 -> {
                alerts.add(
                    EnvironmentalAlert(
                        level = "ROJO",
                        title = "Alerta de Frío Intenso (actual ${snapshot.currentTempC} °C · mín. ${forecastLow} °C)",
                        explanation = "El frío contrae los microvasos sanguíneos (vasoconstricción) y es uno de los disparadores más frecuentes de crisis de dolor y Síndrome Torácico Agudo.",
                        actions = listOf(
                            "Viste por capas (camiseta térmica, suéter, chamarra cortaviento, bufanda, gorro y calcetines gruesos).",
                            "Evita por completo albercas frías, lluvia y corrientes directas de viento o aire acondicionado.",
                            "Mantén agua natural a temperatura ambiente/tibia a sorbos frecuentes (el frío reduce la sensación de sed)."
                        )
                    )
                )
            }
            effectiveCold <= 16.0 || forecastLow <= 13.0 -> {
                alerts.add(
                    EnvironmentalAlert(
                        level = "AMARILLO",
                        title = "Clima Fresco / Frío Ligero (${snapshot.currentTempC} °C · mín. ${forecastLow} °C)",
                        explanation = "Temperaturas por debajo de 16 °C o madrugadas frescas aumentan riesgo de enfriamiento muscular o infecciones respiratorias.",
                        actions = listOf(
                            "Lleva siempre suéter o chamarra ligera al salir temprano o regresar en la noche.",
                            "Seca de inmediato cualquier sudor después de jugar o hacer ejercicio para evitar que el cuerpo se enfríe."
                        )
                    )
                )
            }
        }

        // 3. Descenso térmico brusco / amplitud térmica entre día y madrugada
        val swing = snapshot.todayMaxC - forecastLow
        if (swing >= 12.0) {
            alerts.add(
                EnvironmentalAlert(
                    level = "AMARILLO",
                    title = "Cambio Brusco de Temperatura (variación de ${swing.toInt()} °C)",
                    explanation = "Pasar de ${snapshot.todayMaxC} °C en la tarde a ${forecastLow} °C en la madrugada estresa la regulación vascular si la persona sale sin abrigo adicional.",
                    actions = listOf(
                        "Prepara ropa en capas para abrigarse al caer la tarde aunque al mediodía haga calor.",
                        "Cierra ventanas frías durante la noche y mantén hidratación constante."
                    )
                )
            )
        }

        // 4. Calor intenso y riesgo de deshidratación por hipostenuria
        when {
            snapshot.currentTempC >= 32.0 || snapshot.todayMaxC >= 34.0 -> {
                alerts.add(
                    EnvironmentalAlert(
                        level = "ROJO",
                        title = "Calor Extremo (actual ${snapshot.currentTempC} °C · máx. ${snapshot.todayMaxC} °C)",
                        explanation = "Por la hipostenuria renal el cuerpo pierde agua más rápido de lo normal; el calor intenso dispara la deshidratación y concentra la hemoglobina S en minutos.",
                        actions = listOf(
                            "Aplica desde ya el rango de 'Día Especial' en la Calculadora de Hidratación por Peso.",
                            "No esperar a tener sed: tomar sorbos cada 15–20 minutos y evitar ejercicio bajo sol directo entre 11:00 y 16:00 h.",
                            "Evita refrescos con cafeína o exceso de jamaica concentrada."
                        )
                    )
                )
            }
            snapshot.currentTempC >= 28.0 || snapshot.todayMaxC >= 30.0 -> {
                alerts.add(
                    EnvironmentalAlert(
                        level = "AMARILLO",
                        title = "Clima Cálido (máx. ${snapshot.todayMaxC} °C): Reforzar hidratación",
                        explanation = "El calor moderado-alto incrementa la sudoración y exige vigilar el aporte continuo de líquidos.",
                        actions = listOf(
                            "Lleva botella de agua natural a todos lados y prioriza sombra y descansos en actividad al aire libre.",
                            "Cuidado al pasar de calor exterior a aire acondicionado muy helado: ten un suéter ligero a la mano."
                        )
                    )
                )
            }
        }

        // 5. Viento fuerte o probabilidad alta de lluvia con clima fresco
        if ((snapshot.windSpeedKmh >= 28.0 || (snapshot.rainProbMaxPct ?: 0) >= 70) && snapshot.currentTempC <= 20.0) {
            alerts.add(
                EnvironmentalAlert(
                    level = "AMARILLO",
                    title = "Viento o Lluvia Probables (${snapshot.windSpeedKmh.toInt()} km/h · lluvia ${snapshot.rainProbMaxPct ?: 0}%)",
                    explanation = "La ropa húmeda y el viento enfrían rápidamente la piel aunque la temperatura ambiente parezca moderada.",
                    actions = listOf(
                        "Lleva impermeable y una muda seca extra si vas a estar fuera de casa.",
                        "Cambia de inmediato calcetines o playera si se mojan."
                    )
                )
            )
        }

        if (alerts.isEmpty()) {
            alerts.add(
                EnvironmentalAlert(
                    level = "VERDE",
                    title = "Condiciones Ambientales Favorables ($elevInt m s.n.m. · ${snapshot.currentTempC} °C)",
                    explanation = "Ni la altitud ni la temperatura actual muestran estrés ambiental extremo en este momento.",
                    actions = listOf(
                        "Mantén tu hidratación diaria habitual y las precauciones preventivas indicadas por tu médico.",
                        "Si planeas viajar a otra ciudad o subir a zonas altas, busca el destino arriba antes de salir."
                    )
                )
            )
        }

        val overall = when {
            alerts.any { it.level == "ROJO" } -> "ROJO"
            alerts.any { it.level == "AMARILLO" } -> "AMARILLO"
            else -> "VERDE"
        }
        return EnvironmentalEvaluation(overallLevel = overall, alerts = alerts)
    }

    fun parseGoogleNewsRssXml(rawXml: String, maxItems: Int = 25): List<GeneralNewsItem> {
        if (rawXml.isBlank() || maxItems <= 0) return emptyList()
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(rawXml)))
        val itemNodes = doc.getElementsByTagName("item")

        val rfcFormat = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val parsed = mutableListOf<GeneralNewsItem>()
        val seenTitles = mutableSetOf<String>()

        for (i in 0 until itemNodes.length) {
            val elem = itemNodes.item(i) as? Element ?: continue
            val rawTitle = elem.firstChildText("title").trim()
            val link = elem.firstChildText("link").trim()
            val source = elem.firstChildText("source").trim().ifBlank { "Fuente de noticias" }
            val pubDateRaw = elem.firstChildText("pubDate").trim()

            if (rawTitle.isEmpty() || !isValidHttpsFeedUrl(link)) continue

            val cleanTitle = cleanGoogleNewsTitle(rawTitle, source)
            val normKey = cleanTitle.lowercase(Locale.US).filter { it.isLetterOrDigit() }
            if (normKey.isEmpty() || !seenTitles.add(normKey)) continue

            val parsedDate = if (pubDateRaw.isNotEmpty()) {
                runCatching { rfcFormat.parse(pubDateRaw) }.getOrNull()
            } else {
                null
            }
            val epoch = parsedDate?.time ?: 0L
            val isoDate = if (parsedDate != null) isoFormat.format(Date(epoch)) else ""
            val topic = classifyGeneralNewsTopic(cleanTitle)
            val itemId = "gnews_${normKey.hashCode().toUInt().toString(16)}"

            parsed.add(
                GeneralNewsItem(
                    id = itemId,
                    title = cleanTitle,
                    source = source,
                    publishedDateIso = isoDate,
                    publishedEpochMillis = epoch,
                    linkUrl = link,
                    topicTag = topic
                )
            )
        }

        return parsed
            .sortedByDescending { it.publishedEpochMillis }
            .take(maxItems)
    }

    fun classifyGeneralNewsTopic(title: String): String {
        val lower = title.lowercase(Locale.forLanguageTag("es-MX"))
        val geneKeywords = listOf(
            "génica", "genica", "crispr", "casgevy", "lyfgenia",
            "edición", "edicion", "trasplante", "médula", "medula",
            "células madre", "celulas madre", "cura"
        )
        if (geneKeywords.any { lower.contains(it) }) {
            return "🧬 Terapia Génica / Futuro"
        }
        val drugKeywords = listOf(
            "fármaco", "farmaco", "medicamento", "tratamiento", "ensayo",
            "fase", "fda", "ema", "cofepris", "etavopivat", "mitapivat",
            "hidroxiurea", "terapia", "molécula", "molecula", "estudio",
            "investigación", "investigacion", "vacuna"
        )
        if (drugKeywords.any { lower.contains(it) }) {
            return "💊 Futuros Medicamentos y Tratamientos"
        }
        return "📰 Noticias Generales"
    }

    private fun cleanGoogleNewsTitle(rawTitle: String, source: String): String {
        val suffix = " - $source"
        return if (source.isNotBlank() && rawTitle.endsWith(suffix, ignoreCase = true)) {
            rawTitle.dropLast(suffix.length).trim()
        } else {
            rawTitle
        }
    }

    private fun Element.firstChildText(tagName: String): String {
        val list = getElementsByTagName(tagName)
        if (list.length == 0) return ""
        return list.item(0)?.textContent.orEmpty()
    }
}

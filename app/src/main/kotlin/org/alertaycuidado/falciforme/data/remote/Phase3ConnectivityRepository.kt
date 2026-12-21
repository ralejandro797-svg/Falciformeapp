package org.alertaycuidado.falciforme.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.alertaycuidado.falciforme.data.repository.PatientRecordsRepository
import org.alertaycuidado.falciforme.domain.Phase3ClinicalEvaluator
import org.alertaycuidado.falciforme.model.GeneralNewsItem
import org.alertaycuidado.falciforme.model.LatAmPresetCity
import org.alertaycuidado.falciforme.model.NewsFeedCatalog
import org.alertaycuidado.falciforme.model.WeatherAltitudeSnapshot
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

/**
 * Maneja la conectividad opcional HTTPS de solo lectura para Fase 3:
 * 1) Sincronización de Noticias Médicas con caché offline en almacenamiento interno.
 * 2) Consulta gratuita Open-Meteo (clima + elevación DEM) con caché del último reporte.
 */
class Phase3ConnectivityRepository(
    context: Context,
    private val recordsRepository: PatientRecordsRepository
) {
    private val appContext = context.applicationContext

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun isInternetAvailable(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Altitud (m) de la ciudad donde vive la persona, para no alertar por altitud a quien ya está aclimatado. */
    fun getHomeAltitudeMeters(): Double? =
        recordsRepository.getSetting(KEY_HOME_ALTITUDE_M)?.toDoubleOrNull()

    fun saveHomeAltitudeMeters(altitude: Double?) {
        recordsRepository.setSetting(KEY_HOME_ALTITUDE_M, altitude?.toString().orEmpty())
    }

    fun getLastNewsSyncLabel(): String =
        recordsRepository.getSetting(KEY_LAST_NEWS_SYNC_LABEL)
            ?: "Catálogo verificado incluido"

    fun shouldAutoSyncNews(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!Phase3ClinicalEvaluator.isValidHttpsFeedUrl(OFFICIAL_NEWS_FEED_URL)) return false
        if (!isInternetAvailable()) return false
        val lastEpoch = recordsRepository.getSetting(KEY_LAST_NEWS_SYNC_EPOCH)?.toLongOrNull() ?: 0L
        return (nowMillis - lastEpoch) > TWELVE_HOURS_MS
    }

    fun loadInitialNews(): NewsFeedCatalog {
        val seed = loadSeedNewsCatalog()
        val cached = loadCachedNewsCatalog()
        return Phase3ClinicalEvaluator.mergeNewsCatalogs(seed, cached)
    }

    fun syncNewsFromRemote(): Result<NewsFeedCatalog> = runCatching {
        if (!isInternetAvailable()) {
            error("Sin conexión a internet. Se mantiene la copia guardada en tu teléfono.")
        }

        val rawJson = try {
            fetchHttpsText(OFFICIAL_NEWS_FEED_URL)
        } catch (e: HttpStatusException) {
            if (e.statusCode == 404) {
                try {
                    fetchHttpsText(OFFICIAL_NEWS_FEED_ROOT_FALLBACK_URL)
                } catch (e2: HttpStatusException) {
                    if (e2.statusCode == 404) {
                        error("Aún no hay noticias nuevas publicadas en el repositorio oficial. Se mantiene la copia verificada incluida en la app.")
                    }
                    throw e2
                }
            } else {
                throw e
            }
        }
        val parsed = json.decodeFromString<NewsFeedCatalog>(rawJson)
        require(parsed.articles.isNotEmpty()) {
            "El archivo remoto no contiene artículos."
        }
        require(parsed.articles.all { it.title.isNotBlank() && it.summary.isNotBlank() && it.source.isNotBlank() }) {
            "Todos los artículos remotos deben incluir título, resumen y fuente médica."
        }

        val cacheFile = cachedNewsFile()
        cacheFile.parentFile?.mkdirs()
        cacheFile.writeText(rawJson, Charsets.UTF_8)

        val now = System.currentTimeMillis()
        val nowLabel = "Actualizado el ${formatTimestamp(now)}"
        recordsRepository.setSetting(KEY_LAST_NEWS_SYNC_EPOCH, now.toString())
        recordsRepository.setSetting(KEY_LAST_NEWS_SYNC_LABEL, nowLabel)

        val seed = loadSeedNewsCatalog()
        Phase3ClinicalEvaluator.mergeNewsCatalogs(seed, parsed)
    }

    fun getLastGeneralNewsSyncLabel(): String =
        recordsRepository.getSetting(KEY_LAST_GENERAL_NEWS_SYNC_LABEL)
            ?: "Sin actualizar aún"

    fun shouldAutoSyncGeneralNews(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!Phase3ClinicalEvaluator.isValidHttpsFeedUrl(GENERAL_NEWS_RSS_URL)) return false
        if (!isInternetAvailable()) return false
        if (loadCachedGeneralNews().isEmpty()) return true
        val lastEpoch = recordsRepository.getSetting(KEY_LAST_GENERAL_NEWS_SYNC_EPOCH)?.toLongOrNull() ?: 0L
        return (nowMillis - lastEpoch) > SIX_HOURS_MS
    }

    fun loadCachedGeneralNews(): List<GeneralNewsItem> {
        val file = cachedGeneralNewsFile()
        if (!file.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<GeneralNewsItem>>(file.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    fun syncGeneralNewsFromRemote(): Result<List<GeneralNewsItem>> = runCatching {
        if (!isInternetAvailable()) {
            error("Sin conexión a internet. Se mantiene la última copia guardada en tu teléfono.")
        }
        val rawXml = fetchHttpsText(
            urlString = GENERAL_NEWS_RSS_URL,
            acceptHeader = "application/rss+xml, application/xml, text/xml"
        )
        val items = Phase3ClinicalEvaluator.parseGoogleNewsRssXml(rawXml, maxItems = 25)
        require(items.isNotEmpty()) {
            "No se encontraron noticias recientes en este momento."
        }
        val cacheFile = cachedGeneralNewsFile()
        cacheFile.parentFile?.mkdirs()
        cacheFile.writeText(json.encodeToString(items), Charsets.UTF_8)

        val now = System.currentTimeMillis()
        val nowLabel = "Actualizado el ${formatTimestamp(now)}"
        recordsRepository.setSetting(KEY_LAST_GENERAL_NEWS_SYNC_EPOCH, now.toString())
        recordsRepository.setSetting(KEY_LAST_GENERAL_NEWS_SYNC_LABEL, nowLabel)
        items
    }

    fun loadCachedWeatherSnapshot(): WeatherAltitudeSnapshot? {
        val raw = recordsRepository.getSetting(KEY_LAST_WEATHER_JSON) ?: return null
        return runCatching { json.decodeFromString<WeatherAltitudeSnapshot>(raw) }.getOrNull()
    }

    fun fetchWeatherAndSave(
        latitude: Double,
        longitude: Double,
        locationLabel: String
    ): Result<WeatherAltitudeSnapshot> = runCatching {
        if (!isInternetAvailable()) {
            error("Sin conexión a internet en este momento. Se muestra la última lectura guardada si existe.")
        }
        val latStr = String.format(Locale.US, "%.4f", latitude)
        val lonStr = String.format(Locale.US, "%.4f", longitude)
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&timezone=auto&forecast_days=2"

        val rawJson = fetchHttpsText(url)
        val timestampLabel = formatTimestamp(System.currentTimeMillis())
        val snapshot = Phase3ClinicalEvaluator.parseOpenMeteoForecastJson(
            rawJson = rawJson,
            locationLabel = locationLabel,
            fetchedAtLabel = timestampLabel
        )
        recordsRepository.setSetting(KEY_LAST_WEATHER_JSON, json.encodeToString(snapshot))
        snapshot
    }

    fun searchCityOnline(query: String): Result<List<LatAmPresetCity>> = runCatching {
        val clean = query.trim()
        require(clean.length >= 2) { "Escribe al menos 2 letras para buscar una ciudad." }
        if (!isInternetAvailable()) {
            error("Sin conexión a internet para buscar ciudades nuevas. Puedes elegir una ciudad rápida o revisar la guía de altitud.")
        }
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=es&format=json"
        val rawJson = fetchHttpsText(url)
        Phase3ClinicalEvaluator.parseOpenMeteoGeocodingJson(rawJson)
    }

    private fun loadSeedNewsCatalog(): NewsFeedCatalog {
        val raw = appContext.assets.open("clinical/noticias_y_avances.json").bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        return json.decodeFromString(raw)
    }

    private fun loadCachedNewsCatalog(): NewsFeedCatalog? {
        val file = cachedNewsFile()
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString<NewsFeedCatalog>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    private fun cachedNewsFile(): File =
        File(File(appContext.filesDir, "clinical_cache"), "noticias_cache.json")

    private fun cachedGeneralNewsFile(): File =
        File(File(appContext.filesDir, "clinical_cache"), "noticias_generales_cache.json")

    private fun fetchHttpsText(
        urlString: String,
        acceptHeader: String = "application/json"
    ): String {
        val conn = (URL(urlString).openConnection() as? HttpsURLConnection)
            ?: error("Solo se permiten conexiones seguras HTTPS.")
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.requestMethod = "GET"
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("Accept", acceptHeader)
        conn.setRequestProperty("User-Agent", "AlertaYCuidadoFalciforme/1.3 (Android)")

        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw HttpStatusException(code)
            }
            val finalUrl = conn.url?.toString().orEmpty()
            if (!finalUrl.startsWith("https://", ignoreCase = true)) {
                error("Se bloqueó una redirección fuera de HTTPS.")
            }

            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > MAX_DOWNLOAD_BYTES) {
                        error("La respuesta supera el límite seguro de 512 KB.")
                    }
                    out.write(buffer, 0, read)
                }
                return out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun formatTimestamp(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.forLanguageTag("es-MX"))
        return sdf.format(Date(epochMillis))
    }

    private class HttpStatusException(val statusCode: Int) :
        IllegalStateException("El servidor respondió con código $statusCode.")

    companion object {
        /**
         * Fuente oficial única de noticias (repositorio público del proyecto en GitHub).
         * Fija en el código para que nadie pueda sustituirla por noticias falsas.
         */
        const val OFFICIAL_NEWS_FEED_URL =
            "https://raw.githubusercontent.com/ralejandro797-svg/Falciformeapp/main/remote_feed_template/noticias_falciforme.json"
        const val OFFICIAL_NEWS_FEED_ROOT_FALLBACK_URL =
            "https://raw.githubusercontent.com/ralejandro797-svg/Falciformeapp/main/noticias_falciforme.json"
        const val GENERAL_NEWS_RSS_URL =
            "https://news.google.com/rss/search?q=%22anemia+falciforme%22+OR+drepanocitosis+OR+%22c%C3%A9lulas+falciformes%22&hl=es-419&gl=MX&ceid=MX:es-419"
        private const val KEY_HOME_ALTITUDE_M = "home_altitude_m"
        private const val KEY_LAST_NEWS_SYNC_EPOCH = "last_news_sync_epoch"
        private const val KEY_LAST_NEWS_SYNC_LABEL = "last_news_sync_label"
        private const val KEY_LAST_GENERAL_NEWS_SYNC_EPOCH = "last_general_news_sync_epoch"
        private const val KEY_LAST_GENERAL_NEWS_SYNC_LABEL = "last_general_news_sync_label"
        private const val KEY_LAST_WEATHER_JSON = "last_weather_snapshot_json"
        private const val SIX_HOURS_MS = 6L * 60L * 60L * 1000L
        private const val TWELVE_HOURS_MS = 12L * 60L * 60L * 1000L
        private const val MAX_DOWNLOAD_BYTES = 768 * 1024
    }
}

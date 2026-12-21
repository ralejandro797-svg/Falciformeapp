package org.alertaycuidado.falciforme.model

import kotlinx.serialization.Serializable

@Serializable
data class NewsArticle(
    val id: String,
    val publishedDate: String,
    val categoryCode: String,
    val categoryLabel: String,
    val title: String,
    val summary: String,
    val clinicalBullets: List<String> = emptyList(),
    val source: String,
    val isVerifiedOfficial: Boolean = true
)

@Serializable
data class NewsFeedCatalog(
    val feedVersion: Int = 1,
    val updatedAtIso: String = "",
    val antiFraudBanner: String = "",
    val articles: List<NewsArticle> = emptyList()
)

@Serializable
data class GeneralNewsItem(
    val id: String,
    val title: String,
    val source: String,
    val publishedDateIso: String,
    val publishedEpochMillis: Long = 0L,
    val linkUrl: String,
    val topicTag: String = "📰 Noticias Generales"
)

@Serializable
data class WeatherAltitudeSnapshot(
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double,
    val currentTempC: Double,
    val apparentTempC: Double,
    val humidityPct: Int,
    val windSpeedKmh: Double,
    val todayMinC: Double,
    val todayMaxC: Double,
    val tomorrowMinC: Double? = null,
    val tomorrowMaxC: Double? = null,
    val rainProbMaxPct: Int? = null,
    val fetchedAtLabel: String
)

data class LatAmPresetCity(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() = if (country.isBlank()) name else "$name, $country"
}

data class EnvironmentalAlert(
    val level: String,
    val title: String,
    val explanation: String,
    val actions: List<String>
)

data class EnvironmentalEvaluation(
    val overallLevel: String,
    val alerts: List<EnvironmentalAlert>
)

package org.alertaycuidado.falciforme.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import org.alertaycuidado.falciforme.domain.Phase3ClinicalEvaluator
import org.alertaycuidado.falciforme.model.EnvironmentalAlert
import org.alertaycuidado.falciforme.model.EnvironmentalEvaluation
import org.alertaycuidado.falciforme.model.GeneralNewsItem
import org.alertaycuidado.falciforme.model.LatAmPresetCity
import org.alertaycuidado.falciforme.model.NewsArticle
import org.alertaycuidado.falciforme.model.NewsFeedCatalog
import org.alertaycuidado.falciforme.model.WeatherAltitudeSnapshot
import org.alertaycuidado.falciforme.sos.EmergencyLocationHelper
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.ExpandableClinicalCard
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.theme.AppColors

@Composable
fun LiveWeatherAltitudeRadarPanel(
    snapshot: WeatherAltitudeSnapshot?,
    evaluation: EnvironmentalEvaluation?,
    isLoading: Boolean,
    statusMessage: String?,
    citySearchResults: List<LatAmPresetCity>,
    homeAltitudeMeters: Double? = null,
    onSetHomeAltitude: () -> Unit = {},
    onClearHomeAltitude: () -> Unit = {},
    onFetchByCoordinates: (Double, Double, String) -> Unit,
    onSelectCity: (LatAmPresetCity) -> Unit,
    onSearchCity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cityQuery by rememberSaveable { mutableStateOf("") }
    var gpsLocalMessage by rememberSaveable { mutableStateOf<String?>(null) }

    fun queryWithDeviceGps() {
        scope.launch {
            gpsLocalMessage = "📡 Obteniendo coordenadas GPS..."
            val coords = runCatching {
                EmergencyLocationHelper.fetchBestLocation(context, timeoutMs = 4000L)
            }.getOrNull()
            if (coords != null) {
                gpsLocalMessage = null
                onFetchByCoordinates(coords.latitude, coords.longitude, "Mi ubicación actual (GPS)")
            } else {
                gpsLocalMessage = "⚠️ No se pudo leer el GPS (verifica que esté encendido o elige una ciudad abajo)."
            }
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants.values.any { it }
        if (ok) {
            queryWithDeviceGps()
        } else {
            gpsLocalMessage = "Permiso de ubicación no otorgado. Puedes elegir o buscar cualquier ciudad abajo sin usar GPS."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "🌦️ Radar Preventivo de Clima y Altitud (Open-Meteo)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue
                )
                Text(
                    text = "Consulta gratuita y sin cuenta. Detecta altitud (> 1,500 m), frío (< 16 °C), cambios bruscos y calor extremo; la última lectura queda guardada en tu teléfono. Al consultar solo se envían las coordenadas o la ciudad elegida a Open-Meteo (nunca datos personales ni médicos).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        if (EmergencyLocationHelper.hasLocationPermission(context)) {
                            queryWithDeviceGps()
                        } else {
                            gpsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton)
                ) {
                    Text(
                        text = if (isLoading) "Consultando Open-Meteo..." else "📍 Revisar con mi ubicación GPS actual",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = "O elige una ciudad de México y América Latina (ideal antes de viajar):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Phase3ClinicalEvaluator.presetCitiesLatAm) { city ->
                        FilterChip(
                            selected = snapshot?.locationLabel == city.displayLabel,
                            onClick = { onSelectCity(city) },
                            label = { Text(city.name) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = cityQuery,
                        onValueChange = { cityQuery = it },
                        label = { Text("Buscar otra ciudad (ej. Oaxaca, Cali)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = { if (cityQuery.trim().length >= 2) onSearchCity(cityQuery.trim()) },
                        enabled = !isLoading && cityQuery.trim().length >= 2
                    ) {
                        Text("Buscar")
                    }
                }

                if (citySearchResults.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(citySearchResults) { city ->
                            FilterChip(
                                selected = false,
                                onClick = { onSelectCity(city) },
                                label = { Text(city.displayLabel) }
                            )
                        }
                    }
                }

                val activeMsg = gpsLocalMessage ?: statusMessage
                if (!activeMsg.isNullOrBlank()) {
                    Text(
                        text = activeMsg,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.ClinicalBlue
                    )
                }
            }
        }

        if (snapshot != null && evaluation != null) {
            WeatherSnapshotSummaryCard(
                snapshot = snapshot,
                overallLevel = evaluation.overallLevel,
                homeAltitudeMeters = homeAltitudeMeters,
                onSetHomeAltitude = onSetHomeAltitude,
                onClearHomeAltitude = onClearHomeAltitude
            )
            evaluation.alerts.forEach { alert ->
                EnvironmentalAlertCard(alert = alert)
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Aún no has consultado ningún punto en el radar. Cuando tengas internet, toca tu ubicación o cualquier ciudad para guardar su pronóstico y altitud aquí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun WeatherSnapshotSummaryCard(
    snapshot: WeatherAltitudeSnapshot,
    overallLevel: String,
    homeAltitudeMeters: Double?,
    onSetHomeAltitude: () -> Unit,
    onClearHomeAltitude: () -> Unit
) {
    val bgColor: Color
    val onBgColor: Color
    val borderColor: Color
    val levelTag: String
    when (overallLevel) {
        "ROJO" -> {
            bgColor = AppColors.SosRedContainer
            onBgColor = AppColors.OnSosRedContainer
            borderColor = AppColors.SosRed
            levelTag = "🔴 PRECAUCIÓN ALTA"
        }
        "AMARILLO" -> {
            bgColor = AppColors.AmberContainer
            onBgColor = AppColors.OnAmberContainer
            borderColor = AppColors.AmberAlert
            levelTag = "🟡 VIGILANCIA PREVENTIVA"
        }
        else -> {
            bgColor = AppColors.SafeGreenContainer
            onBgColor = AppColors.OnSafeGreenContainer
            borderColor = AppColors.SafeGreen
            levelTag = "🟢 CONDICIÓN FAVORABLE"
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = bgColor,
            contentColor = onBgColor
        ),
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = snapshot.locationLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = onBgColor,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = levelTag,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = borderColor
                )
            }
            Text(
                text = "🏔️ Altitud: ${snapshot.elevationMeters.toInt()} m s.n.m.  |  🌡️ Actual: ${snapshot.currentTempC} °C (sensación ${snapshot.apparentTempC} °C)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = onBgColor
            )
            Text(
                text = "📉 Hoy: mín. ${snapshot.todayMinC} °C / máx. ${snapshot.todayMaxC} °C" +
                    if (snapshot.tomorrowMinC != null && snapshot.tomorrowMaxC != null) {
                        "  ·  Mañana: ${snapshot.tomorrowMinC}–${snapshot.tomorrowMaxC} °C"
                    } else "",
                style = MaterialTheme.typography.bodySmall,
                color = onBgColor
            )
            Text(
                text = "💨 Viento: ${snapshot.windSpeedKmh} km/h  ·  💧 Humedad: ${snapshot.humidityPct}%" +
                    if (snapshot.rainProbMaxPct != null) "  ·  🌧️ Lluvia máx: ${snapshot.rainProbMaxPct}%" else "",
                style = MaterialTheme.typography.bodySmall,
                color = onBgColor
            )
            Text(
                text = "Última lectura guardada: ${snapshot.fetchedAtLabel} (fuente: Open-Meteo)",
                style = MaterialTheme.typography.labelSmall,
                color = onBgColor.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            val snapElevInt = snapshot.elevationMeters.toInt()
            if (homeAltitudeMeters == null) {
                OutlinedButton(
                    onClick = onSetHomeAltitude,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🏠 Vivo aquí (ya estoy aclimatado a $snapElevInt m)",
                        color = onBgColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🏠 Aclimatado a ${homeAltitudeMeters.toInt()} m s.n.m.",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.SafeGreen,
                        modifier = Modifier.weight(1f)
                    )
                    if (abs(homeAltitudeMeters - snapshot.elevationMeters) > 150.0) {
                        TextButton(onClick = onSetHomeAltitude) {
                            Text("Usar $snapElevInt m")
                        }
                    }
                    TextButton(onClick = onClearHomeAltitude) {
                        Text("Quitar", color = AppColors.SosRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvironmentalAlertCard(alert: EnvironmentalAlert) {
    val accent = when (alert.level) {
        "ROJO" -> AppColors.SosRed
        "AMARILLO" -> AppColors.AmberAlert
        else -> AppColors.SafeGreen
    }
    val badge = when (alert.level) {
        "ROJO" -> "🔴 ALERTA ROJA AMBIENTAL"
        "AMARILLO" -> "🟡 PRECAUCIÓN PREVENTIVA"
        else -> "🟢 EN RANGO FAVORABLE"
    }
    ExpandableClinicalCard(
        title = alert.title,
        badgeText = badge,
        badgeColor = accent,
        initiallyExpanded = true,
        accentBorderColor = accent.copy(alpha = 0.5f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = alert.explanation, style = MaterialTheme.typography.bodySmall)
            BulletListBlock(
                heading = "Qué hacer hoy",
                items = alert.actions,
                headingColor = accent,
                bulletPrefix = "✓"
            )
        }
    }
}

fun LazyListScope.verifiedNewsSectionItems(
    newsCatalog: NewsFeedCatalog?,
    lastNewsSyncLabel: String,
    isNewsSyncing: Boolean,
    newsSyncMessage: String?,
    onSyncNewsNow: () -> Unit
) {
    item {
        val banner = newsCatalog?.antiFraudBanner?.takeIf { it.isNotBlank() }
            ?: "Escudo Anti-Fraude: ninguna cura milagro reemplaza la atención médica ni las guías oficiales."
        Surface(
            color = AppColors.AmberContainer,
            contentColor = AppColors.OnAmberContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AppColors.AmberAlert),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "🛡️ $banner",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.OnAmberContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
    }

    item {
        NewsSyncControlCard(
            lastNewsSyncLabel = lastNewsSyncLabel,
            isNewsSyncing = isNewsSyncing,
            newsSyncMessage = newsSyncMessage,
            onSyncNewsNow = onSyncNewsNow
        )
    }

    val articles = newsCatalog?.articles.orEmpty()
    if (articles.isEmpty()) {
        item {
            Text("No hay artículos cargados todavía.", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        items(articles, key = { it.id }) { article ->
            NewsArticleCard(article = article)
        }
    }
}

@Composable
private fun NewsSyncControlCard(
    lastNewsSyncLabel: String,
    isNewsSyncing: Boolean,
    newsSyncMessage: String?,
    onSyncNewsNow: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeader(
                title = "Noticias, Avances y Esperanza",
                subtitle = "$lastNewsSyncLabel · Guardado localmente en tu teléfono."
            )
            Button(
                onClick = onSyncNewsNow,
                enabled = !isNewsSyncing,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton)
            ) {
                Text(
                    text = if (isNewsSyncing) "Actualizando..." else "🔄 Buscar actualizaciones oficiales",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = "Fuente oficial verificada: github.com/ralejandro797-svg/Falciformeapp (protegida contra enlaces externos; sin envío de datos del usuario).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!newsSyncMessage.isNullOrBlank()) {
                Text(
                    text = newsSyncMessage,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.ClinicalBlue
                )
            }
        }
    }
}

@Composable
private fun NewsArticleCard(article: NewsArticle) {
    val accent = when (article.categoryCode) {
        "ALERTA_SEGURIDAD", "ANTI_FRAUDE" -> AppColors.SosRed
        "TERAPIA_CURATIVA" -> AppColors.TealSupport
        "GUIAS_Y_VACUNAS" -> AppColors.SafeGreen
        else -> AppColors.ClinicalBlue
    }
    ExpandableClinicalCard(
        title = article.title,
        badgeText = "${article.categoryLabel.uppercase()} · ${article.publishedDate}",
        badgeColor = accent,
        subtitle = article.summary,
        initiallyExpanded = article.categoryCode == "ALERTA_SEGURIDAD" || article.categoryCode == "ANTI_FRAUDE",
        accentBorderColor = accent.copy(alpha = 0.45f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BulletListBlock(
                heading = "Puntos clave para familias",
                items = article.clinicalBullets,
                headingColor = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (article.isVerifiedOfficial) {
                    "✓ Fuente verificada: ${article.source}"
                } else {
                    "Fuente: ${article.source}"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun LazyListScope.generalNewsSectionItems(
    items: List<GeneralNewsItem>,
    lastSyncLabel: String,
    isLoading: Boolean,
    statusMessage: String?,
    onSyncNow: () -> Unit
) {
    item {
        Surface(
            color = AppColors.ClinicalBlueContainer,
            contentColor = AppColors.OnClinicalBlueContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "ℹ️ Noticias Generales: titulares recientes en español sobre futuros medicamentos, tratamientos, ensayos clínicos y actualidad. Son fuentes informativas externas; valida cualquier novedad con tu hematólogo.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = AppColors.OnClinicalBlueContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
    }

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Noticias Generales y Futuros Tratamientos",
                    subtitle = "$lastSyncLabel · Copia guardada localmente en tu teléfono."
                )
                Button(
                    onClick = onSyncNow,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton)
                ) {
                    Text(
                        text = if (isLoading) "Actualizando..." else "🔄 Actualizar noticias generales",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = "Fuente pública: Google News en español (no se envía ningún dato personal ni médico).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.ClinicalBlue
                    )
                }
            }
        }
    }

    if (items.isEmpty()) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Aún no hay noticias generales descargadas. Toca \"Actualizar noticias generales\" cuando tengas conexión a internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(items, key = { it.id }) { newsItem ->
            GeneralNewsCard(item = newsItem)
        }
    }
}

@Composable
private fun GeneralNewsCard(item: GeneralNewsItem) {
    val context = LocalContext.current
    val accent = when {
        item.topicTag.contains("Génica") -> AppColors.TealSupport
        item.topicTag.contains("Medicamentos") -> AppColors.SafeGreen
        else -> AppColors.ClinicalBlue
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            ) {
                val badge = if (item.publishedDateIso.isNotBlank()) {
                    "${item.topicTag} · ${item.publishedDateIso}"
                } else {
                    item.topicTag
                }
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start
            )
            Text(
                text = "Medio: ${item.source}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start
            )
            OutlinedButton(
                onClick = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.linkUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "🌐 Leer nota completa",
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

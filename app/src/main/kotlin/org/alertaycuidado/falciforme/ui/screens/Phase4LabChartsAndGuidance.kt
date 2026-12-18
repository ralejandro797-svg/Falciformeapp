package org.alertaycuidado.falciforme.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.domain.LabChartMetric
import org.alertaycuidado.falciforme.domain.LabEducationalInsight
import org.alertaycuidado.falciforme.domain.LabTrendSeries
import org.alertaycuidado.falciforme.domain.Phase4LabGuidanceEngine
import org.alertaycuidado.falciforme.domain.TransfusionRiskWindow
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.ExpandableClinicalCard
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.theme.AppColors
import java.util.Locale
import kotlin.math.max

@Composable
fun LabTrendsAndGuidancePanel(
    profile: PatientProfile,
    labs: List<LabResultRecord>,
    totalTransfusedUnits: Int,
    riskWindow: TransfusionRiskWindow?
) {
    var selectedMetric by rememberSaveable { mutableStateOf(LabChartMetric.HEMOGLOBIN) }
    val series = Phase4LabGuidanceEngine.buildTrendSeries(selectedMetric, labs, profile)
    val guidance = Phase4LabGuidanceEngine.evaluateLabGuidance(
        profile = profile,
        labs = labs,
        totalTransfusedUnits = totalTransfusedUnits,
        riskWindow = riskWindow
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = AppColors.ClinicalBlueContainer,
            contentColor = AppColors.OnClinicalBlueContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "📊 Orientación educativa de laboratorio: estas gráficas y notas preparan preguntas para tu consulta. NO diagnostican ni autorizan cambiar dosis por cuenta propia.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.OnClinicalBlueContainer,
                modifier = Modifier.padding(12.dp)
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Gráficas de Tendencia",
                    subtitle = "Últimos ${series.points.size} registro(s) con dato válido ordenados en el tiempo."
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LabChartMetric.entries) { metric ->
                        FilterChip(
                            selected = selectedMetric == metric,
                            onClick = { selectedMetric = metric },
                            label = { Text(metric.label) }
                        )
                    }
                }

                LabTrendChartCanvas(series = series)
            }
        }

        SectionHeader(
            title = "Orientación Educativa para tu Consulta",
            subtitle = "Comparación frente a tu hemoglobina basal sana, ferritina y seguimiento de medicación."
        )

        guidance.insights.forEach { insight ->
            LabEducationalInsightCard(insight = insight)
        }
    }
}

@Composable
private fun LabTrendChartCanvas(series: LabTrendSeries) {
    val points = series.points
    if (points.isEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Aún no hay mediciones de ${series.metric.label} registradas para graficar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }

    val allValues = buildList {
        points.forEach { add(it.value) }
        series.primaryReferenceValue?.let { add(it) }
        series.alertThresholdValue?.let { add(it) }
    }
    val rawMin = allValues.minOrNull() ?: 0.0
    val rawMax = allValues.maxOrNull() ?: 10.0
    val pad = max((rawMax - rawMin) * 0.18, if (series.metric == LabChartMetric.HEMOGLOBIN) 0.8 else 5.0)
    val minY = (rawMin - pad).coerceAtLeast(0.0)
    val maxY = rawMax + pad
    val spanY = (maxY - minY).coerceAtLeast(1.0)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Máx. escala: ${formatChartValue(maxY, series.metric)} ${series.metric.unit}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Mín. escala: ${formatChartValue(minY, series.metric)} ${series.metric.unit}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val gridColor = MaterialTheme.colorScheme.outlineVariant
        val refGreen = AppColors.SafeGreen
        val alertRed = AppColors.SosRed
        val lineBlue = AppColors.ClinicalBlue
        val dotCenterBg = MaterialTheme.colorScheme.surface

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            val w = size.width
            val h = size.height
            val padX = 18f
            val padY = 14f
            val usableW = (w - 2 * padX).coerceAtLeast(1f)
            val usableH = (h - 2 * padY).coerceAtLeast(1f)

            fun yFor(value: Double): Float {
                val ratio = ((value - minY) / spanY).toFloat().coerceIn(0f, 1f)
                return padY + usableH * (1f - ratio)
            }

            // Rejilla sutil horizontal
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = padY + usableH * frac
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 2f
                )
            }

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            series.primaryReferenceValue?.let { ref ->
                val refY = yFor(ref)
                drawLine(
                    color = refGreen,
                    start = Offset(0f, refY),
                    end = Offset(w, refY),
                    strokeWidth = 3.5f,
                    pathEffect = dashEffect
                )
            }
            series.alertThresholdValue?.let { alert ->
                val alertY = yFor(alert)
                drawLine(
                    color = alertRed,
                    start = Offset(0f, alertY),
                    end = Offset(w, alertY),
                    strokeWidth = 3.5f,
                    pathEffect = dashEffect
                )
            }

            val coords = if (points.size == 1) {
                listOf(Offset(w / 2f, yFor(points.first().value)))
            } else {
                points.mapIndexed { idx, pt ->
                    val x = padX + (usableW * idx.toFloat() / (points.size - 1).toFloat())
                    Offset(x, yFor(pt.value))
                }
            }

            for (i in 0 until coords.size - 1) {
                drawLine(
                    color = lineBlue,
                    start = coords[i],
                    end = coords[i + 1],
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }

            coords.forEach { pt ->
                drawCircle(
                    color = dotCenterBg,
                    radius = 11f,
                    center = pt
                )
                drawCircle(
                    color = lineBlue,
                    radius = 7.5f,
                    center = pt
                )
            }
        }

        series.primaryReferenceLabel?.let { lbl ->
            Text(
                text = "━━ (verde) $lbl",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.SafeGreen
            )
        }
        series.alertThresholdLabel?.let { lbl ->
            Text(
                text = "━━ (rojo) $lbl",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.SosRed
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val pointsSummary = points.joinToString("  →  ") {
                    "${it.shortDate}: ${formatChartValue(it.value, series.metric)}"
                }
                Text(
                    text = "Valores (${series.metric.unit}): $pointsSummary",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                if (points.size == 1) {
                    Text(
                        text = "Tip: al agregar una segunda medición en distinta fecha verás la línea de evolución.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LabEducationalInsightCard(insight: LabEducationalInsight) {
    val accent = when (insight.level) {
        "ROJO" -> AppColors.SosRed
        "AMARILLO" -> AppColors.AmberAlert
        "VERDE" -> AppColors.SafeGreen
        else -> AppColors.ClinicalBlue
    }
    val badge = when (insight.level) {
        "ROJO" -> "🔴 ATENCIÓN PRIORITARIA"
        "AMARILLO" -> "🟡 REVISAR CON HEMATOLOGÍA"
        "VERDE" -> "🟢 DENTRO DE REFERENCIA"
        else -> "ℹ️ ORIENTACIÓN INICIAL"
    }
    ExpandableClinicalCard(
        title = insight.title,
        badgeText = badge,
        badgeColor = accent,
        initiallyExpanded = insight.level == "ROJO" || insight.level == "AMARILLO",
        accentBorderColor = accent.copy(alpha = 0.5f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = insight.explanation, style = MaterialTheme.typography.bodySmall)
            BulletListBlock(
                heading = "Qué preguntar o comentar en consulta",
                items = insight.questionsForDoctor,
                headingColor = accent,
                bulletPrefix = "•"
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Referencia: ${insight.source}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatChartValue(value: Double, metric: LabChartMetric): String = when (metric) {
    LabChartMetric.HEMOGLOBIN, LabChartMetric.RETICULOCYTES ->
        String.format(Locale.US, "%.1f", value)
    LabChartMetric.FERRITIN, LabChartMetric.ANC_NEUTROPHILS ->
        value.toInt().toString()
}

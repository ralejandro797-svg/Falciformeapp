package org.alertaycuidado.falciforme.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class HydrationResult(
    val isInfantMilkOnly: Boolean,
    val weightKg: Double,
    val normalMinMl: Int,
    val normalMaxMl: Int,
    val specialMinMl: Int,
    val specialMaxMl: Int,
    val normalGlassesLabel: String,
    val specialGlassesLabel: String,
    val safetyNote: String
)

data class TransfusionRiskWindow(
    val daysSinceTransfusion: Long,
    val isWithin21Days: Boolean,
    val isPeakWindow4To21Days: Boolean,
    val lastDateFormatted: String
)

object ClinicalCalculators {

    private data class Anchor(
        val kg: Double,
        val normMin: Int,
        val normMax: Int,
        val specMin: Int,
        val specMax: Int
    )

    private val hydrationAnchors = listOf(
        Anchor(10.0, 1000, 1400, 1400, 1680),
        Anchor(15.0, 1200, 1800, 1800, 2160),
        Anchor(20.0, 1440, 2160, 2160, 2640),
        Anchor(25.0, 1560, 2280, 2280, 2640),
        Anchor(30.0, 1680, 2520, 2520, 2880),
        Anchor(45.0, 2040, 3000, 3000, 3480),
        Anchor(55.0, 2280, 3360, 3360, 3840),
        Anchor(65.0, 2520, 3840, 3840, 4200),
        Anchor(75.0, 2760, 4080, 4080, 4440)
    )

    fun calculateHydration(weightKg: Double, isUnderSixMonths: Boolean): HydrationResult {
        if (isUnderSixMonths) {
            return HydrationResult(
                isInfantMilkOnly = true,
                weightKg = weightKg,
                normalMinMl = 0,
                normalMaxMl = 0,
                specialMinMl = 0,
                specialMaxMl = 0,
                normalGlassesLabel = "Solo leche materna o fórmula a libre demanda",
                specialGlassesLabel = "Aumentar frecuencia de tomas; consultar pediatra ante fiebre",
                safetyNote = "En menores de 6 meses NO dar agua simple sin orden del pediatra por riesgo de dilución de sodio."
            )
        }

        val clampedKg = weightKg.coerceIn(6.0, 120.0)
        val (nMin, nMax, sMin, sMax) = when {
            clampedKg <= hydrationAnchors.first().kg -> {
                val ratio = clampedKg / hydrationAnchors.first().kg
                val first = hydrationAnchors.first()
                listOf(
                    (first.normMin * ratio).roundToInt(),
                    (first.normMax * ratio).roundToInt(),
                    (first.specMin * ratio).roundToInt(),
                    (first.specMax * ratio).roundToInt()
                )
            }
            clampedKg >= hydrationAnchors.last().kg -> {
                val last = hydrationAnchors.last()
                listOf(last.normMin, last.normMax, last.specMin, last.specMax)
            }
            else -> {
                val idx = hydrationAnchors.indexOfLast { it.kg <= clampedKg }
                val low = hydrationAnchors[idx]
                val high = hydrationAnchors[idx + 1]
                val t = (clampedKg - low.kg) / (high.kg - low.kg)
                listOf(
                    lerpInt(low.normMin, high.normMin, t),
                    lerpInt(low.normMax, high.normMax, t),
                    lerpInt(low.specMin, high.specMin, t),
                    lerpInt(low.specMax, high.specMax, t)
                )
            }
        }

        return HydrationResult(
            isInfantMilkOnly = false,
            weightKg = clampedKg,
            normalMinMl = nMin,
            normalMaxMl = nMax,
            specialMinMl = sMin,
            specialMaxMl = sMax,
            normalGlassesLabel = formatGlassesRange(nMin, nMax),
            specialGlassesLabel = formatGlassesRange(sMin, sMax),
            safetyNote = "Distribuye en sorbos todo el día. Si hay dolor en pecho, falta de aire, enfermedad renal o cardíaca, pide al hematólogo tu techo máximo diario en mL."
        )
    }

    private fun lerpInt(a: Int, b: Int, t: Double): Int {
        val raw = a + (b - a) * t
        return ((raw / 10.0).roundToInt() * 10)
    }

    private fun formatGlassesRange(minMl: Int, maxMl: Int): String {
        val g1 = formatHalfStep(minMl / 240.0)
        val g2 = formatHalfStep(maxMl / 240.0)
        return "$g1 – $g2 vasos de 240 mL"
    }

    private fun formatHalfStep(value: Double): String {
        val roundedHalf = (value * 2.0).roundToInt() / 2.0
        return if (roundedHalf % 1.0 == 0.0) {
            roundedHalf.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", roundedHalf)
        }
    }

    fun evaluateTransfusionRiskWindow(
        lastTransfusionDateIso: String?,
        referenceDateIso: String? = null
    ): TransfusionRiskWindow? {
        val cleaned = lastTransfusionDateIso?.trim().orEmpty()
        if (cleaned.isEmpty()) return null

        val lastMillis = parseIsoDateUtcMillis(cleaned) ?: return null
        val refMillis = if (referenceDateIso.isNullOrBlank()) {
            todayUtcMidnightMillis()
        } else {
            parseIsoDateUtcMillis(referenceDateIso.trim()) ?: return null
        }

        val diffDays = (refMillis - lastMillis) / 86_400_000L
        if (diffDays < 0L) return null

        return TransfusionRiskWindow(
            daysSinceTransfusion = diffDays,
            isWithin21Days = diffDays in 0L..21L,
            isPeakWindow4To21Days = diffDays in 4L..21L,
            lastDateFormatted = cleaned
        )
    }

    fun todayIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    /**
     * Valida y normaliza una fecha clínica al formato ISO `AAAA-MM-DD`.
     * Acepta `AAAA-MM-DD` (con o sin ceros a la izquierda) y `DD/MM/AAAA` (4 dígitos de año).
     * Rechaza años ambiguos de 2 dígitos, fechas inexistentes (ej. 29/02 en año no bisiesto)
     * y fechas futuras cuando `allowFuture == false`.
     */
    fun normalizeValidClinicalDate(
        raw: String,
        allowFuture: Boolean = false,
        referenceTodayIso: String = todayIsoDate()
    ): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val isoFirstMatch = Regex("""^(\d{4})[-/](\d{1,2})[-/](\d{1,2})$""").matchEntire(trimmed)
        val latAmMatch = Regex("""^(\d{1,2})[-/](\d{1,2})[-/](\d{4})$""").matchEntire(trimmed)

        val (year, month, day) = when {
            isoFirstMatch != null -> Triple(
                isoFirstMatch.groupValues[1].toIntOrNull() ?: return null,
                isoFirstMatch.groupValues[2].toIntOrNull() ?: return null,
                isoFirstMatch.groupValues[3].toIntOrNull() ?: return null
            )
            latAmMatch != null -> Triple(
                latAmMatch.groupValues[3].toIntOrNull() ?: return null,
                latAmMatch.groupValues[2].toIntOrNull() ?: return null,
                latAmMatch.groupValues[1].toIntOrNull() ?: return null
            )
            else -> return null
        }

        if (year !in 1920..2100) return null
        val candidate = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        if (parseIsoDateUtcMillis(candidate) == null) return null
        if (!allowFuture && candidate > referenceTodayIso) return null
        return candidate
    }

    private fun parseIsoDateUtcMillis(iso: String): Long? {
        val regex = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
        val match = regex.matchEntire(iso) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            isLenient = false
            clear()
            set(year, month - 1, day, 0, 0, 0)
        }
        return runCatching { cal.timeInMillis }.getOrNull()
    }

    private fun todayUtcMidnightMillis(): Long {
        val local = Calendar.getInstance()
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
        return utc.timeInMillis
    }
}

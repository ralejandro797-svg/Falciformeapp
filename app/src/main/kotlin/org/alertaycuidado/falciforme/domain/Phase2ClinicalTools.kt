package org.alertaycuidado.falciforme.domain

import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.ReminderFrequency
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class SosCoordinates(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Int? = null,
    val ageMinutes: Long = 0L
)

/**
 * Funciones puras de dominio para la Fase 2: mensajes SOS con GPS, normalización
 * de teléfonos LatAm, escala visual de dolor, alertas de zona y cálculo de alarmas.
 */
object Phase2ClinicalTools {

    private val countryDialPrefixes = mapOf(
        "MX" to "52",
        "CO" to "57",
        "AR" to "54",
        "CL" to "56",
        "PE" to "51",
        "EC" to "593",
        "VE" to "58",
        "PA" to "507",
        "DO" to "1",
        "BR" to "55",
        "US" to "1",
        "GT" to "502",
        "CR" to "506",
        "SV" to "503",
        "HN" to "504",
        "BO" to "591",
        "PY" to "595",
        "UY" to "598",
        "NI" to "505",
        "CU" to "53",
        "PR" to "1"
    )

    fun buildSosEmergencyMessage(profile: PatientProfile, coordinates: SosCoordinates?): String {
        val sb = StringBuilder()
        sb.append("🚨 EMERGENCIA MÉDICA — ANEMIA DE CÉLULAS FALCIFORMES\n")
        if (profile.nameOrInitials.isNotBlank()) {
            sb.append("Paciente: ${profile.nameOrInitials.trim()}")
            if (profile.birthDateIso.isNotBlank() || profile.ageYears.isNotBlank()) {
                sb.append(" (${ClinicalCalculators.resolveAgeDisplay(profile.birthDateIso, profile.ageYears)})")
            }
            sb.append("\n")
        }
        sb.append("Genotipo: ${profile.genotype.ifBlank { "No especificado" }}")
        if (profile.baselineHbGdl.isNotBlank()) {
            sb.append(" · Hb basal sana: ${profile.baselineHbGdl.trim()} g/dL")
        }
        sb.append("\n")
        if (profile.allergies.isNotBlank()) {
            sb.append("Alergias: ${profile.allergies.trim()}\n")
        }
        if (coordinates != null) {
            val latStr = String.format(Locale.US, "%.6f", coordinates.latitude)
            val lonStr = String.format(Locale.US, "%.6f", coordinates.longitude)
            sb.append("📍 Ubicación aproximada: https://maps.google.com/?q=$latStr,$lonStr\n")
            val details = buildList {
                coordinates.accuracyMeters?.let { add("precisión ~${it} m") }
                if (coordinates.ageMinutes > 0L) add("hace ${coordinates.ageMinutes} min")
            }
            if (details.isNotEmpty()) {
                sb.append("(${details.joinToString(", ")})\n")
            }
        } else {
            sb.append("📍 GPS no disponible en este instante (por favor llámame o responde este mensaje).\n")
        }
        sb.append("⛔ NUNCA aplicar hielo ni agua fría. Abrigarme y trasladarme a Urgencias.")
        return sb.toString()
    }

    fun normalizeWhatsAppPhone(rawPhone: String, countryCode: String): String {
        val trimmed = rawPhone.trim()
        if (trimmed.isEmpty()) return ""
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return ""
        if (trimmed.startsWith("+")) return digitsOnly
        val withoutIntlPrefix = if (digitsOnly.startsWith("00") && digitsOnly.length > 4) {
            digitsOnly.drop(2)
        } else {
            digitsOnly
        }
        val prefix = countryDialPrefixes[countryCode.uppercase(Locale.US)].orEmpty()
        return if (prefix.isNotEmpty() && withoutIntlPrefix.length <= 10) {
            prefix + withoutIntlPrefix
        } else {
            withoutIntlPrefix
        }
    }

    fun painFaceForIntensity(intensity: Int): Pair<String, String> = when (intensity.coerceIn(0, 10)) {
        0 -> "😊" to "Sin dolor"
        1, 2 -> "🙂" to "Dolor leve"
        3, 4 -> "😐" to "Dolor moderado-leve"
        5, 6 -> "😟" to "Dolor moderado"
        7, 8 -> "😢" to "Dolor intenso"
        else -> "😭" to "Dolor insoportable / Urgencias"
    }

    fun highRiskPainWarningForZone(bodyZone: String): String? {
        val lower = bodyZone.lowercase(Locale.forLanguageTag("es-MX"))
        return when {
            lower.contains("pecho") || lower.contains("costilla") || lower.contains("tórax") || lower.contains("torax") ->
                "ALERTA ROJA: El dolor en pecho, costillas o tórax puede ser Síndrome Torácico Agudo o tromboembolia pulmonar. Acudir a Urgencias de inmediato."
            lower.contains("cabeza") ->
                "ALERTA ROJA: El dolor de cabeza intenso o súbito (especialmente con debilidad, habla rara o visión borrosa) requiere descartar ACV / derrame cerebral en Urgencias."
            lower.contains("abdomen") || lower.contains("bazo") || lower.contains("panza") ->
                "ALERTA ROJA: El dolor o hinchazón súbita en abdomen/bazo con palidez o decaimiento puede ser secuestro esplénico o crisis abdominal grave. Ir a Urgencias de inmediato."
            else -> null
        }
    }

    fun formatHourMinute(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun computeNextReminderTriggerMillis(
        frequency: ReminderFrequency,
        hour: Int,
        minute: Int,
        targetDateIso: String,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)

        return when (frequency) {
            ReminderFrequency.DAILY -> {
                val cal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cal.timeInMillis <= nowMillis) {
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                }
                cal.timeInMillis
            }

            ReminderFrequency.SPECIFIC_DATE -> {
                val parsed = parseIsoYearMonthDay(targetDateIso) ?: return null
                val cal = Calendar.getInstance(timeZone).apply {
                    isLenient = false
                    clear()
                    set(parsed.first, parsed.second - 1, parsed.third, h, m, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val targetMillis = runCatching { cal.timeInMillis }.getOrNull() ?: return null
                if (targetMillis <= nowMillis) null else targetMillis
            }

            ReminderFrequency.ANNUAL_DATE -> {
                val parsed = parseIsoYearMonthDay(targetDateIso) ?: return null
                val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
                val startYear = nowCal.get(Calendar.YEAR)

                for (offset in 0..1) {
                    val year = startYear + offset
                    val month = parsed.second
                    val day = adjustDayForMonth(year, month, parsed.third)
                    val candidate = Calendar.getInstance(timeZone).apply {
                        isLenient = false
                        clear()
                        set(year, month - 1, day, h, m, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val candidateMillis = runCatching { candidate.timeInMillis }.getOrNull()
                    if (candidateMillis != null && candidateMillis > nowMillis) {
                        return candidateMillis
                    }
                }
                null
            }
        }
    }

    private fun parseIsoYearMonthDay(iso: String): Triple<Int, Int, Int>? {
        val match = Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(iso.trim()) ?: return null
        val y = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        val d = match.groupValues[3].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Triple(y, m, d)
    }

    private fun adjustDayForMonth(year: Int, month1Based: Int, desiredDay: Int): Int {
        val temp = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = temp.getActualMaximum(Calendar.DAY_OF_MONTH)
        return desiredDay.coerceIn(1, maxDay)
    }
}

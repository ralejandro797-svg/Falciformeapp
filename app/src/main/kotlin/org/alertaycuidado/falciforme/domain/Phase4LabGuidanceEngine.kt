package org.alertaycuidado.falciforme.domain

import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import java.util.Locale

enum class LabChartMetric(val label: String, val unit: String) {
    HEMOGLOBIN("🩸 Hemoglobina", "g/dL"),
    FERRITIN("🧲 Ferritina", "ng/mL"),
    ANC_NEUTROPHILS("🛡️ Neutrófilos (ANC)", "/µL"),
    RETICULOCYTES("🔄 Reticulocitos", "%")
}

data class LabTrendPoint(
    val shortDate: String,
    val fullDateIso: String,
    val value: Double
)

data class LabTrendSeries(
    val metric: LabChartMetric,
    val points: List<LabTrendPoint>,
    val primaryReferenceValue: Double? = null,
    val primaryReferenceLabel: String? = null,
    val alertThresholdValue: Double? = null,
    val alertThresholdLabel: String? = null
)

data class LabEducationalInsight(
    val id: String,
    val level: String,
    val title: String,
    val explanation: String,
    val questionsForDoctor: List<String>,
    val source: String
)

data class LabGuidanceSummary(
    val overallLevel: String,
    val insights: List<LabEducationalInsight>
)

/**
 * Motor puro de orientación educativa sobre exámenes médicos (Fase 4).
 * Compara resultados locales contra el basal sano y umbrales de guías ASH/NHLBI/CDPH 2024
 * para preparar preguntas informadas con el hematólogo; nunca diagnostica ni ajusta dosis.
 */
object Phase4LabGuidanceEngine {

    private val numberTokenRegex = Regex("""\d+(?:[.,]\d+)*""")
    private val thousandsCommaPattern = Regex("""^\d{1,3}(?:,\d{3})+$""")
    private val thousandsDotPattern = Regex("""^\d{1,3}(?:\.\d{3})+$""")

    fun parseLabNumber(raw: String): Double? {
        val token = numberTokenRegex.find(raw.trim())?.value ?: return null
        val normalized = when {
            token.contains(',') && token.contains('.') -> {
                val lastComma = token.lastIndexOf(',')
                val lastDot = token.lastIndexOf('.')
                if (lastDot > lastComma) {
                    token.replace(",", "")
                } else {
                    token.replace(".", "").replace(",", ".")
                }
            }
            thousandsCommaPattern.matches(token) -> token.replace(",", "")
            thousandsDotPattern.matches(token) -> token.replace(".", "")
            token.contains(',') -> token.replace(',', '.')
            else -> token
        }
        return normalized.toDoubleOrNull()
    }

    /**
     * Normaliza Neutrófilos Absolutos (ANC) a células/µL.
     * Si se escribió en miles (x10³/µL, p. ej. 0.85 o 1.2), se multiplica por 1,000.
     * El Boolean retornado indica si se aplicó conversión automática desde x10³/µL.
     */
    fun parseNormalizedAncPerUl(raw: String): Pair<Double, Boolean>? {
        val parsed = parseLabNumber(raw) ?: return null
        if (parsed <= 0.0) return null
        return if (parsed < 50.0) {
            (parsed * 1000.0) to true
        } else {
            parsed to false
        }
    }

    /**
     * Normaliza Plaquetas a células/µL.
     * Si se escribió en miles (x10³/µL, p. ej. 75 o 210), se multiplica por 1,000.
     */
    fun parseNormalizedPlateletsPerUl(raw: String): Pair<Double, Boolean>? {
        val parsed = parseLabNumber(raw) ?: return null
        if (parsed <= 0.0) return null
        return if (parsed < 2000.0) {
            (parsed * 1000.0) to true
        } else {
            parsed to false
        }
    }

    fun buildTrendSeries(
        metric: LabChartMetric,
        labs: List<LabResultRecord>,
        profile: PatientProfile
    ): LabTrendSeries {
        val chronological = labs.sortedWith(compareBy<LabResultRecord> { it.testDate }.thenBy { it.createdAt })
        val points = chronological.mapNotNull { lab ->
            val v = when (metric) {
                LabChartMetric.HEMOGLOBIN -> parseLabNumber(lab.hbGdl)
                LabChartMetric.FERRITIN -> parseLabNumber(lab.ferritinNgMl)
                LabChartMetric.ANC_NEUTROPHILS -> parseNormalizedAncPerUl(lab.ancNeutrophils)?.first
                LabChartMetric.RETICULOCYTES -> parseLabNumber(lab.reticulocytesPct)
            } ?: return@mapNotNull null
            LabTrendPoint(
                shortDate = shortenIsoDate(lab.testDate),
                fullDateIso = lab.testDate,
                value = v
            )
        }.takeLast(10)

        return when (metric) {
            LabChartMetric.HEMOGLOBIN -> {
                val basal = parseLabNumber(profile.baselineHbGdl)
                val alertLow = basal?.let { (it - 2.0).coerceAtLeast(3.0) }
                LabTrendSeries(
                    metric = metric,
                    points = points,
                    primaryReferenceValue = basal,
                    primaryReferenceLabel = basal?.let { String.format(Locale.US, "Basal sano: %.1f g/dL", it) },
                    alertThresholdValue = alertLow,
                    alertThresholdLabel = alertLow?.let { String.format(Locale.US, "Alerta caída ≥2: %.1f g/dL", it) }
                )
            }
            LabChartMetric.FERRITIN -> LabTrendSeries(
                metric = metric,
                points = points,
                primaryReferenceValue = 1000.0,
                primaryReferenceLabel = "Umbral vigilancia quelación: 1,000 ng/mL"
            )
            LabChartMetric.ANC_NEUTROPHILS -> LabTrendSeries(
                metric = metric,
                points = points,
                primaryReferenceValue = 1500.0,
                primaryReferenceLabel = "Meta seguimiento seguro: 1,500 /µL",
                alertThresholdValue = 1000.0,
                alertThresholdLabel = "Alerta neutropenia: 1,000 /µL"
            )
            LabChartMetric.RETICULOCYTES -> LabTrendSeries(
                metric = metric,
                points = points,
                primaryReferenceValue = null,
                primaryReferenceLabel = null
            )
        }
    }

    fun evaluateLabGuidance(
        profile: PatientProfile,
        labs: List<LabResultRecord>,
        totalTransfusedUnits: Int,
        riskWindow: TransfusionRiskWindow?
    ): LabGuidanceSummary {
        val sortedDesc = labs.sortedWith(
            compareByDescending<LabResultRecord> { it.testDate }.thenByDescending { it.createdAt }
        )
        val insights = mutableListOf<LabEducationalInsight>()
        val basalHb = parseLabNumber(profile.baselineHbGdl)
        val genotypeLower = profile.genotype.lowercase(Locale.US)
        val isSevereGenotype = genotypeLower.contains("hbss") || genotypeLower.contains("sβ⁰") || genotypeLower.contains("sb0")
        val usesHydroxyurea = profile.dailyMedications.lowercase(Locale.forLanguageTag("es-MX")).let {
            it.contains("hidroxi") || it.contains("hydrea") || it.contains("droxia") || it.contains("siklos")
        }

        // 1. Hemoglobina comparada contra su propio basal sano
        val latestHbLab = sortedDesc.firstOrNull { parseLabNumber(it.hbGdl) != null }
        val latestHb = latestHbLab?.let { parseLabNumber(it.hbGdl) }
        val latestRetic = sortedDesc.firstOrNull { parseLabNumber(it.reticulocytesPct) != null }
            ?.let { parseLabNumber(it.reticulocytesPct) }

        if (basalHb == null) {
            insights.add(
                LabEducationalInsight(
                    id = "hb_missing_basal",
                    level = "AZUL",
                    title = "Registra tu Hemoglobina Basal Sana en Ficha Basal",
                    explanation = "En drepanocitosis la hemoglobina habitual en estado sano suele ser menor que el rango general (12–16 g/dL) que imprimen los laboratorios. Conocer tu basal real permite saber en Urgencias si hubo una caída peligrosa.",
                    questionsForDoctor = listOf(
                        "Doctor/a, ¿cuál es nuestra hemoglobina basal habitual estando sanos para guardarla en esta ficha?",
                        "¿Con qué descenso respecto a ese valor debemos acudir de inmediato a Urgencias?"
                    ),
                    source = "CDPH / UCSF 2024 · ASH"
                )
            )
        } else if (latestHb != null) {
            val delta = latestHb - basalHb
            val absDrop = basalHb - latestHb
            when {
                absDrop >= 2.0 || latestHb < 5.0 -> {
                    val contextBullets = mutableListOf(
                        "Informar esta medición (${String.format(Locale.US, "%.1f", latestHb)} g/dL vs. basal ${String.format(Locale.US, "%.1f", basalHb)} g/dL) de inmediato al equipo médico; si hay palidez extrema, cansancio súbito, fiebre, falta de aire o abdomen crecido, acudir hoy mismo a Urgencias."
                    )
                    if (latestRetic != null && latestRetic < 2.0) {
                        contextBullets.add("Los reticulocitos registrados están bajos (${String.format(Locale.US, "%.1f", latestRetic)}%): preguntar al médico si requiere descartar una crisis aplásica transitoria (p. ej. parvovirus B19).")
                    } else if (latestRetic != null && latestRetic >= 10.0) {
                        contextBullets.add("Con reticulocitos elevados (${String.format(Locale.US, "%.1f", latestRetic)}%), el médico suele evaluar mayor hemólisis aguda o secuestro esplénico.")
                    }
                    if (riskWindow?.isWithin21Days == true) {
                        contextBullets.add("⚠️ Transfusión reciente hace ${riskWindow.daysSinceTransfusion} días: recordar al médico la fecha para descartar reacción hemolítica tardía (DHTR / hiperhemólisis) antes de transfundir de nuevo.")
                    }
                    insights.add(
                        LabEducationalInsight(
                            id = "hb_sharp_drop",
                            level = "ROJO",
                            title = "Descenso Relevante de Hemoglobina (${String.format(Locale.US, "%.1f", latestHb)} vs. basal ${String.format(Locale.US, "%.1f", basalHb)} g/dL)",
                            explanation = "La hemoglobina del ${latestHbLab.testDate} está ${String.format(Locale.US, "%.1f", absDrop)} g/dL por debajo de la basal sana (o por debajo de 5.0 g/dL), umbral clínico de alerta por anemia aguda.",
                            questionsForDoctor = contextBullets,
                            source = "ASH / CDPH-UCSF 2024"
                        )
                    )
                }
                absDrop >= 1.0 -> {
                    insights.add(
                        LabEducationalInsight(
                            id = "hb_moderate_drop",
                            level = "AMARILLO",
                            title = "Hemoglobina Moderadamente Por Debajo del Basal (${String.format(Locale.US, "%.1f", latestHb)} g/dL)",
                            explanation = "El resultado del ${latestHbLab.testDate} muestra ${String.format(Locale.US, "%.1f", absDrop)} g/dL menos respecto al basal sano (${String.format(Locale.US, "%.1f", basalHb)} g/dL). Conviene comentarlo pronto con tu hematólogo y vigilar síntomas.",
                            questionsForDoctor = listOf(
                                "¿Esta variación corresponde a una recuperación tras infección o requiere repetir biometría y reticulocitos?",
                                "¿Qué señales de alarma debemos vigilar mientras vuelve a su basal?"
                            ),
                            source = "CDPH / UCSF 2024"
                        )
                    )
                }
                isSevereGenotype && latestHb > 10.5 -> {
                    insights.add(
                        LabEducationalInsight(
                            id = "hb_high_viscosity_watch",
                            level = "AMARILLO",
                            title = "Hemoglobina Elevada para Genotipo ${profile.genotype} (${String.format(Locale.US, "%.1f", latestHb)} g/dL)",
                            explanation = "En genotipos HbSS/HbSβ⁰, superar 10–10.5 g/dL (por ejemplo tras transfusiones o uso de eritropoyetina) puede espesar demasiado la sangre (hiperviscosidad). Si sube gracias a buena respuesta de HbF con hidroxiurea suele tolerarse mejor.",
                            questionsForDoctor = listOf(
                                "Doctor/a, nuestra Hb está en ${String.format(Locale.US, "%.1f", latestHb)} g/dL: ¿es una respuesta esperada a hidroxiurea/HbF o requiere ajustar metas transfusionales/EPO?"
                            ),
                            source = "Guías ASH 2020"
                        )
                    )
                }
                else -> {
                    val sign = if (delta >= 0) "+" else ""
                    insights.add(
                        LabEducationalInsight(
                            id = "hb_stable",
                            level = "VERDE",
                            title = "Hemoglobina Estable Frente a tu Basal (${String.format(Locale.US, "%.1f", latestHb)} g/dL)",
                            explanation = "El registro del ${latestHbLab.testDate} se mantiene dentro de 1.0 g/dL respecto a tu basal sano (${sign}${String.format(Locale.US, "%.1f", delta)} g/dL). Seguir con hidratación y controles periódicos.",
                            questionsForDoctor = listOf(
                                "¿Cuándo corresponde la próxima biometría hemática de rutina?"
                            ),
                            source = "CDPH / UCSF 2024"
                        )
                    )
                }
            }
        }

        // 2. Ferritina sérica y sobrecarga de hierro post-transfusiones
        val ferritinRecords = sortedDesc.mapNotNull { lab ->
            parseLabNumber(lab.ferritinNgMl)?.let { lab.testDate to it }
        }
        val latestFerritin = ferritinRecords.firstOrNull()
        val persistentHighFerritin = ferritinRecords.take(3).count { it.second >= 1000.0 } >= 2
        if (latestFerritin != null && (latestFerritin.second >= 1000.0 || persistentHighFerritin)) {
            insights.add(
                LabEducationalInsight(
                    id = "ferritin_overload_watch",
                    level = "AMARILLO",
                    title = "Ferritina Sérica Elevada (${latestFerritin.second.toInt()} ng/mL)",
                    explanation = "Valores sostenidos >= 1,000 ng/mL (especialmente con múltiples transfusiones; acumuladas en ficha: $totalTransfusedUnits unidades) orientan a evaluar posible sobrecarga de hierro en hígado o corazón. Nota: una infección o crisis reciente también eleva falsamente la ferritina.",
                    questionsForDoctor = listOf(
                        "¿Esta ferritina de ${latestFerritin.second.toInt()} ng/mL (${latestFerritin.first}) se midió estando sano o conviene repetirla lejos de infecciones?",
                        "¿Corresponde evaluar quelación de hierro o realizar Resonancia Magnética Hepática (LIC) / Cardíaca (T2*)?",
                        "Confirmar que ningún multivitamínico incluya hierro ni megadosis de vitamina C."
                    ),
                    source = "Guías ASH 2020 de Transfusión y Quelación"
                )
            )
        } else if (totalTransfusedUnits >= 10 && ferritinRecords.isEmpty()) {
            insights.add(
                LabEducationalInsight(
                    id = "transfusion_need_ferritin",
                    level = "AMARILLO",
                    title = "Seguimiento de Hierro Tras $totalTransfusedUnits Unidades Transfundidas",
                    explanation = "Con 10 o más unidades transfundidas acumuladas las guías ASH recomiendan vigilar periódicamente los depósitos de hierro, ya que el cuerpo no elimina el hierro sobrante por sí solo.",
                    questionsForDoctor = listOf(
                        "Ya acumulamos $totalTransfusedUnits unidades transfundidas: ¿cuándo conviene solicitar ferritina sérica o estudio de hierro hepático?"
                    ),
                    source = "Guías ASH 2020"
                )
            )
        }

        // 3. Seguimiento de Neutrófilos (ANC) y Plaquetas (clave en Hidroxiurea o Deferiprona)
        val latestAncLab = sortedDesc.firstOrNull { parseNormalizedAncPerUl(it.ancNeutrophils) != null }
        val latestAncInfo = latestAncLab?.let { parseNormalizedAncPerUl(it.ancNeutrophils) }
        val latestPltLab = sortedDesc.firstOrNull { parseNormalizedPlateletsPerUl(it.platelets) != null }
        val latestPltInfo = latestPltLab?.let { parseNormalizedPlateletsPerUl(it.platelets) }

        val ancVal = latestAncInfo?.first
        val pltVal = latestPltInfo?.first
        if ((ancVal != null && ancVal < 1000.0) || (pltVal != null && pltVal < 80000.0)) {
            val reasons = buildList {
                if (ancVal != null && ancVal < 1000.0) {
                    val scaleNote = if (latestAncInfo.second) " (convertido desde valor en miles)" else ""
                    add("Neutrófilos (ANC): ${ancVal.toInt()} /µL$scaleNote por debajo de 1,000 /µL.")
                }
                if (pltVal != null && pltVal < 80000.0) {
                    val scaleNote = if (latestPltInfo.second) " (convertido desde valor en miles)" else ""
                    add("Plaquetas: ${pltVal.toInt()} /µL$scaleNote por debajo de 80,000 /µL.")
                }
            }
            insights.add(
                LabEducationalInsight(
                    id = "cytopenia_alert",
                    level = "ROJO",
                    title = "Conteo Bajo de Neutrófilos o Plaquetas — Contactar Hoy a Hematología",
                    explanation = "${reasons.joinToString(" ")} En seguimiento de hidroxiurea o deferiprona, estos valores son umbrales clínicos donde el hematólogo suele indicar una pausa temporal hasta recuperar la médula.",
                    questionsForDoctor = listOf(
                        "Contactar HOY al hematólogo para preguntar si se debe pausar temporalmente la medicación y cuándo repetir biometría (nunca cambiar dosis por cuenta propia sin avisar).",
                        "Si además aparece fiebre >= 38.3 °C o infección, acudir de inmediato a Urgencias."
                    ),
                    source = "NHLBI / ASH / CDPH 2024"
                )
            )
        } else if ((ancVal != null && ancVal < 1500.0) || (pltVal != null && pltVal < 100000.0)) {
            insights.add(
                LabEducationalInsight(
                    id = "cytopenia_borderline",
                    level = "AMARILLO",
                    title = "Neutrófilos o Plaquetas en Zona de Vigilancia Estrecha",
                    explanation = "Valores de ANC entre 1,000 y 1,499 /µL (${ancVal?.toInt() ?: "--"} /µL) o plaquetas entre 80,000 y 99,999 /µL (${pltVal?.toInt() ?: "--"} /µL) requieren comunicarlos pronto al médico para evaluar mantener la dosis o repetir control.",
                    questionsForDoctor = listOf(
                        "Doctor/a, el ANC/plaquetas están en rango fronterizo: ¿mantenemos igual el esquema actual o adelantamos el siguiente análisis?"
                    ),
                    source = "NHLBI / ASH"
                )
            )
        } else if (usesHydroxyurea && ancVal != null) {
            insights.add(
                LabEducationalInsight(
                    id = "hydroxyurea_anc_safe",
                    level = "VERDE",
                    title = "Neutrófilos en Rango Seguro en Seguimiento de Hidroxiurea (${ancVal.toInt()} /µL)",
                    explanation = "En tratamiento con hidroxiurea se busca que la médula fabrique más Hemoglobina Fetal reduciendo suavemente los glóbulos blancos y plaquetas inflamatorias sin caer en neutropenia (< 1,000–1,500 /µL).",
                    questionsForDoctor = listOf(
                        "¿Nuestro nivel de VCM, reticulocitos y ANC muestra que la respuesta al esquema actual es óptima?"
                    ),
                    source = "NHLBI / CDPH 2024"
                )
            )
        }

        // 4. Doppler Transcraneal (DTC)
        val latestTcd = sortedDesc.firstOrNull {
            it.tcdStatus.isNotBlank() && !it.tcdStatus.startsWith("No aplica", ignoreCase = true)
        }
        if (latestTcd != null) {
            when {
                latestTcd.tcdStatus.contains("Elevado", ignoreCase = true) ||
                    latestTcd.tcdStatus.contains("Anormal", ignoreCase = true) -> {
                    insights.add(
                        LabEducationalInsight(
                            id = "tcd_abnormal",
                            level = "ROJO",
                            title = "Doppler Transcraneal (DTC) Elevado / Anormal (${latestTcd.testDate})",
                            explanation = "Un resultado anormal en el Doppler Transcraneal indica velocidad acelerada en arterias cerebrales y requiere valoración prioritaria de hematología pediátrica para prevención primaria de derrame cerebral (ACV).",
                            questionsForDoctor = listOf(
                                "Confirmar prioridad con hematología para repetir estudio o iniciar esquema preventivo (transfusión crónica / ajuste terapéutico según guías ASH)."
                            ),
                            source = "ASH / STOP Trials / CDPH 2024"
                        )
                    )
                }
                latestTcd.tcdStatus.contains("Condicional", ignoreCase = true) -> {
                    insights.add(
                        LabEducationalInsight(
                            id = "tcd_conditional",
                            level = "AMARILLO",
                            title = "Doppler Transcraneal Condicional (${latestTcd.testDate})",
                            explanation = "Un resultado condicional significa flujo en rango intermedio; suele requerir repetir el Doppler en un plazo más corto (ej. 3 a 6 meses) y revisar tratamiento modificador.",
                            questionsForDoctor = listOf(
                                "¿En cuántos meses debemos repetir este Doppler Transcraneal de seguimiento?"
                            ),
                            source = "ASH / CDPH 2024"
                        )
                    )
                }
            }
        }

        if (labs.isEmpty() && insights.none { it.id == "hb_missing_basal" }) {
            insights.add(
                LabEducationalInsight(
                    id = "labs_empty_guide",
                    level = "AZUL",
                    title = "Registra tus análisis para activar gráficas y orientación",
                    explanation = "Anota aquí tu biometría hemática (Hb, reticulocitos, leucocitos, neutrófilos ANC, plaquetas), ferritina o Doppler Transcraneal para visualizar la tendencia y preparar dudas para tu consulta.",
                    questionsForDoctor = listOf(
                        "Pedir copia impresa o foto de cada biometría y resultado de laboratorio después de cada consulta."
                    ),
                    source = "Alerta y Cuidado Falciforme"
                )
            )
        }

        val overall = when {
            insights.any { it.level == "ROJO" } -> "ROJO"
            insights.any { it.level == "AMARILLO" } -> "AMARILLO"
            insights.any { it.level == "VERDE" } -> "VERDE"
            else -> "AZUL"
        }
        return LabGuidanceSummary(overallLevel = overall, insights = insights)
    }

    private fun shortenIsoDate(iso: String): String {
        val parts = iso.trim().split('-')
        return if (parts.size == 3) "${parts[2]}/${parts[1]}" else iso.take(5)
    }
}

package org.alertaycuidado.falciforme.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.data.local.VaccineControlRecord
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.domain.Phase2ClinicalTools
import org.alertaycuidado.falciforme.domain.Phase4LabGuidanceEngine
import org.alertaycuidado.falciforme.domain.TransfusionRiskWindow
import java.io.File
import java.io.FileOutputStream

object ClinicalPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN_X
    private const val TOP_START_Y = 44f
    private const val FOOTER_LIMIT_Y = 790f

    private const val FOOTER_DISCLAIMER =
        "Alerta y Cuidado Falciforme · Herramienta educativa y de registro personal. " +
            "NO sustituye criterio médico ni prescribe dosis. Validar con hematología."

    fun generateClinicalSummaryPdf(
        context: Context,
        profile: PatientProfile,
        labs: List<LabResultRecord>,
        transfusions: List<TransfusionRecord>,
        painEpisodes: List<PainEpisodeRecord>,
        riskWindow: TransfusionRiskWindow?,
        vaccines: List<VaccineControlRecord> = emptyList()
    ): File {
        val doc = PdfDocument()
        val cursor = PdfPageCursor(
            doc = doc,
            headerTitle = "RESUMEN CLÍNICO INTEGRAL · ANEMIA DE CÉLULAS FALCIFORMES",
            generatedDate = ClinicalCalculators.todayIsoDate()
        )
        try {
            val ageText = ClinicalCalculators.resolveAgeDisplay(profile.birthDateIso, profile.ageYears)
            cursor.drawHighlightBox(
                title = "FICHA BASAL DEL PACIENTE (ESTADO SANO)",
                lines = listOf(
                    "Paciente: ${profile.nameOrInitials.ifBlank { "No registrado" }}   |   Edad: $ageText   |   Peso: ${profile.weightKg.ifBlank { "--" }} kg",
                    "Genotipo: ${profile.genotype.ifBlank { "HbSS" }}   |   Hemoglobina basal sana: ${profile.baselineHbGdl.ifBlank { "--" }} g/dL (${profile.baselineHbDate.ifBlank { "sin fecha" }})",
                    "Grupo sanguíneo / fenotipo: ${profile.bloodTypeAndPhenotype.ifBlank { "No registrado" }}",
                    "Aloanticuerpos conocidos: ${profile.alloantibodies.ifBlank { "Ninguno reportado" }}",
                    "Tratamiento diario actual: ${profile.dailyMedications.ifBlank { "No registrado" }}",
                    "Plan analgésico en casa (indicado por su médico): ${profile.homePainPlan.ifBlank { "No registrado" }}",
                    "Alergias: ${profile.allergies.ifBlank { "Ninguna conocida" }}",
                    "Antecedentes relevantes: ${profile.riskHistory.ifBlank { "Sin notas adicionales" }}",
                    "Hematólogo tratante: ${profile.hematologistName.ifBlank { "No registrado" }} (${profile.hematologistPhone.ifBlank { "--" }})",
                    "Contacto de emergencia: ${profile.emergencyContactName.ifBlank { "No registrado" }} (${profile.emergencyContactRelation.ifBlank { "--" }}) · Tel: ${profile.emergencyContactPhone.ifBlank { "--" }}"
                ),
                borderColor = Color.rgb(13, 71, 161),
                fillColor = Color.rgb(232, 240, 254)
            )

            if (riskWindow?.isWithin21Days == true) {
                cursor.drawHighlightBox(
                    title = "ALERTA DE VIGILANCIA POST-TRANSFUSIÓN (VENTANA DE 21 DÍAS)",
                    lines = listOf(
                        "Última transfusión hace ${riskWindow.daysSinceTransfusion} días (${riskWindow.lastDateFormatted}).",
                        "Vigilar síntomas de Reacción Hemolítica Transfusional Tardía (DHTR) / hiperhemólisis: fiebre, dolor agudo, descenso de Hb u orina oscura."
                    ),
                    borderColor = Color.rgb(183, 28, 28),
                    fillColor = Color.rgb(255, 235, 238)
                )
            }

            cursor.drawSectionHeading("HISTORIAL DE TRANSFUSIONES (${transfusions.size} registros · ${transfusions.sumOf { it.unitsCount }} unidades)")
            if (transfusions.isEmpty()) {
                cursor.drawBodyParagraph("Sin transfusiones registradas en la aplicación.")
            } else {
                transfusions.take(15).forEach { tr ->
                    val reactionText = if (tr.hadReaction) {
                        " · ⚠️ Reacción: ${tr.reactionNotes.ifBlank { "Sí" }}"
                    } else {
                        ""
                    }
                    cursor.drawBullet(
                        "${tr.transfusionDate} | ${tr.transfusionType} | ${tr.unitsCount} u | Hb pre/post: ${tr.preHbGdl.ifBlank { "--" }} -> ${tr.postHbGdl.ifBlank { "--" }} g/dL | ${tr.hospital.ifBlank { "Hospital no indicado" }}$reactionText"
                    )
                }
            }

            cursor.drawSectionHeading("RESULTADOS DE LABORATORIO Y ESTUDIOS (${labs.size} registros)")
            if (labs.isEmpty()) {
                cursor.drawBodyParagraph("Sin análisis registrados en la aplicación.")
            } else {
                labs.take(15).forEach { lab ->
                    val parts = buildList {
                        if (lab.hbGdl.isNotBlank()) add("Hb ${lab.hbGdl} g/dL")
                        if (lab.hematocritPct.isNotBlank()) add("Hto ${lab.hematocritPct}%")
                        if (lab.reticulocytesPct.isNotBlank()) add("Retic ${lab.reticulocytesPct}%")
                        if (lab.leukocytes.isNotBlank()) add("Leuc ${lab.leukocytes}")
                        if (lab.ancNeutrophils.isNotBlank()) add("ANC ${lab.ancNeutrophils}")
                        if (lab.platelets.isNotBlank()) add("Plaq ${lab.platelets}")
                        if (lab.bilirubin.isNotBlank()) add("Bilirr ${lab.bilirubin}")
                        if (lab.ferritinNgMl.isNotBlank()) add("Ferritina ${lab.ferritinNgMl} ng/mL")
                        if (lab.creatinineMgDl.isNotBlank()) add("Creat ${lab.creatinineMgDl}")
                        if (lab.tcdStatus.isNotBlank()) add("DTC: ${lab.tcdStatus}")
                    }
                    cursor.drawBullet("${lab.testDate}: ${parts.joinToString(" · ").ifBlank { "Sin valores numéricos" }}")
                    if (lab.notes.isNotBlank()) {
                        cursor.drawBodyParagraph("   Nota: ${lab.notes}")
                    }
                }
            }

            if (labs.isNotEmpty()) {
                val guidance = Phase4LabGuidanceEngine.evaluateLabGuidance(
                    profile = profile,
                    labs = labs,
                    totalTransfusedUnits = transfusions.sumOf { it.unitsCount },
                    riskWindow = riskWindow
                )
                if (guidance.insights.isNotEmpty()) {
                    cursor.drawSectionHeading("PUNTOS EDUCATIVOS PARA COMENTAR EN CONSULTA (ORIENTACIÓN NO DIAGNÓSTICA)")
                    guidance.insights.forEach { item ->
                        cursor.drawBullet("[${item.level}] ${item.title}: ${item.explanation}")
                    }
                }
            }

            val erCount = painEpisodes.count { it.wentToEr }
            cursor.drawSectionHeading("BITÁCORA DE EPISODIOS DE DOLOR (${painEpisodes.size} registrados · $erCount requirieron Urgencias)")
            if (painEpisodes.isEmpty()) {
                cursor.drawBodyParagraph("Sin episodios de dolor registrados en la bitácora.")
            } else {
                painEpisodes.take(20).forEach { ep ->
                    val (_, faceLabel) = Phase2ClinicalTools.painFaceForIntensity(ep.intensity)
                    val erTag = if (ep.wentToEr) " [ACUDIÓ A URGENCIAS]" else ""
                    val extras = buildList {
                        if (ep.timeOfDay.isNotBlank()) add(ep.timeOfDay)
                        if (ep.durationLabel.isNotBlank()) add("Duración: ${ep.durationLabel}")
                        if (ep.probableTrigger.isNotBlank()) add("Desencadenante: ${ep.probableTrigger}")
                        if (ep.actionsAndRelief.isNotBlank()) add("Alivio/manejo: ${ep.actionsAndRelief}")
                    }
                    cursor.drawBullet("${ep.episodeDate} · Dolor ${ep.intensity}/10 ($faceLabel) · Zona: ${ep.bodyZone}$erTag")
                    if (extras.isNotEmpty()) {
                        cursor.drawBodyParagraph("   ${extras.joinToString(" | ")}")
                    }
                    if (ep.notes.isNotBlank()) {
                        cursor.drawBodyParagraph("   Obs.: ${ep.notes}")
                    }
                }
            }

            cursor.drawSectionHeading("CARNET DE VACUNAS, INMUNIZACIONES Y CONTROLES (${vaccines.size} registros)")
            if (vaccines.isEmpty()) {
                cursor.drawBodyParagraph("Sin vacunas o controles registrados en el carnet de la aplicación.")
            } else {
                vaccines.forEach { v ->
                    val status = if (v.isApplied) "APLICADA" else "PENDIENTE"
                    val dates = buildList {
                        if (v.appliedDate.isNotBlank()) add("Aplicada: ${v.appliedDate}")
                        if (v.nextDueDate.isNotBlank()) add("Próxima: ${v.nextDueDate}")
                    }.joinToString(" · ")
                    val notesSuffix = if (v.notes.isNotBlank()) " · Nota: ${v.notes}" else ""
                    cursor.drawBullet("[$status] ${v.vaccineName} (${v.category.label})${if (dates.isNotBlank()) " | $dates" else ""}$notesSuffix")
                }
            }

            cursor.finishCurrentPage()
            return writeDocumentToCache(context, doc, "Resumen_Clinico_Falciforme_${ClinicalCalculators.todayIsoDate()}.pdf")
        } finally {
            doc.close()
        }
    }

    fun generateTravelMedicalLetterPdf(
        context: Context,
        profile: PatientProfile,
        destinationAndAltitude: String,
        travelDates: String,
        airlineOrTransport: String,
        destinationHospital: String
    ): File {
        val doc = PdfDocument()
        val cursor = PdfPageCursor(
            doc = doc,
            headerTitle = "CARTA INFORMATIVA Y PLAN PREVENTIVO DE VIAJE / AVIÓN",
            generatedDate = ClinicalCalculators.todayIsoDate()
        )
        try {
            cursor.drawHighlightBox(
                title = "PLANTILLA INFORMATIVA PARA VALIDACIÓN Y FIRMA DEL HEMATÓLOGO",
                lines = listOf(
                    "Este documento reúne los datos basales del paciente y medidas preventivas de viaje.",
                    "Debe ser revisado, completado en su caso y firmado/sellado por el médico tratante antes del viaje."
                ),
                borderColor = Color.rgb(183, 28, 28),
                fillColor = Color.rgb(255, 243, 224)
            )

            cursor.drawSectionHeading("1. DATOS DEL PACIENTE Y DEL VIAJE")
            cursor.drawBullet("Paciente: ${profile.nameOrInitials.ifBlank { "____________________________" }}   |   Edad: ${ClinicalCalculators.resolveAgeDisplay(profile.birthDateIso, profile.ageYears)}")
            cursor.drawBullet("Diagnóstico: Enfermedad de Células Falciformes (Genotipo: ${profile.genotype.ifBlank { "HbSS" }})")
            cursor.drawBullet("Hemoglobina basal en estado sano: ${profile.baselineHbGdl.ifBlank { "______" }} g/dL   |   Alergias: ${profile.allergies.ifBlank { "Ninguna conocida" }}")
            cursor.drawBullet("Destino y altitud estimada: ${destinationAndAltitude.ifBlank { "____________________________________" }}")
            cursor.drawBullet("Fechas del viaje: ${travelDates.ifBlank { "____________________" }}   |   Transporte/Aerolínea: ${airlineOrTransport.ifBlank { "____________________" }}")
            cursor.drawBullet("Hospital de referencia en destino: ${destinationHospital.ifBlank { "____________________________________" }}")
            cursor.drawBullet("Contacto familiar de emergencia: ${profile.emergencyContactName.ifBlank { "____________________" }} · Tel: ${profile.emergencyContactPhone.ifBlank { "____________" }}")

            cursor.drawSectionHeading("2. EQUIPAJE DE MANO MÉDICO INDISPENSABLE (NO DOCUMENTAR EN BODEGA)")
            cursor.drawBullet("Medicamentos diarios habituales en envases originales: ${profile.dailyMedications.ifBlank { "(Completar según receta vigente)" }}")
            cursor.drawBullet("Plan analgésico de rescate indicado para casa/viaje: ${profile.homePainPlan.ifBlank { "(Completar con receta vigente del médico tratante)" }}")
            cursor.drawBullet("Termómetro digital, botella reutilizable vacía para llenar después del filtro de seguridad, ropa térmica/chamarra y resumen médico actualizado.")

            cursor.drawSectionHeading("3. PRECAUCIONES EN CABINA Y EN CIUDADES DE ALTITUD (> 1,500 m)")
            cursor.drawBullet("Viajar únicamente en cabinas presurizadas. La menor presión de oxígeno en vuelo o altura aumenta riesgo de crisis vaso-oclusiva.")
            cursor.drawBullet("Hidratación continua antes, durante y después del trayecto; evitar alcohol y cafeína por efecto diurético.")
            cursor.drawBullet("Prevención de trombosis venosa profunda (TVP) y embolia pulmonar: caminar o mover tobillos y pantorrillas cada 60 minutos en viajes largos.")
            cursor.drawBullet("Mantener abrigo adecuado frente al aire acondicionado de cabinas o descensos térmicos en destino.")
            cursor.drawBullet("Signos para valoración urgente inmediata en ruta o destino: fiebre >= 38.3 °C, dificultad para respirar, dolor torácico, dolor intenso que no cede o hinchazón súbita unilateral de pierna.")

            cursor.drawSectionHeading("4. VALIDACIÓN DEL MÉDICO TRATANTE")
            cursor.drawBodyParagraph("Médico hematólogo / pediatra: ${profile.hematologistName.ifBlank { "__________________________________________" }}")
            cursor.drawBodyParagraph("Teléfono de contacto médico: ${profile.hematologistPhone.ifBlank { "________________________" }}   |   Cédula / Registro: ________________")
            cursor.drawBodyParagraph("¿Requiere oxígeno suplementario en vuelo o indicación especial?   [  ] No   [  ] Sí: ______________________")
            cursor.drawBodyParagraph("\nFirma y sello del médico: ________________________________________     Fecha: ____ / ____ / ________")

            cursor.finishCurrentPage()
            return writeDocumentToCache(context, doc, "Carta_Viaje_Falciforme_${ClinicalCalculators.todayIsoDate()}.pdf")
        } finally {
            doc.close()
        }
    }

    fun generateSchoolCareGuidePdf(
        context: Context,
        profile: PatientProfile,
        schoolName: String,
        gradeOrTeacher: String,
        extraFamilyNotes: String
    ): File {
        val doc = PdfDocument()
        val cursor = PdfPageCursor(
            doc = doc,
            headerTitle = "GUÍA RÁPIDA Y CARTA DE NECESIDADES PARA ESCUELA O GUARDERÍA",
            generatedDate = ClinicalCalculators.todayIsoDate()
        )
        try {
            cursor.drawHighlightBox(
                title = "IDENTIFICACIÓN DEL ESTUDIANTE Y CONTACTO INMEDIATO",
                lines = listOf(
                    "Estudiante: ${profile.nameOrInitials.ifBlank { "_______________________" }}   |   Edad: ${ClinicalCalculators.resolveAgeDisplay(profile.birthDateIso, profile.ageYears)}",
                    "Escuela / Guardería: ${schoolName.ifBlank { "____________________________________" }}",
                    "Grado / Grupo / Docente: ${gradeOrTeacher.ifBlank { "________________________________" }}",
                    "Condición médica: Anemia de Células Falciformes (${profile.genotype.ifBlank { "HbSS" }}) · NO ES CONTAGIOSA.",
                    "Llamar de inmediato a: ${profile.emergencyContactName.ifBlank { "Madre / Padre / Tutor" }} (${profile.emergencyContactRelation.ifBlank { "Responsable" }}) · Tel: ${profile.emergencyContactPhone.ifBlank { "________________" }}"
                ),
                borderColor = Color.rgb(13, 71, 161),
                fillColor = Color.rgb(232, 240, 254)
            )

            cursor.drawSectionHeading("1. ADAPTACIONES DIARIAS EN EL AULA (PREVENCIÓN)")
            cursor.drawBullet("AGUA EN TODO MOMENTO: Permitir que tenga botella de agua en el pupitre y beba con frecuencia durante las clases.")
            cursor.drawBullet("PERMISO INMEDIATO AL BAÑO: Sus riñones producen más orina de forma natural (hipostenuria); nunca retrasar el permiso para ir al baño.")
            cursor.drawBullet("CONTROL DE TEMPERATURA Y ABRIGO: Evitar exposición directa a viento frío, lluvia, aire acondicionado intenso o permanecer con ropa húmeda/mojada.")
            cursor.drawBullet("EDUCACIÓN FÍSICA SEGURA: Puede participar a su propio ritmo con descansos libres cuando sienta cansancio o falta de aire, hidratándose antes y después. No forzar carreras extenuantes ni albercas frías.")

            cursor.drawHighlightBox(
                title = "2. QUÉ HACER Y QUÉ NUNCA HACER ANTE UN EPISODIO DE DOLOR",
                lines = listOf(
                    "✓ SÍ HACER: Abrigar con chamarra o manta, ofrecer agua natural a sorbos si está consciente, ubicar en lugar tranquilo y llamar de inmediato a la familia.",
                    "⛔ NUNCA HACER: JAMÁS aplicar hielo, compresas frías ni agua fría sobre la zona de dolor (el frío contrae los vasos sanguíneos y empeora la crisis).",
                    "⛔ NUNCA dar aspirina ni medicamentos sin autorización expresa de los padres o del médico."
                ),
                borderColor = Color.rgb(183, 28, 28),
                fillColor = Color.rgb(255, 235, 238)
            )

            cursor.drawSectionHeading("3. SEÑALES ROJAS PARA LLAMAR A PADRES Y SERVICIO DE EMERGENCIAS (911)")
            cursor.drawBullet("Fiebre (>= 38.3 °C) o escalofríos importantes.")
            cursor.drawBullet("Dificultad para respirar, tos intensa o dolor en pecho/costillas.")
            cursor.drawBullet("Dolor de cabeza intenso súbito, debilidad en cara/brazo/pierna, confusión, dificultad para hablar o convulsiones.")
            cursor.drawBullet("Palidez marcada súbita, desmayo, abdomen inflamado y doloroso, o hinchazón dolorosa de dedos/manos/pies en niños pequeños.")
            cursor.drawBullet("Dolor intenso que no cede tras descanso y abrigo.")

            if (extraFamilyNotes.isNotBlank()) {
                cursor.drawSectionHeading("4. INDICACIONES PARTICULARES DE LA FAMILIA")
                cursor.drawBodyParagraph(extraFamilyNotes)
            }

            cursor.drawBodyParagraph("\nNombre y firma de padre, madre o tutor: ________________________________________   Fecha: ____ / ____ / ________")

            cursor.finishCurrentPage()
            return writeDocumentToCache(context, doc, "Guia_Escuela_Falciforme_${ClinicalCalculators.todayIsoDate()}.pdf")
        } finally {
            doc.close()
        }
    }

    fun sharePdfFile(context: Context, file: File, chooserTitle: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension.replace('_', ' '))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun openOrPrintPdfFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrDefault(false)
        if (!opened) {
            sharePdfFile(context, file, "Abrir o guardar PDF")
        }
    }

    private fun writeDocumentToCache(context: Context, doc: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val target = File(dir, fileName)
        FileOutputStream(target).use { out ->
            doc.writeTo(out)
        }
        return target
    }

    private class PdfPageCursor(
        private val doc: PdfDocument,
        private val headerTitle: String,
        private val generatedDate: String
    ) {
        private val headerBannerPaint = Paint().apply {
            color = Color.rgb(183, 28, 28)
            style = Paint.Style.FILL
        }
        private val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 71, 161)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 235, 238)
            textSize = 9f
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 30, 34)
            textSize = 9.8f
        }
        private val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 30, 34)
            textSize = 9.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 105, 112)
            textSize = 7.8f
        }

        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas = Canvas()
        private var y = TOP_START_Y

        init {
            startNewPage(firstPage = true)
        }

        private fun startNewPage(firstPage: Boolean) {
            finishCurrentPage()
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = doc.startPage(info)
            currentPage = page
            canvas = page.canvas

            if (firstPage) {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 66f, headerBannerPaint)
                val titleLayout = buildStaticLayout(headerTitle, headerTitlePaint, CONTENT_WIDTH.toInt())
                canvas.save()
                canvas.translate(MARGIN_X, 14f)
                titleLayout.draw(canvas)
                canvas.restore()

                val subLayout = buildStaticLayout(
                    "Alerta y Cuidado Falciforme · Generado localmente el $generatedDate",
                    headerSubPaint,
                    CONTENT_WIDTH.toInt()
                )
                canvas.save()
                canvas.translate(MARGIN_X, 46f)
                subLayout.draw(canvas)
                canvas.restore()
                y = 82f
            } else {
                val miniHeader = buildStaticLayout("$headerTitle (cont.)", headerSubPaint.apply {
                    color = Color.rgb(120, 125, 130)
                }, CONTENT_WIDTH.toInt())
                headerSubPaint.color = Color.rgb(255, 235, 238)
                canvas.save()
                canvas.translate(MARGIN_X, 24f)
                miniHeader.draw(canvas)
                canvas.restore()
                y = TOP_START_Y
            }
        }

        fun finishCurrentPage() {
            val page = currentPage ?: return
            val dividerPaint = Paint().apply {
                color = Color.rgb(210, 214, 220)
                strokeWidth = 0.8f
            }
            canvas.drawLine(MARGIN_X, 798f, PAGE_WIDTH - MARGIN_X, 798f, dividerPaint)
            val footerLayout = buildStaticLayout(
                "$FOOTER_DISCLAIMER   [Página $pageNumber]",
                footerPaint,
                CONTENT_WIDTH.toInt()
            )
            canvas.save()
            canvas.translate(MARGIN_X, 804f)
            footerLayout.draw(canvas)
            canvas.restore()

            doc.finishPage(page)
            currentPage = null
        }

        fun drawSectionHeading(title: String) {
            val layout = buildStaticLayout(title, sectionPaint, CONTENT_WIDTH.toInt())
            val needed = layout.height + 14f
            ensureSpace(needed)
            y += 8f
            canvas.save()
            canvas.translate(MARGIN_X, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 2f
            val linePaint = Paint().apply {
                color = Color.rgb(13, 71, 161)
                strokeWidth = 1f
            }
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
            y += 7f
        }

        fun drawBodyParagraph(text: String) {
            val layout = buildStaticLayout(text, bodyPaint, CONTENT_WIDTH.toInt())
            ensureSpace(layout.height + 5f)
            canvas.save()
            canvas.translate(MARGIN_X, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 4f
        }

        fun drawBullet(text: String) {
            val layout = buildStaticLayout("• $text", bodyPaint, (CONTENT_WIDTH - 6f).toInt())
            ensureSpace(layout.height + 4f)
            canvas.save()
            canvas.translate(MARGIN_X + 4f, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 3.5f
        }

        fun drawHighlightBox(
            title: String,
            lines: List<String>,
            borderColor: Int,
            fillColor: Int
        ) {
            val innerWidth = (CONTENT_WIDTH - 20f).toInt()
            val titleLayout = buildStaticLayout(title, boldBodyPaint.apply { color = borderColor }, innerWidth)
            boldBodyPaint.color = Color.rgb(28, 30, 34)
            val lineLayouts = lines.map { buildStaticLayout(it, bodyPaint, innerWidth) }
            val boxHeight = 16f + titleLayout.height + 6f + lineLayouts.sumOf { it.height + 3 } + 6f

            ensureSpace(boxHeight + 8f)
            val boxTop = y
            val boxBottom = y + boxHeight

            val bgPaint = Paint().apply {
                color = fillColor
                style = Paint.Style.FILL
            }
            val strokePaint = Paint().apply {
                color = borderColor
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
            canvas.drawRoundRect(MARGIN_X, boxTop, PAGE_WIDTH - MARGIN_X, boxBottom, 8f, 8f, bgPaint)
            canvas.drawRoundRect(MARGIN_X, boxTop, PAGE_WIDTH - MARGIN_X, boxBottom, 8f, 8f, strokePaint)

            var cursorY = boxTop + 10f
            canvas.save()
            canvas.translate(MARGIN_X + 10f, cursorY)
            titleLayout.draw(canvas)
            canvas.restore()
            cursorY += titleLayout.height + 6f

            lineLayouts.forEach { ll ->
                canvas.save()
                canvas.translate(MARGIN_X + 10f, cursorY)
                ll.draw(canvas)
                canvas.restore()
                cursorY += ll.height + 3f
            }
            y = boxBottom + 8f
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > FOOTER_LIMIT_Y) {
                startNewPage(firstPage = false)
            }
        }

        private fun buildStaticLayout(text: String, paint: TextPaint, widthPx: Int): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(40))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1.5f, 1.0f)
                .setIncludePad(false)
                .build()
        }
    }
}

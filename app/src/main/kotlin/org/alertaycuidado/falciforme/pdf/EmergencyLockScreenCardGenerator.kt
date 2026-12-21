package org.alertaycuidado.falciforme.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.model.EmergencyCountry
import java.io.File
import java.io.FileOutputStream

/**
 * Genera una tarjeta vertical de alto contraste (1080×1920 PNG) lista para usarse como
 * fondo de pantalla de bloqueo o imprimirse como gafete escolar / de mochila.
 */
object EmergencyLockScreenCardGenerator {

    private const val WIDTH = 1080
    private const val HEIGHT = 1920
    private const val PAD_X = 64f
    private const val CONTENT_W = WIDTH - 2 * PAD_X

    fun generateLockScreenCardPng(
        context: Context,
        profile: PatientProfile,
        country: EmergencyCountry?
    ): File {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Fondo oscuro de alto contraste
        canvas.drawColor(Color.rgb(15, 31, 47))

        // Espacio superior reservado (0..430) para reloj y fecha de la pantalla de bloqueo Android
        val topHeaderY = 440f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(183, 28, 28)
        }
        val headerRect = RectF(PAD_X, topHeaderY, WIDTH - PAD_X, topHeaderY + 215f)
        canvas.drawRoundRect(headerRect, 34f, 34f, headerPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("EMERGENCIA MÉDICA", WIDTH / 2f, topHeaderY + 78f, titlePaint)

        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 235, 238)
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ANEMIA DE CÉLULAS FALCIFORMES", WIDTH / 2f, topHeaderY + 132f, subtitlePaint)

        val nonContagiousPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 205, 210)
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("(NO ES CONTAGIOSO · ATENCIÓN PRIORITARIA)", WIDTH / 2f, topHeaderY + 178f, nonContagiousPaint)

        var y = headerRect.bottom + 36f

        // Bloque de datos del paciente
        val ageText = ClinicalCalculators.resolveAgeDisplay(profile.birthDateIso, profile.ageYears)
        val patientLines = listOf(
            "Paciente: ${profile.nameOrInitials.ifBlank { "No registrado" }}",
            "Edad: $ageText   ·   Peso: ${profile.weightKg.ifBlank { "--" }} kg",
            "Genotipo: ${profile.genotype.ifBlank { "HbSS" }}   ·   Hb basal sana: ${profile.baselineHbGdl.ifBlank { "--" }} g/dL",
            "Alergias: ${profile.allergies.ifBlank { "Ninguna registrada" }}",
            "Medicamentos: ${profile.dailyMedications.ifBlank { "Sin registro" }}"
        )
        y = drawCardBlock(
            canvas = canvas,
            topY = y,
            heading = "DATOS DEL PACIENTE",
            lines = patientLines,
            bgColor = Color.rgb(26, 46, 68),
            borderColor = Color.rgb(100, 181, 246),
            headingColor = Color.rgb(144, 202, 249),
            bodyColor = Color.WHITE
        )

        // Bloque crítico: NO APLICAR HIELO
        y = drawCardBlock(
            canvas = canvas,
            topY = y + 26f,
            heading = "⛔ REGLAS VITALES INMEDIATAS",
            lines = listOf(
                "• NUNCA aplicar hielo, compresas frías ni agua fría.",
                "• ABRIGAR con manta/chamarra y evitar corrientes de aire.",
                "• Fiebre ≥ 38.3 °C, dolor de pecho o falta de aire = URGENCIAS YA.",
                "• Dar agua a sorbos SOLO si está despierto y puede tragar."
            ),
            bgColor = Color.rgb(66, 20, 24),
            borderColor = Color.rgb(255, 107, 107),
            headingColor = Color.rgb(255, 138, 128),
            bodyColor = Color.rgb(255, 235, 238)
        )

        // Bloque de contactos
        val emergencyPhone = country?.primaryNumber ?: "911"
        val countryName = country?.name ?: "Local"
        val contactLines = listOf(
            "📞 Familiar SOS: ${profile.emergencyContactName.ifBlank { "Sin nombre" }}" +
                if (profile.emergencyContactRelation.isNotBlank()) " (${profile.emergencyContactRelation})" else "",
            "    Tel.: ${profile.emergencyContactPhone.ifBlank { "Agregar en Mi Ficha" }}",
            "🩺 Hematólogo: ${profile.hematologistName.ifBlank { "Sin registro" }}",
            "    Tel.: ${profile.hematologistPhone.ifBlank { "Agregar en Mi Ficha" }}",
            "🚑 Emergencias ($countryName): $emergencyPhone"
        )
        drawCardBlock(
            canvas = canvas,
            topY = y + 26f,
            heading = "CONTACTOS DE EMERGENCIA",
            lines = contactLines,
            bgColor = Color.rgb(20, 52, 34),
            borderColor = Color.rgb(102, 187, 106),
            headingColor = Color.rgb(165, 214, 167),
            bodyColor = Color.WHITE
        )

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(176, 190, 197)
            textSize = 23f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Alerta y Cuidado Falciforme · Guía gratuita (${ClinicalCalculators.todayIsoDate()})", WIDTH / 2f, HEIGHT - 72f, footerPaint)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "Tarjeta_Emergencia_Bloqueo_${ClinicalCalculators.todayIsoDate()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }

    private fun drawCardBlock(
        canvas: Canvas,
        topY: Float,
        heading: String,
        lines: List<String>,
        bgColor: Int,
        borderColor: Int,
        headingColor: Int,
        bodyColor: Int
    ): Float {
        val innerPadX = 34f
        val innerPadY = 26f
        val textWidth = (CONTENT_W - innerPadX * 2).toInt()

        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headingColor
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bodyColor
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val layouts = lines.map { line ->
            StaticLayout.Builder.obtain(line, 0, line.length, bodyPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.0f)
                .build()
        }
        val totalBodyHeight = layouts.sumOf { it.height + 10 }.toFloat()
        val blockHeight = innerPadY + 42f + totalBodyHeight + innerPadY

        val rect = RectF(PAD_X, topY, WIDTH - PAD_X, topY + blockHeight)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(rect, 28f, 28f, fillPaint)
        canvas.drawRoundRect(rect, 28f, 28f, strokePaint)

        canvas.drawText(heading, PAD_X + innerPadX, topY + innerPadY + 28f, headingPaint)

        var curY = topY + innerPadY + 48f
        layouts.forEach { layout ->
            canvas.save()
            canvas.translate(PAD_X + innerPadX, curY)
            layout.draw(canvas)
            canvas.restore()
            curY += layout.height + 10f
        }
        return rect.bottom
    }

    fun openPngFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/png")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) {
            sharePngFile(context, file, "Abrir o guardar tarjeta de emergencia")
        }
    }

    fun sharePngFile(context: Context, file: File, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Tarjeta de Emergencia Falciforme")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}

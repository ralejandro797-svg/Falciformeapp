package org.alertaycuidado.falciforme.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.alertaycuidado.falciforme.data.backup.LocalBackupManager
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.ReminderCategory
import org.alertaycuidado.falciforme.data.local.ReminderFrequency
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.data.local.VaccineControlRecord
import org.alertaycuidado.falciforme.data.local.VaccineRecordCategory
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.domain.Phase2ClinicalTools
import org.alertaycuidado.falciforme.domain.TransfusionRiskWindow
import org.alertaycuidado.falciforme.model.EmergencyCountry
import org.alertaycuidado.falciforme.pdf.ClinicalPdfGenerator
import org.alertaycuidado.falciforme.pdf.EmergencyLockScreenCardGenerator
import org.alertaycuidado.falciforme.ui.components.DatePickerOutlinedField
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.components.TimePickerOutlinedField
import org.alertaycuidado.falciforme.ui.theme.AppColors
import kotlin.math.roundToInt

private val painBodyZones = listOf(
    "Piernas / Rodillas",
    "Brazos / Hombros",
    "Espalda / Lumbar",
    "Manos / Pies / Dedos",
    "Pecho / Costillas",
    "Abdomen / Bazo",
    "Cabeza",
    "Generalizado"
)

private val painTriggers = listOf(
    "Frío / Lluvia",
    "Falta de líquidos",
    "Fiebre / Infección",
    "Esfuerzo / Deporte",
    "Altitud / Viaje",
    "Estrés / Cansancio",
    "Sin causa clara"
)

private data class ReminderTemplate(
    val title: String,
    val category: ReminderCategory,
    val defaultFrequency: ReminderFrequency,
    val defaultHour: Int,
    val defaultMinute: Int,
    val note: String
)

private val reminderTemplates = listOf(
    ReminderTemplate(
        title = "Hidroxiurea (dosis indicada por médico)",
        category = ReminderCategory.DAILY_MEDICATION,
        defaultFrequency = ReminderFrequency.DAILY,
        defaultHour = 20,
        defaultMinute = 0,
        note = "Tomar con agua conforme al esquema de hematología."
    ),
    ReminderTemplate(
        title = "Penicilina preventiva (pauta médica)",
        category = ReminderCategory.DAILY_MEDICATION,
        defaultFrequency = ReminderFrequency.DAILY,
        defaultHour = 8,
        defaultMinute = 0,
        note = "No suspender sin indicación médica."
    ),
    ReminderTemplate(
        title = "Ácido fólico diario",
        category = ReminderCategory.DAILY_MEDICATION,
        defaultFrequency = ReminderFrequency.DAILY,
        defaultHour = 9,
        defaultMinute = 0,
        note = "Apoyo para producción de glóbulos rojos."
    ),
    ReminderTemplate(
        title = "Quelante de hierro (según indicación)",
        category = ReminderCategory.DAILY_MEDICATION,
        defaultFrequency = ReminderFrequency.DAILY,
        defaultHour = 7,
        defaultMinute = 30,
        note = "Seguir horario respecto a alimentos indicado por tu médico."
    ),
    ReminderTemplate(
        title = "Doppler Transcraneal (DTC) anual",
        category = ReminderCategory.ANNUAL_OR_APPOINTMENT,
        defaultFrequency = ReminderFrequency.ANNUAL_DATE,
        defaultHour = 10,
        defaultMinute = 0,
        note = "Estudio anual recomendado de 2 a 16 años para prevenir ACV."
    ),
    ReminderTemplate(
        title = "Revisión de Oftalmología anual",
        category = ReminderCategory.ANNUAL_OR_APPOINTMENT,
        defaultFrequency = ReminderFrequency.ANNUAL_DATE,
        defaultHour = 10,
        defaultMinute = 0,
        note = "Vigilancia anual de retina desde los 10 años."
    ),
    ReminderTemplate(
        title = "Vacuna Influenza / Neumococo de control",
        category = ReminderCategory.ANNUAL_OR_APPOINTMENT,
        defaultFrequency = ReminderFrequency.ANNUAL_DATE,
        defaultHour = 10,
        defaultMinute = 0,
        note = "Confirmar refuerzo anual antes de temporada invernal."
    ),
    ReminderTemplate(
        title = "Consulta y laboratorios de Hematología",
        category = ReminderCategory.ANNUAL_OR_APPOINTMENT,
        defaultFrequency = ReminderFrequency.SPECIFIC_DATE,
        defaultHour = 9,
        defaultMinute = 0,
        note = "Llevar PDF de Resumen Clínico."
    )
)

private val vaccineTemplates = listOf(
    "Beyfortus (nirsevimab · VSR)" to VaccineRecordCategory.VACCINE,
    "Neumococo (PCV15 / PCV20 / PPSV23)" to VaccineRecordCategory.VACCINE,
    "Meningococo (ACWY y B)" to VaccineRecordCategory.VACCINE,
    "Haemophilus influenzae tipo b (Hib)" to VaccineRecordCategory.VACCINE,
    "Influenza estacional anual" to VaccineRecordCategory.VACCINE,
    "COVID-19 refuerzo anual" to VaccineRecordCategory.VACCINE,
    "Hepatitis B / Hepatitis A" to VaccineRecordCategory.VACCINE,
    "Doppler Transcraneal (DTC) anual" to VaccineRecordCategory.SCREENING,
    "Revisión de Oftalmología (retina)" to VaccineRecordCategory.SCREENING,
    "Ecocardiograma / Función renal anual" to VaccineRecordCategory.SCREENING
)

fun LazyListScope.vaccinesSectionItems(
    vaccines: List<VaccineControlRecord>,
    onAddVaccine: (VaccineControlRecord) -> Unit,
    onUpdateVaccine: (VaccineControlRecord) -> Unit,
    onDeleteVaccine: (Long) -> Unit
) {
    item {
        VaccineControlPanel(
            vaccines = vaccines,
            onAddVaccine = onAddVaccine,
            onUpdateVaccine = onUpdateVaccine,
            onDeleteVaccine = onDeleteVaccine
        )
    }
}

@Composable
private fun VaccineControlPanel(
    vaccines: List<VaccineControlRecord>,
    onAddVaccine: (VaccineControlRecord) -> Unit,
    onUpdateVaccine: (VaccineControlRecord) -> Unit,
    onDeleteVaccine: (Long) -> Unit
) {
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingRecord = vaccines.firstOrNull { it.id == editingId }

    var vaccineName by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.vaccineName.orEmpty()) }
    var category by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.category ?: VaccineRecordCategory.VACCINE) }
    var isApplied by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.isApplied ?: true) }
    var appliedDate by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.appliedDate.orEmpty()) }
    var nextDueDate by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.nextDueDate.orEmpty()) }
    var notes by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.notes.orEmpty()) }
    var errorMsg by rememberSaveable(editingRecord?.id) { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.SafeGreen.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (editingRecord != null) "✏️ Editando Vacuna / Control" else "💉 Registrar Vacuna o Estudio",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SafeGreen
                )
                Text(
                    text = "Plantillas rápidas (toca una para rellenar):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(vaccineTemplates) { (tplName, tplCat) ->
                        FilterChip(
                            selected = vaccineName == tplName,
                            onClick = {
                                vaccineName = tplName
                                category = tplCat
                                errorMsg = null
                            },
                            label = { Text(tplName, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                OutlinedTextField(
                    value = vaccineName,
                    onValueChange = { vaccineName = it; errorMsg = null },
                    label = { Text("Nombre de vacuna o estudio") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(VaccineRecordCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isApplied, onCheckedChange = { isApplied = it })
                    Text(
                        text = if (isApplied) "Aplicada / Realizada" else "Pendiente de aplicar o realizar",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (isApplied) {
                    DatePickerOutlinedField(
                        value = appliedDate,
                        onValueChange = { appliedDate = it; errorMsg = null },
                        label = "Fecha aplicada / realizada",
                        allowFuture = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                DatePickerOutlinedField(
                    value = nextDueDate,
                    onValueChange = { nextDueDate = it; errorMsg = null },
                    label = "Próximo refuerzo / cita (opcional)",
                    allowFuture = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (lote, clínica o resultado)") },
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { err ->
                    Text(
                        text = "⚠️ $err",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.SosRed
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (editingRecord != null) {
                        OutlinedButton(
                            onClick = { editingId = null; errorMsg = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancelar", textAlign = TextAlign.Center)
                        }
                    }
                    Button(
                        onClick = {
                            val cleanName = vaccineName.trim()
                            if (cleanName.isEmpty()) {
                                errorMsg = "Escribe o selecciona el nombre de la vacuna o estudio."
                                return@Button
                            }
                            val validApplied = if (isApplied && appliedDate.isNotBlank()) {
                                ClinicalCalculators.normalizeValidClinicalDate(appliedDate, allowFuture = false)
                                    ?: run {
                                        errorMsg = "La fecha aplicada no es válida o es futura."
                                        return@Button
                                    }
                            } else {
                                ""
                            }
                            val validNext = if (nextDueDate.isNotBlank()) {
                                ClinicalCalculators.normalizeValidClinicalDate(nextDueDate, allowFuture = true)
                                    ?: run {
                                        errorMsg = "La fecha de próximo refuerzo no es válida."
                                        return@Button
                                    }
                            } else {
                                ""
                            }
                            errorMsg = null
                            val record = VaccineControlRecord(
                                id = editingRecord?.id ?: 0L,
                                vaccineName = cleanName,
                                category = category,
                                appliedDate = validApplied,
                                nextDueDate = validNext,
                                isApplied = isApplied,
                                notes = notes.trim(),
                                createdAt = editingRecord?.createdAt ?: System.currentTimeMillis()
                            )
                            if (editingRecord != null) {
                                onUpdateVaccine(record)
                                editingId = null
                            } else {
                                onAddVaccine(record)
                            }
                            vaccineName = ""
                            appliedDate = ""
                            nextDueDate = ""
                            notes = ""
                            isApplied = true
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidGreenButton),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (editingRecord != null) "Actualizar" else "Guardar en Carnet",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        SectionHeader(
            title = "Carnet Registrado (${vaccines.size})",
            subtitle = "Se incluye automáticamente en el PDF de Resumen Clínico para tu hematólogo."
        )

        if (vaccines.isEmpty()) {
            EmptyPhase2Card("Aún no hay vacunas o controles guardados. Toca una plantilla arriba (ej. Beyfortus, Neumococo, Influenza o Doppler Transcraneal) para llevar tu carnet al día.")
        } else {
            vaccines.forEach { record ->
                val accent = if (record.isApplied) AppColors.SafeGreen else AppColors.AmberAlert
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (if (record.isApplied) "✅ " else "⏳ ") + record.vaccineName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { editingId = record.id }) {
                                Text("Editar", color = AppColors.ClinicalBlue, maxLines = 1, softWrap = false)
                            }
                            TextButton(
                                onClick = {
                                    if (editingId == record.id) editingId = null
                                    onDeleteVaccine(record.id)
                                }
                            ) {
                                Text("Eliminar", color = AppColors.SosRed, maxLines = 1, softWrap = false)
                            }
                        }
                        Text(
                            text = "${record.category.label} · ${if (record.isApplied) "Aplicada" else "Pendiente"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (record.appliedDate.isNotBlank()) {
                            Text("• Aplicada / realizada: ${record.appliedDate}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (record.nextDueDate.isNotBlank()) {
                            Text("• Próximo refuerzo / cita: ${record.nextDueDate}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (record.notes.isNotBlank()) {
                            Text("• Notas: ${record.notes}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.painDiarySectionItems(
    painEpisodes: List<PainEpisodeRecord>,
    onAddPainEpisode: (PainEpisodeRecord) -> Unit,
    onUpdatePainEpisode: (PainEpisodeRecord) -> Unit = {},
    onDeletePainEpisode: (Long) -> Unit
) {
    item {
        PainDiaryPanel(
            painEpisodes = painEpisodes,
            onAddPainEpisode = onAddPainEpisode,
            onUpdatePainEpisode = onUpdatePainEpisode,
            onDeletePainEpisode = onDeletePainEpisode
        )
    }
}

@Composable
private fun PainDiaryPanel(
    painEpisodes: List<PainEpisodeRecord>,
    onAddPainEpisode: (PainEpisodeRecord) -> Unit,
    onUpdatePainEpisode: (PainEpisodeRecord) -> Unit,
    onDeletePainEpisode: (Long) -> Unit
) {
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingEpisode = painEpisodes.firstOrNull { it.id == editingId }
    val erCount = painEpisodes.count { it.wentToEr }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PainEpisodeEntryForm(
            editingRecord = editingEpisode,
            onCancelEdit = { editingId = null },
            onAddPainEpisode = onAddPainEpisode,
            onUpdatePainEpisode = { updated ->
                onUpdatePainEpisode(updated)
                editingId = null
            }
        )
        SectionHeader(
            title = "Historial de Dolor (${painEpisodes.size})",
            subtitle = if (painEpisodes.isEmpty()) {
                "Útil para identificar desencadenantes y llevar un resumen claro a consulta."
            } else {
                "$erCount episodio(s) requirieron valoración en Urgencias."
            }
        )
        if (painEpisodes.isEmpty()) {
            EmptyPhase2Card("Aún no hay episodios registrados en tu bitácora. Puedes anotar intensidad con caritas (0–10), zona corporal, desencadenante y qué ayudó a aliviarlo.")
        } else {
            painEpisodes.forEach { episode ->
                PainEpisodeHistoryCard(
                    episode = episode,
                    onEdit = { editingId = episode.id },
                    onDelete = {
                        if (editingId == episode.id) editingId = null
                        onDeletePainEpisode(episode.id)
                    }
                )
            }
        }
    }
}

@Composable
fun PainEpisodeEntryForm(
    editingRecord: PainEpisodeRecord? = null,
    onCancelEdit: () -> Unit = {},
    onAddPainEpisode: (PainEpisodeRecord) -> Unit,
    onUpdatePainEpisode: (PainEpisodeRecord) -> Unit = {}
) {
    var episodeDate by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.episodeDate ?: ClinicalCalculators.todayIsoDate()) }
    var dateError by rememberSaveable(editingRecord?.id) { mutableStateOf<String?>(null) }
    val initialTimeParts = editingRecord?.timeOfDay?.split(":").orEmpty()
    var hourText by rememberSaveable(editingRecord?.id) { mutableStateOf(initialTimeParts.getOrNull(0).orEmpty()) }
    var minuteText by rememberSaveable(editingRecord?.id) { mutableStateOf(initialTimeParts.getOrNull(1).orEmpty()) }
    var intensity by rememberSaveable(editingRecord?.id) { mutableIntStateOf(editingRecord?.intensity ?: 4) }
    val initialZoneMatchesPreset = editingRecord != null && editingRecord.bodyZone in painBodyZones
    var bodyZone by rememberSaveable(editingRecord?.id) {
        mutableStateOf(if (initialZoneMatchesPreset) editingRecord.bodyZone else painBodyZones.first())
    }
    var customZone by rememberSaveable(editingRecord?.id) {
        mutableStateOf(if (editingRecord != null && !initialZoneMatchesPreset) editingRecord.bodyZone else "")
    }
    var durationLabel by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.durationLabel.orEmpty()) }
    var trigger by rememberSaveable(editingRecord?.id) {
        mutableStateOf(editingRecord?.probableTrigger?.ifBlank { painTriggers.first() } ?: painTriggers.first())
    }
    var actionsAndRelief by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.actionsAndRelief.orEmpty()) }
    var wentToEr by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.wentToEr ?: false) }
    var notes by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.notes.orEmpty()) }

    val activeZone = customZone.trim().ifBlank { bodyZone }
    val zoneWarning = Phase2ClinicalTools.highRiskPainWarningForZone(activeZone)
    val (faceEmoji, faceLabel) = Phase2ClinicalTools.painFaceForIntensity(intensity)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (editingRecord != null) "✏️ Editando Episodio (${editingRecord.episodeDate})" else "😣 Registrar Episodio de Dolor",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = AppColors.ClinicalBlue
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DatePickerOutlinedField(
                    value = episodeDate,
                    onValueChange = { episodeDate = it; dateError = null },
                    label = "Fecha",
                    isError = dateError != null,
                    allowFuture = false,
                    modifier = Modifier.weight(1.25f)
                )
                TimePickerOutlinedField(
                    hourText = hourText,
                    minuteText = minuteText,
                    onTimePicked = { h, m -> hourText = h; minuteText = m },
                    label = "Hora",
                    modifier = Modifier.weight(0.95f)
                )
            }

            Surface(
                color = if (intensity >= 7) AppColors.SosRedContainer else AppColors.AmberContainer,
                contentColor = if (intensity >= 7) AppColors.OnSosRedContainer else AppColors.OnAmberContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "$faceEmoji  Intensidad: $intensity / 10 — $faceLabel",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (intensity >= 7) AppColors.SosRed else AppColors.OnAmberContainer
                    )
                    Slider(
                        value = intensity.toFloat(),
                        onValueChange = { intensity = it.roundToInt().coerceIn(0, 10) },
                        valueRange = 0f..10f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = if (intensity >= 7) AppColors.SosRed else AppColors.AmberAlert,
                            activeTrackColor = if (intensity >= 7) AppColors.SosRed else AppColors.AmberAlert
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(0 to "😊 0", 2 to "🙂 2", 4 to "😐 4", 6 to "😟 6", 8 to "😢 8", 10 to "😭 10")
                            .forEach { (valInt, chipText) ->
                                Text(
                                    text = chipText,
                                    fontSize = 11.sp,
                                    fontWeight = if (intensity == valInt) FontWeight.ExtraBold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clickable { intensity = valInt }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                    }
                }
            }

            Text(
                text = "Zona del cuerpo afectada:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(painBodyZones) { z ->
                    FilterChip(
                        selected = bodyZone == z && customZone.isBlank(),
                        onClick = {
                            bodyZone = z
                            customZone = ""
                        },
                        label = { Text(z) }
                    )
                }
            }

            OutlinedTextField(
                value = customZone,
                onValueChange = { customZone = it },
                label = { Text("Otra zona específica (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (zoneWarning != null) {
                Surface(
                    color = AppColors.SosRedContainer,
                    contentColor = AppColors.OnSosRedContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, AppColors.SosRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🚨 $zoneWarning",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.OnSosRedContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Text(
                text = "Posible desencadenante:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(painTriggers) { t ->
                    FilterChip(
                        selected = trigger == t,
                        onClick = { trigger = t },
                        label = { Text(t) }
                    )
                }
            }

            OutlinedTextField(
                value = durationLabel,
                onValueChange = { durationLabel = it },
                label = { Text("Duración (ej. 3 horas, 2 días)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = actionsAndRelief,
                onValueChange = { actionsAndRelief = it },
                label = { Text("Qué ayudó / medidas aplicadas") },
                placeholder = { Text("Ej. abrigo, hidratación, plan médico") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = wentToEr, onCheckedChange = { wentToEr = it })
                Text(
                    text = "Requirió acudir a Urgencias u hospitalización",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notas adicionales (opcional)") },
                modifier = Modifier.fillMaxWidth()
            )

            dateError?.let { err ->
                Text(
                    text = "⚠️ $err",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SosRed
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editingRecord != null) {
                    OutlinedButton(
                        onClick = { onCancelEdit(); dateError = null },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar", textAlign = TextAlign.Center)
                    }
                }
                Button(
                    onClick = {
                        val raw = episodeDate.ifBlank { ClinicalCalculators.todayIsoDate() }
                        val validDate = ClinicalCalculators.normalizeValidClinicalDate(raw, allowFuture = false)
                        if (validDate == null) {
                            dateError = "Usa una fecha válida (AAAA-MM-DD o DD/MM/AAAA, no futura)."
                            return@Button
                        }
                        dateError = null
                        episodeDate = validDate
                        val formattedTime = if (hourText.isNotBlank() && minuteText.isNotBlank()) {
                            "${hourText.padStart(2, '0')}:${minuteText.padStart(2, '0')}"
                        } else {
                            ""
                        }
                        val record = PainEpisodeRecord(
                            id = editingRecord?.id ?: 0L,
                            episodeDate = validDate,
                            timeOfDay = formattedTime,
                            intensity = intensity,
                            bodyZone = activeZone,
                            durationLabel = durationLabel.trim(),
                            probableTrigger = trigger,
                            actionsAndRelief = actionsAndRelief.trim(),
                            wentToEr = wentToEr,
                            notes = notes.trim(),
                            createdAt = editingRecord?.createdAt ?: System.currentTimeMillis()
                        )
                        if (editingRecord != null) onUpdatePainEpisode(record) else onAddPainEpisode(record)
                        hourText = ""
                        minuteText = ""
                        durationLabel = ""
                        actionsAndRelief = ""
                        wentToEr = false
                        notes = ""
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (editingRecord != null) "Actualizar" else "Guardar episodio",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun PainEpisodeHistoryCard(
    episode: PainEpisodeRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (emoji, label) = Phase2ClinicalTools.painFaceForIntensity(episode.intensity)
    val accent = if (episode.wentToEr || episode.intensity >= 7) AppColors.SosRed else AppColors.AmberAlert

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$emoji ${episode.episodeDate} · Dolor ${episode.intensity}/10",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onEdit) {
                    Text("Editar", color = AppColors.ClinicalBlue, maxLines = 1, softWrap = false)
                }
                TextButton(onClick = onDelete) {
                    Text(
                        text = "Eliminar",
                        color = AppColors.SosRed,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Text("• Escala: $label · Zona: ${episode.bodyZone}", style = MaterialTheme.typography.bodySmall)
            if (episode.timeOfDay.isNotBlank() || episode.durationLabel.isNotBlank()) {
                val timeParts = listOfNotNull(
                    episode.timeOfDay.takeIf { it.isNotBlank() }?.let { "Hora: $it" },
                    episode.durationLabel.takeIf { it.isNotBlank() }?.let { "Duración: $it" }
                )
                Text("• ${timeParts.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall)
            }
            if (episode.probableTrigger.isNotBlank()) {
                Text("• Desencadenante: ${episode.probableTrigger}", style = MaterialTheme.typography.bodySmall)
            }
            if (episode.actionsAndRelief.isNotBlank()) {
                Text("• Qué ayudó: ${episode.actionsAndRelief}", style = MaterialTheme.typography.bodySmall)
            }
            if (episode.wentToEr) {
                Text(
                    text = "🚨 Requirió acudir a Urgencias",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SosRed
                )
            }
            if (episode.notes.isNotBlank()) {
                Text("• Notas: ${episode.notes}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

fun LazyListScope.careRemindersSectionItems(
    reminders: List<CareReminderRecord>,
    onAddReminder: (CareReminderRecord) -> Unit,
    onUpdateReminder: (CareReminderRecord) -> Unit = {},
    onMarkReminderCompleted: (Long) -> Unit = {},
    onToggleReminder: (Long, Boolean) -> Unit,
    onDeleteReminder: (Long) -> Unit
) {
    item {
        CareRemindersPanel(
            reminders = reminders,
            onAddReminder = onAddReminder,
            onUpdateReminder = onUpdateReminder,
            onMarkReminderCompleted = onMarkReminderCompleted,
            onToggleReminder = onToggleReminder,
            onDeleteReminder = onDeleteReminder
        )
    }
}

@Composable
private fun CareRemindersPanel(
    reminders: List<CareReminderRecord>,
    onAddReminder: (CareReminderRecord) -> Unit,
    onUpdateReminder: (CareReminderRecord) -> Unit,
    onMarkReminderCompleted: (Long) -> Unit,
    onToggleReminder: (Long, Boolean) -> Unit,
    onDeleteReminder: (Long) -> Unit
) {
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingReminder = reminders.firstOrNull { it.id == editingId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CareReminderEntryForm(
            editingRecord = editingReminder,
            onCancelEdit = { editingId = null },
            onAddReminder = onAddReminder,
            onUpdateReminder = { updated ->
                onUpdateReminder(updated)
                editingId = null
            }
        )
        SectionHeader(
            title = "Mis Recordatorios Locales (${reminders.size})",
            subtitle = "Alertas con botones 'Ya la tomé' y 'Posponer 15 min'. Se reprograman tras reiniciar el equipo."
        )
        if (reminders.isEmpty()) {
            EmptyPhase2Card("Aún no tienes recordatorios programados. Toca alguna plantilla arriba (ej. Hidroxiurea, Penicilina o Doppler Transcraneal anual) para crear uno en segundos.")
        } else {
            reminders.forEach { reminder ->
                CareReminderCard(
                    record = reminder,
                    onMarkCompleted = { onMarkReminderCompleted(reminder.id) },
                    onEdit = { editingId = reminder.id },
                    onToggle = { checked -> onToggleReminder(reminder.id, checked) },
                    onDelete = {
                        if (editingId == reminder.id) editingId = null
                        onDeleteReminder(reminder.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun CareReminderEntryForm(
    editingRecord: CareReminderRecord?,
    onCancelEdit: () -> Unit,
    onAddReminder: (CareReminderRecord) -> Unit,
    onUpdateReminder: (CareReminderRecord) -> Unit
) {
    val context = LocalContext.current
    var title by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.title.orEmpty()) }
    var category by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.category ?: ReminderCategory.DAILY_MEDICATION) }
    var frequency by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.frequency ?: ReminderFrequency.DAILY) }
    var hourText by rememberSaveable(editingRecord?.id) { mutableStateOf((editingRecord?.hour ?: 8).toString().padStart(2, '0')) }
    var minuteText by rememberSaveable(editingRecord?.id) { mutableStateOf((editingRecord?.minute ?: 0).toString().padStart(2, '0')) }
    var targetDate by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.targetDate?.ifBlank { ClinicalCalculators.todayIsoDate() } ?: ClinicalCalculators.todayIsoDate()) }
    var note by rememberSaveable(editingRecord?.id) { mutableStateOf(editingRecord?.note.orEmpty()) }
    var errorMsg by rememberSaveable(editingRecord?.id) { mutableStateOf<String?>(null) }

    var hasNotificationPermission by rememberSaveable {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    fun checkBatteryIgnored(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
    var isIgnoringBatteryOpt by rememberSaveable { mutableStateOf(checkBatteryIgnored()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isIgnoringBatteryOpt = checkBatteryIgnored()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun trySaveReminder() {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            errorMsg = "Escribe el nombre del medicamento, vacuna o estudio."
            return
        }
        val h = hourText.trim().toIntOrNull()
        val m = minuteText.trim().toIntOrNull()
        if (h == null || h !in 0..23 || m == null || m !in 0..59) {
            errorMsg = "Escribe una hora válida entre 00:00 y 23:59."
            return
        }
        val dateValue = if (frequency == ReminderFrequency.DAILY) "" else targetDate.trim()
        if (frequency != ReminderFrequency.DAILY) {
            val previewNext = Phase2ClinicalTools.computeNextReminderTriggerMillis(
                frequency = frequency,
                hour = h,
                minute = m,
                targetDateIso = dateValue,
                nowMillis = System.currentTimeMillis()
            )
            if (previewNext == null) {
                errorMsg = if (frequency == ReminderFrequency.SPECIFIC_DATE) {
                    "Usa formato AAAA-MM-DD con fecha y hora futuras."
                } else {
                    "Usa formato AAAA-MM-DD válido para calcular el aniversario anual."
                }
                return
            }
        }
        errorMsg = null
        val record = CareReminderRecord(
            id = editingRecord?.id ?: 0L,
            title = cleanTitle,
            category = category,
            frequency = frequency,
            hour = h,
            minute = m,
            targetDate = dateValue,
            note = note.trim(),
            isEnabled = editingRecord?.isEnabled ?: true,
            lastCompletedAt = editingRecord?.lastCompletedAt.orEmpty(),
            createdAt = editingRecord?.createdAt ?: System.currentTimeMillis()
        )
        if (editingRecord != null) {
            onUpdateReminder(record)
        } else {
            onAddReminder(record)
        }
        title = ""
        note = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            Surface(
                color = AppColors.AmberContainer,
                contentColor = AppColors.OnAmberContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AppColors.AmberAlert),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "🔔 Permite notificaciones en Android para escuchar y ver tus recordatorios a tiempo.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.OnAmberContainer
                    )
                    OutlinedButton(
                        onClick = {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    ) {
                        Text("Activar permiso de notificaciones")
                    }
                }
            }
        }

        if (!isIgnoringBatteryOpt) {
            Surface(
                color = AppColors.ClinicalBlueContainer,
                contentColor = AppColors.OnClinicalBlueContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "🔋 Para que tus recordatorios suenen puntuales (especialmente en Samsung, Xiaomi, Motorola o Huawei), abre Ajustes de la app → Batería → selecciona 'Sin restricciones' o 'No optimizar'.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.OnClinicalBlueContainer
                    )
                    OutlinedButton(
                        onClick = {
                            val appDetailsIntent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            val opened = runCatching {
                                context.startActivity(appDetailsIntent)
                                true
                            }.getOrDefault(false)
                            if (!opened) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        }
                    ) {
                        Text("⚙️ Abrir ajustes de batería de la app")
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (editingRecord != null) "✏️ Editando Recordatorio" else "⏰ Nuevo Recordatorio Local",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue
                )
                Text(
                    text = "Plantillas sugeridas (toca una para rellenar; ajusta el horario indicado por tu médico):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(reminderTemplates) { tpl ->
                        FilterChip(
                            selected = title == tpl.title,
                            onClick = {
                                title = tpl.title
                                category = tpl.category
                                frequency = tpl.defaultFrequency
                                hourText = tpl.defaultHour.toString().padStart(2, '0')
                                minuteText = tpl.defaultMinute.toString().padStart(2, '0')
                                note = tpl.note
                                errorMsg = null
                            },
                            label = { Text(tpl.title) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Qué recordar (medicamento o cita)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ReminderCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Text(
                    text = "Frecuencia:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ReminderFrequency.entries) { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq; errorMsg = null },
                            label = { Text(freq.label) }
                        )
                    }
                }

                TimePickerOutlinedField(
                    hourText = hourText,
                    minuteText = minuteText,
                    onTimePicked = { h, m -> hourText = h; minuteText = m; errorMsg = null },
                    label = "Hora del recordatorio (toca 🕒)",
                    modifier = Modifier.fillMaxWidth()
                )

                if (frequency != ReminderFrequency.DAILY) {
                    DatePickerOutlinedField(
                        value = targetDate,
                        onValueChange = { targetDate = it; errorMsg = null },
                        label = if (frequency == ReminderFrequency.ANNUAL_DATE) {
                            "Fecha base anual (AAAA-MM-DD)"
                        } else {
                            "Fecha de la cita (AAAA-MM-DD)"
                        },
                        allowFuture = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota personal (opcional)") },
                    placeholder = { Text("Ej. con comida, llevar análisis") },
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let { err ->
                    Text(
                        text = "⚠️ $err",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.SosRed
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (editingRecord != null) {
                        OutlinedButton(
                            onClick = { onCancelEdit(); errorMsg = null },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancelar", textAlign = TextAlign.Center)
                        }
                    }
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            trySaveReminder()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (editingRecord != null) "Actualizar" else "Programar recordatorio",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CareReminderCard(
    record: CareReminderRecord,
    onMarkCompleted: () -> Unit,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val timeLabel = Phase2ClinicalTools.formatHourMinute(record.hour, record.minute)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (record.isEnabled) AppColors.SafeGreen.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (record.isEnabled) AppColors.ClinicalBlue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${record.category.label} · ${record.frequency.label} · $timeLabel" +
                            if (record.targetDate.isNotBlank()) " (${record.targetDate})" else "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = record.isEnabled,
                    onCheckedChange = onToggle
                )
            }
            if (record.note.isNotBlank()) {
                Text("• ${record.note}", style = MaterialTheme.typography.bodySmall)
            }
            if (record.lastCompletedAt.isNotBlank()) {
                Text(
                    text = "✓ Última toma/confirmación: ${record.lastCompletedAt}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.SafeGreen
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onMarkCompleted) {
                    Text("✓ Tomada", color = AppColors.SafeGreen, maxLines = 1, softWrap = false)
                }
                TextButton(onClick = onEdit) {
                    Text("Editar", color = AppColors.ClinicalBlue, maxLines = 1, softWrap = false)
                }
                TextButton(onClick = onDelete) {
                    Text("Eliminar", color = AppColors.SosRed, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

fun LazyListScope.pdfExportSectionItems(
    profile: PatientProfile,
    selectedCountry: EmergencyCountry? = null,
    labs: List<LabResultRecord>,
    transfusions: List<TransfusionRecord>,
    painEpisodes: List<PainEpisodeRecord>,
    vaccines: List<VaccineControlRecord> = emptyList(),
    riskWindow: TransfusionRiskWindow?,
    onBuildBackupJson: () -> String = { "" },
    onRestoreBackupJson: (String) -> Result<String> = { Result.failure(IllegalStateException("No disponible")) }
) {
    item {
        PdfExportPanel(
            profile = profile,
            selectedCountry = selectedCountry,
            labs = labs,
            transfusions = transfusions,
            painEpisodes = painEpisodes,
            vaccines = vaccines,
            riskWindow = riskWindow,
            onBuildBackupJson = onBuildBackupJson,
            onRestoreBackupJson = onRestoreBackupJson
        )
    }
}

@Composable
private fun PdfExportPanel(
    profile: PatientProfile,
    selectedCountry: EmergencyCountry?,
    labs: List<LabResultRecord>,
    transfusions: List<TransfusionRecord>,
    painEpisodes: List<PainEpisodeRecord>,
    vaccines: List<VaccineControlRecord>,
    riskWindow: TransfusionRiskWindow?,
    onBuildBackupJson: () -> String,
    onRestoreBackupJson: (String) -> Result<String>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var destinationAltitude by rememberSaveable { mutableStateOf("") }
    var travelDates by rememberSaveable { mutableStateOf("") }
    var airlineOrTransport by rememberSaveable { mutableStateOf("") }
    var destinationHospital by rememberSaveable { mutableStateOf("") }

    var schoolName by rememberSaveable { mutableStateOf("") }
    var gradeOrTeacher by rememberSaveable { mutableStateOf("") }
    var schoolExtraNotes by rememberSaveable { mutableStateOf("") }

    var isGenerating by rememberSaveable { mutableStateOf(false) }
    var statusMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRestoreJson by rememberSaveable { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isGenerating = true
            statusMessage = "⏳ Guardando respaldo local..."
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val jsonText = onBuildBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        LocalBackupManager.writeTextToStream(out, jsonText)
                    } ?: error("No se pudo abrir el archivo de destino.")
                }
            }
            isGenerating = false
            statusMessage = result.fold(
                onSuccess = { "✅ Respaldo guardado correctamente en tu dispositivo." },
                onFailure = { "⚠️ Error al guardar respaldo: ${it.message ?: "error inesperado"}" }
            )
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        LocalBackupManager.readTextFromStream(input)
                    } ?: error("No se pudo leer el archivo seleccionado.")
                }
            }
            result.onSuccess { rawJson ->
                val check = LocalBackupManager.decodeBackupJson(rawJson)
                check.onSuccess {
                    pendingRestoreJson = rawJson
                }.onFailure { err ->
                    statusMessage = "⚠️ Archivo inválido: ${err.message ?: "formato no reconocido"}"
                }
            }.onFailure { err ->
                statusMessage = "⚠️ No se pudo abrir el archivo: ${err.message ?: "error inesperado"}"
            }
        }
    }

    pendingRestoreJson?.let { rawToRestore ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("¿Restaurar respaldo local?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Esto reemplazará los datos actuales de tu Ficha Basal, análisis, transfusiones, bitácora, vacunas y recordatorios con los del archivo seleccionado.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestoreJson = null
                        scope.launch {
                            val res = withContext(Dispatchers.IO) { onRestoreBackupJson(rawToRestore) }
                            statusMessage = res.fold(
                                onSuccess = { "✅ $it" },
                                onFailure = { "⚠️ No se pudo restaurar: ${it.message ?: "error inesperado"}" }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton)
                ) {
                    Text("Sí, restaurar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    fun exportLockScreenPng(shareDirectly: Boolean) {
        if (isGenerating) return
        scope.launch {
            isGenerating = true
            statusMessage = "⏳ Generando tarjeta PNG para pantalla de bloqueo..."
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    EmergencyLockScreenCardGenerator.generateLockScreenCardPng(
                        context = context,
                        profile = profile,
                        country = selectedCountry
                    )
                }
            }
            isGenerating = false
            result.onSuccess { file ->
                statusMessage = "✅ Tarjeta lista: ${file.name}"
                if (shareDirectly) {
                    EmergencyLockScreenCardGenerator.sharePngFile(context, file, "Guardar o compartir tarjeta de emergencia")
                } else {
                    EmergencyLockScreenCardGenerator.openPngFile(context, file)
                }
            }.onFailure { err ->
                statusMessage = "⚠️ No se pudo generar la imagen: ${err.message ?: "error inesperado"}"
            }
        }
    }

    fun exportPdf(shareDirectly: Boolean, generator: () -> java.io.File) {
        if (isGenerating) return
        scope.launch {
            isGenerating = true
            statusMessage = "⏳ Generando documento PDF en tu teléfono..."
            val result = withContext(Dispatchers.IO) {
                runCatching { generator() }
            }
            isGenerating = false
            result.onSuccess { file ->
                statusMessage = "✅ PDF listo: ${file.name}"
                if (shareDirectly) {
                    ClinicalPdfGenerator.sharePdfFile(context, file, "Compartir PDF")
                } else {
                    ClinicalPdfGenerator.openOrPrintPdfFile(context, file)
                }
            }.onFailure { err ->
                statusMessage = "⚠️ No se pudo generar el PDF: ${err.message ?: "error inesperado"}"
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        statusMessage?.let { msg ->
            Surface(
                color = AppColors.ClinicalBlueContainer,
                contentColor = AppColors.OnClinicalBlueContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.OnClinicalBlueContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // 1. Resumen Clínico Integral
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📄 1. Resumen Clínico para Consulta Médica",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue
                )
                Text(
                    text = "Incluye tu Ficha Basal, ventana post-transfusión (si aplica), ${transfusions.size} transfusiones, ${labs.size} análisis, ${painEpisodes.size} episodios de dolor y ${vaccines.size} vacunas/controles.",
                    style = MaterialTheme.typography.bodySmall
                )
                PdfActionButtons(
                    enabled = !isGenerating,
                    onShare = {
                        exportPdf(shareDirectly = true) {
                            ClinicalPdfGenerator.generateClinicalSummaryPdf(
                                context, profile, labs, transfusions, painEpisodes, riskWindow, vaccines
                            )
                        }
                    },
                    onOpen = {
                        exportPdf(shareDirectly = false) {
                            ClinicalPdfGenerator.generateClinicalSummaryPdf(
                                context, profile, labs, transfusions, painEpisodes, riskWindow, vaccines
                            )
                        }
                    }
                )
            }
        }

        // 2. Carta Médica de Viaje / Avión
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.TealSupport.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "✈️ 2. Carta Médica y Plan de Viaje / Avión",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TealSupport
                )
                Text(
                    text = "Plantilla rellenable con medidas contra hipoxia por altura/cabina y trombosis en viajes, con espacio para firma y sello de tu hematólogo.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = destinationAltitude,
                    onValueChange = { destinationAltitude = it },
                    label = { Text("Destino y altitud aproximada") },
                    placeholder = { Text("Ej. CDMX 2,240 m") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = travelDates,
                        onValueChange = { travelDates = it },
                        label = { Text("Fechas de viaje") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = airlineOrTransport,
                        onValueChange = { airlineOrTransport = it },
                        label = { Text("Transporte / vuelo") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = destinationHospital,
                    onValueChange = { destinationHospital = it },
                    label = { Text("Hospital de referencia en destino") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                PdfActionButtons(
                    enabled = !isGenerating,
                    onShare = {
                        exportPdf(shareDirectly = true) {
                            ClinicalPdfGenerator.generateTravelMedicalLetterPdf(
                                context, profile, destinationAltitude, travelDates, airlineOrTransport, destinationHospital
                            )
                        }
                    },
                    onOpen = {
                        exportPdf(shareDirectly = false) {
                            ClinicalPdfGenerator.generateTravelMedicalLetterPdf(
                                context, profile, destinationAltitude, travelDates, airlineOrTransport, destinationHospital
                            )
                        }
                    }
                )
            }
        }

        // 3. Guía Rápida para Escuela / Guardería
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.SafeGreen.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "🏫 3. Guía y Carta para Escuela o Guardería",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SafeGreen
                )
                Text(
                    text = "Explica a maestras y directivos hidratación libre, permiso inmediato al baño, abrigo, educación física segura, prohibición de hielo y señales de alarma.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = schoolName,
                    onValueChange = { schoolName = it },
                    label = { Text("Nombre de la escuela o guardería") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = gradeOrTeacher,
                    onValueChange = { gradeOrTeacher = it },
                    label = { Text("Grado, grupo o nombre del docente") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = schoolExtraNotes,
                    onValueChange = { schoolExtraNotes = it },
                    label = { Text("Indicaciones de la familia (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                PdfActionButtons(
                    enabled = !isGenerating,
                    onShare = {
                        exportPdf(shareDirectly = true) {
                            ClinicalPdfGenerator.generateSchoolCareGuidePdf(
                                context, profile, schoolName, gradeOrTeacher, schoolExtraNotes
                            )
                        }
                    },
                    onOpen = {
                        exportPdf(shareDirectly = false) {
                            ClinicalPdfGenerator.generateSchoolCareGuidePdf(
                                context, profile, schoolName, gradeOrTeacher, schoolExtraNotes
                            )
                        }
                    }
                )
            }
        }

        // 4. Tarjeta PNG para Pantalla de Bloqueo / Gafete Escolar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.SosRed.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "🖼️ 4. Tarjeta para Pantalla de Bloqueo / Gafete (PNG)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SosRed
                )
                Text(
                    text = "Imagen vertical de alto contraste (1080×1920) con diagnóstico, genotipo, Hb basal, alergias, 'NO APLICAR HIELO', familiar y hematólogo. Ideal como fondo de pantalla bloqueada o credencial escolar.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { exportLockScreenPng(shareDirectly = true) },
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidRedButton)
                    ) {
                        Text(
                            text = "Guardar / Compartir",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                    OutlinedButton(
                        onClick = { exportLockScreenPng(shareDirectly = false) },
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Ver",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 5. Respaldo y Restauración Local (.json)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "💾 5. Respaldo y Restauración Local (.json)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue
                )
                Text(
                    text = "Guarda una copia privada de tu ficha, análisis, transfusiones, dolor, vacunas y recordatorios antes de cambiar o formatear tu teléfono. Ningún dato sale a servidores.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            exportBackupLauncher.launch("Respaldo_Falciforme_${ClinicalCalculators.todayIsoDate()}.json")
                        },
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton)
                    ) {
                        Text(
                            text = "📤 Exportar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "📥 Restaurar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfActionButtons(
    enabled: Boolean,
    onShare: () -> Unit,
    onOpen: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onShare,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton)
        ) {
            Text(
                text = "📤 Compartir PDF",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }
        OutlinedButton(
            onClick = onOpen,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Ver",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EmptyPhase2Card(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(14.dp)
        )
    }
}

package org.alertaycuidado.falciforme.data.backup

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.ReminderCategory
import org.alertaycuidado.falciforme.data.local.ReminderFrequency
import org.alertaycuidado.falciforme.data.local.SosTriggerMode
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.data.local.VaccineControlRecord
import org.alertaycuidado.falciforme.data.local.VaccineRecordCategory
import java.io.File
import java.io.InputStream
import java.io.OutputStream

@Serializable
data class BackupProfileDto(
    val hasAcceptedDisclaimer: Boolean = false,
    val countryCode: String = "MX",
    val sosMode: String = "HOLD_2S",
    val nameOrInitials: String = "",
    val birthDateIso: String = "",
    val ageYears: String = "",
    val weightKg: String = "",
    val genotype: String = "HbSS",
    val baselineHbGdl: String = "",
    val baselineHbDate: String = "",
    val bloodTypeAndPhenotype: String = "",
    val alloantibodies: String = "",
    val dailyMedications: String = "",
    val homePainPlan: String = "",
    val allergies: String = "",
    val riskHistory: String = "",
    val hematologistName: String = "",
    val hematologistPhone: String = "",
    val emergencyContactName: String = "",
    val emergencyContactRelation: String = "",
    val emergencyContactPhone: String = ""
)

@Serializable
data class BackupLabDto(
    val testDate: String,
    val hbGdl: String = "",
    val hematocritPct: String = "",
    val reticulocytesPct: String = "",
    val leukocytes: String = "",
    val ancNeutrophils: String = "",
    val platelets: String = "",
    val bilirubin: String = "",
    val ferritinNgMl: String = "",
    val creatinineMgDl: String = "",
    val tcdStatus: String = "",
    val notes: String = "",
    val createdAt: Long = 0L
)

@Serializable
data class BackupTransfusionDto(
    val transfusionDate: String,
    val transfusionType: String,
    val unitsCount: Int = 1,
    val preHbGdl: String = "",
    val postHbGdl: String = "",
    val hospital: String = "",
    val hadReaction: Boolean = false,
    val reactionNotes: String = "",
    val createdAt: Long = 0L
)

@Serializable
data class BackupPainEpisodeDto(
    val episodeDate: String,
    val timeOfDay: String = "",
    val intensity: Int = 0,
    val bodyZone: String = "",
    val durationLabel: String = "",
    val probableTrigger: String = "",
    val actionsAndRelief: String = "",
    val wentToEr: Boolean = false,
    val notes: String = "",
    val createdAt: Long = 0L
)

@Serializable
data class BackupReminderDto(
    val title: String,
    val category: String = "MEDICACION_DIARIA",
    val frequency: String = "DAILY",
    val hour: Int = 8,
    val minute: Int = 0,
    val targetDate: String = "",
    val note: String = "",
    val isEnabled: Boolean = true,
    val lastCompletedAt: String = "",
    val createdAt: Long = 0L
)

@Serializable
data class BackupVaccineDto(
    val vaccineName: String,
    val category: String = "VACUNA",
    val appliedDate: String = "",
    val nextDueDate: String = "",
    val isApplied: Boolean = true,
    val notes: String = "",
    val createdAt: Long = 0L
)

@Serializable
data class LocalBackupPayload(
    val schemaVersion: Int = 1,
    val appName: String = "Alerta y Cuidado Falciforme",
    val exportedAtIso: String = "",
    val profile: BackupProfileDto = BackupProfileDto(),
    val labs: List<BackupLabDto> = emptyList(),
    val transfusions: List<BackupTransfusionDto> = emptyList(),
    val painEpisodes: List<BackupPainEpisodeDto> = emptyList(),
    val reminders: List<BackupReminderDto> = emptyList(),
    val vaccines: List<BackupVaccineDto> = emptyList(),
    val checkedChecklistIds: List<String> = emptyList()
)

object LocalBackupManager {

    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeBackupJson(payload: LocalBackupPayload): String =
        backupJson.encodeToString(payload)

    fun decodeBackupJson(rawJson: String): Result<LocalBackupPayload> = runCatching {
        require(rawJson.isNotBlank()) { "El archivo de respaldo está vacío." }
        val payload = backupJson.decodeFromString<LocalBackupPayload>(rawJson)
        require(payload.appName.contains("Falciforme", ignoreCase = true) || payload.schemaVersion >= 1) {
            "El archivo no corresponde a un respaldo válido de Alerta y Cuidado Falciforme."
        }
        payload
    }

    fun writeTextToStream(outputStream: OutputStream, content: String) {
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }
    }

    fun readTextFromStream(inputStream: InputStream): String =
        inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            reader.readText()
        }

    fun writeBackupToExportCache(context: Context, fileName: String, jsonText: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(jsonText, Charsets.UTF_8)
        return file
    }

    fun PatientProfile.toDto(): BackupProfileDto = BackupProfileDto(
        hasAcceptedDisclaimer = hasAcceptedDisclaimer,
        countryCode = countryCode,
        sosMode = sosMode.storageKey,
        nameOrInitials = nameOrInitials,
        birthDateIso = birthDateIso,
        ageYears = ageYears,
        weightKg = weightKg,
        genotype = genotype,
        baselineHbGdl = baselineHbGdl,
        baselineHbDate = baselineHbDate,
        bloodTypeAndPhenotype = bloodTypeAndPhenotype,
        alloantibodies = alloantibodies,
        dailyMedications = dailyMedications,
        homePainPlan = homePainPlan,
        allergies = allergies,
        riskHistory = riskHistory,
        hematologistName = hematologistName,
        hematologistPhone = hematologistPhone,
        emergencyContactName = emergencyContactName,
        emergencyContactRelation = emergencyContactRelation,
        emergencyContactPhone = emergencyContactPhone
    )

    fun BackupProfileDto.toDomain(): PatientProfile = PatientProfile(
        hasAcceptedDisclaimer = hasAcceptedDisclaimer,
        countryCode = countryCode.ifBlank { "MX" },
        sosMode = SosTriggerMode.entries.firstOrNull { it.storageKey == sosMode } ?: SosTriggerMode.HOLD_2S,
        nameOrInitials = nameOrInitials,
        birthDateIso = birthDateIso,
        ageYears = ageYears,
        weightKg = weightKg,
        genotype = genotype.ifBlank { "HbSS" },
        baselineHbGdl = baselineHbGdl,
        baselineHbDate = baselineHbDate,
        bloodTypeAndPhenotype = bloodTypeAndPhenotype,
        alloantibodies = alloantibodies,
        dailyMedications = dailyMedications,
        homePainPlan = homePainPlan,
        allergies = allergies,
        riskHistory = riskHistory,
        hematologistName = hematologistName,
        hematologistPhone = hematologistPhone,
        emergencyContactName = emergencyContactName,
        emergencyContactRelation = emergencyContactRelation,
        emergencyContactPhone = emergencyContactPhone
    )

    fun LabResultRecord.toDto(): BackupLabDto = BackupLabDto(
        testDate = testDate,
        hbGdl = hbGdl,
        hematocritPct = hematocritPct,
        reticulocytesPct = reticulocytesPct,
        leukocytes = leukocytes,
        ancNeutrophils = ancNeutrophils,
        platelets = platelets,
        bilirubin = bilirubin,
        ferritinNgMl = ferritinNgMl,
        creatinineMgDl = creatinineMgDl,
        tcdStatus = tcdStatus,
        notes = notes,
        createdAt = createdAt
    )

    fun BackupLabDto.toDomain(): LabResultRecord = LabResultRecord(
        testDate = testDate,
        hbGdl = hbGdl,
        hematocritPct = hematocritPct,
        reticulocytesPct = reticulocytesPct,
        leukocytes = leukocytes,
        ancNeutrophils = ancNeutrophils,
        platelets = platelets,
        bilirubin = bilirubin,
        ferritinNgMl = ferritinNgMl,
        creatinineMgDl = creatinineMgDl,
        tcdStatus = tcdStatus,
        notes = notes,
        createdAt = if (createdAt > 0L) createdAt else System.currentTimeMillis()
    )

    fun TransfusionRecord.toDto(): BackupTransfusionDto = BackupTransfusionDto(
        transfusionDate = transfusionDate,
        transfusionType = transfusionType,
        unitsCount = unitsCount,
        preHbGdl = preHbGdl,
        postHbGdl = postHbGdl,
        hospital = hospital,
        hadReaction = hadReaction,
        reactionNotes = reactionNotes,
        createdAt = createdAt
    )

    fun BackupTransfusionDto.toDomain(): TransfusionRecord = TransfusionRecord(
        transfusionDate = transfusionDate,
        transfusionType = transfusionType,
        unitsCount = unitsCount.coerceAtLeast(1),
        preHbGdl = preHbGdl,
        postHbGdl = postHbGdl,
        hospital = hospital,
        hadReaction = hadReaction,
        reactionNotes = reactionNotes,
        createdAt = if (createdAt > 0L) createdAt else System.currentTimeMillis()
    )

    fun PainEpisodeRecord.toDto(): BackupPainEpisodeDto = BackupPainEpisodeDto(
        episodeDate = episodeDate,
        timeOfDay = timeOfDay,
        intensity = intensity,
        bodyZone = bodyZone,
        durationLabel = durationLabel,
        probableTrigger = probableTrigger,
        actionsAndRelief = actionsAndRelief,
        wentToEr = wentToEr,
        notes = notes,
        createdAt = createdAt
    )

    fun BackupPainEpisodeDto.toDomain(): PainEpisodeRecord = PainEpisodeRecord(
        episodeDate = episodeDate,
        timeOfDay = timeOfDay,
        intensity = intensity.coerceIn(0, 10),
        bodyZone = bodyZone,
        durationLabel = durationLabel,
        probableTrigger = probableTrigger,
        actionsAndRelief = actionsAndRelief,
        wentToEr = wentToEr,
        notes = notes,
        createdAt = if (createdAt > 0L) createdAt else System.currentTimeMillis()
    )

    fun CareReminderRecord.toDto(): BackupReminderDto = BackupReminderDto(
        title = title,
        category = category.storageKey,
        frequency = frequency.storageKey,
        hour = hour,
        minute = minute,
        targetDate = targetDate,
        note = note,
        isEnabled = isEnabled,
        lastCompletedAt = lastCompletedAt,
        createdAt = createdAt
    )

    fun BackupReminderDto.toDomain(): CareReminderRecord = CareReminderRecord(
        title = title,
        category = ReminderCategory.entries.firstOrNull { it.storageKey == category } ?: ReminderCategory.DAILY_MEDICATION,
        frequency = ReminderFrequency.entries.firstOrNull { it.storageKey == frequency } ?: ReminderFrequency.DAILY,
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59),
        targetDate = targetDate,
        note = note,
        isEnabled = isEnabled,
        lastCompletedAt = lastCompletedAt,
        createdAt = if (createdAt > 0L) createdAt else System.currentTimeMillis()
    )

    fun VaccineControlRecord.toDto(): BackupVaccineDto = BackupVaccineDto(
        vaccineName = vaccineName,
        category = category.storageKey,
        appliedDate = appliedDate,
        nextDueDate = nextDueDate,
        isApplied = isApplied,
        notes = notes,
        createdAt = createdAt
    )

    fun BackupVaccineDto.toDomain(): VaccineControlRecord = VaccineControlRecord(
        vaccineName = vaccineName,
        category = VaccineRecordCategory.entries.firstOrNull { it.storageKey == category } ?: VaccineRecordCategory.VACCINE,
        appliedDate = appliedDate,
        nextDueDate = nextDueDate,
        isApplied = isApplied,
        notes = notes,
        createdAt = if (createdAt > 0L) createdAt else System.currentTimeMillis()
    )
}

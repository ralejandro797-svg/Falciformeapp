package org.alertaycuidado.falciforme.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.alertaycuidado.falciforme.data.backup.LocalBackupManager.toDomain
import org.alertaycuidado.falciforme.data.backup.LocalBackupManager.toDto
import org.alertaycuidado.falciforme.data.backup.LocalBackupPayload
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.local.FalciformeDatabaseHelper
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.ReminderCategory
import org.alertaycuidado.falciforme.data.local.ReminderFrequency
import org.alertaycuidado.falciforme.data.local.SosTriggerMode
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.data.local.VaccineControlRecord
import org.alertaycuidado.falciforme.data.local.VaccineRecordCategory
import org.alertaycuidado.falciforme.domain.ClinicalCalculators

class PatientRecordsRepository(context: Context) {

    private val dbHelper = FalciformeDatabaseHelper.getInstance(context)

    fun getProfile(): PatientProfile {
        val db = dbHelper.readableDatabase
        db.rawQuery("SELECT * FROM patient_profile WHERE id = 1", null).use { c ->
            if (!c.moveToFirst()) return PatientProfile()
            val modeRaw = c.getString(c.getColumnIndexOrThrow("sos_mode"))
            val mode = SosTriggerMode.entries.firstOrNull { it.storageKey == modeRaw }
                ?: SosTriggerMode.HOLD_2S
            return PatientProfile(
                hasAcceptedDisclaimer = c.getInt(c.getColumnIndexOrThrow("has_accepted_disclaimer")) == 1,
                countryCode = c.getString(c.getColumnIndexOrThrow("country_code")),
                sosMode = mode,
                nameOrInitials = c.getString(c.getColumnIndexOrThrow("name_or_initials")),
                birthDateIso = c.getColumnIndex("birth_date").let { if (it >= 0) c.getString(it).orEmpty() else "" },
                ageYears = c.getString(c.getColumnIndexOrThrow("age_years")),
                weightKg = c.getString(c.getColumnIndexOrThrow("weight_kg")),
                genotype = c.getString(c.getColumnIndexOrThrow("genotype")),
                baselineHbGdl = c.getString(c.getColumnIndexOrThrow("baseline_hb_gdl")),
                baselineHbDate = c.getString(c.getColumnIndexOrThrow("baseline_hb_date")),
                bloodTypeAndPhenotype = c.getString(c.getColumnIndexOrThrow("blood_type_phenotype")),
                alloantibodies = c.getString(c.getColumnIndexOrThrow("alloantibodies")),
                dailyMedications = c.getString(c.getColumnIndexOrThrow("daily_medications")),
                homePainPlan = c.getString(c.getColumnIndexOrThrow("home_pain_plan")),
                allergies = c.getString(c.getColumnIndexOrThrow("allergies")),
                riskHistory = c.getString(c.getColumnIndexOrThrow("risk_history")),
                hematologistName = c.getString(c.getColumnIndexOrThrow("hematologist_name")),
                hematologistPhone = c.getString(c.getColumnIndexOrThrow("hematologist_phone")),
                emergencyContactName = c.getString(c.getColumnIndexOrThrow("emergency_contact_name")),
                emergencyContactRelation = c.getString(c.getColumnIndexOrThrow("emergency_contact_relation")),
                emergencyContactPhone = c.getString(c.getColumnIndexOrThrow("emergency_contact_phone"))
            )
        }
    }

    fun saveProfile(profile: PatientProfile) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("id", 1)
            put("has_accepted_disclaimer", if (profile.hasAcceptedDisclaimer) 1 else 0)
            put("country_code", profile.countryCode)
            put("sos_mode", profile.sosMode.storageKey)
            put("name_or_initials", profile.nameOrInitials)
            put("birth_date", profile.birthDateIso)
            put("age_years", profile.ageYears)
            put("weight_kg", profile.weightKg)
            put("genotype", profile.genotype)
            put("baseline_hb_gdl", profile.baselineHbGdl)
            put("baseline_hb_date", profile.baselineHbDate)
            put("blood_type_phenotype", profile.bloodTypeAndPhenotype)
            put("alloantibodies", profile.alloantibodies)
            put("daily_medications", profile.dailyMedications)
            put("home_pain_plan", profile.homePainPlan)
            put("allergies", profile.allergies)
            put("risk_history", profile.riskHistory)
            put("hematologist_name", profile.hematologistName)
            put("hematologist_phone", profile.hematologistPhone)
            put("emergency_contact_name", profile.emergencyContactName)
            put("emergency_contact_relation", profile.emergencyContactRelation)
            put("emergency_contact_phone", profile.emergencyContactPhone)
        }
        db.insertWithOnConflict(
            "patient_profile",
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllLabs(): List<LabResultRecord> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<LabResultRecord>()
        db.rawQuery(
            "SELECT * FROM lab_results ORDER BY test_date DESC, created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    LabResultRecord(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        testDate = c.getString(c.getColumnIndexOrThrow("test_date")),
                        hbGdl = c.getString(c.getColumnIndexOrThrow("hb_gdl")),
                        hematocritPct = c.getString(c.getColumnIndexOrThrow("hematocrit_pct")),
                        reticulocytesPct = c.getString(c.getColumnIndexOrThrow("reticulocytes_pct")),
                        leukocytes = c.getString(c.getColumnIndexOrThrow("leukocytes")),
                        ancNeutrophils = c.getString(c.getColumnIndexOrThrow("anc_neutrophils")),
                        platelets = c.getString(c.getColumnIndexOrThrow("platelets")),
                        bilirubin = c.getString(c.getColumnIndexOrThrow("bilirubin")),
                        ferritinNgMl = c.getString(c.getColumnIndexOrThrow("ferritin_ngml")),
                        creatinineMgDl = c.getString(c.getColumnIndexOrThrow("creatinine_mgdl")),
                        tcdStatus = c.getString(c.getColumnIndexOrThrow("tcd_status")),
                        notes = c.getString(c.getColumnIndexOrThrow("notes")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return list
    }

    fun insertLab(record: LabResultRecord): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("test_date", record.testDate)
            put("hb_gdl", record.hbGdl)
            put("hematocrit_pct", record.hematocritPct)
            put("reticulocytes_pct", record.reticulocytesPct)
            put("leukocytes", record.leukocytes)
            put("anc_neutrophils", record.ancNeutrophils)
            put("platelets", record.platelets)
            put("bilirubin", record.bilirubin)
            put("ferritin_ngml", record.ferritinNgMl)
            put("creatinine_mgdl", record.creatinineMgDl)
            put("tcd_status", record.tcdStatus)
            put("notes", record.notes)
            put("created_at", record.createdAt)
        }
        return db.insert("lab_results", null, values)
    }

    fun updateLab(record: LabResultRecord) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("test_date", record.testDate)
            put("hb_gdl", record.hbGdl)
            put("hematocrit_pct", record.hematocritPct)
            put("reticulocytes_pct", record.reticulocytesPct)
            put("leukocytes", record.leukocytes)
            put("anc_neutrophils", record.ancNeutrophils)
            put("platelets", record.platelets)
            put("bilirubin", record.bilirubin)
            put("ferritin_ngml", record.ferritinNgMl)
            put("creatinine_mgdl", record.creatinineMgDl)
            put("tcd_status", record.tcdStatus)
            put("notes", record.notes)
        }
        db.update("lab_results", values, "id = ?", arrayOf(record.id.toString()))
    }

    fun deleteLab(id: Long) {
        dbHelper.writableDatabase.delete("lab_results", "id = ?", arrayOf(id.toString()))
    }

    fun getAllTransfusions(): List<TransfusionRecord> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<TransfusionRecord>()
        db.rawQuery(
            "SELECT * FROM transfusions ORDER BY transfusion_date DESC, created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    TransfusionRecord(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        transfusionDate = c.getString(c.getColumnIndexOrThrow("transfusion_date")),
                        transfusionType = c.getString(c.getColumnIndexOrThrow("transfusion_type")),
                        unitsCount = c.getInt(c.getColumnIndexOrThrow("units_count")),
                        preHbGdl = c.getString(c.getColumnIndexOrThrow("pre_hb_gdl")),
                        postHbGdl = c.getString(c.getColumnIndexOrThrow("post_hb_gdl")),
                        hospital = c.getString(c.getColumnIndexOrThrow("hospital")),
                        hadReaction = c.getInt(c.getColumnIndexOrThrow("had_reaction")) == 1,
                        reactionNotes = c.getString(c.getColumnIndexOrThrow("reaction_notes")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return list
    }

    fun insertTransfusion(record: TransfusionRecord): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("transfusion_date", record.transfusionDate)
            put("transfusion_type", record.transfusionType)
            put("units_count", record.unitsCount)
            put("pre_hb_gdl", record.preHbGdl)
            put("post_hb_gdl", record.postHbGdl)
            put("hospital", record.hospital)
            put("had_reaction", if (record.hadReaction) 1 else 0)
            put("reaction_notes", record.reactionNotes)
            put("created_at", record.createdAt)
        }
        return db.insert("transfusions", null, values)
    }

    fun updateTransfusion(record: TransfusionRecord) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("transfusion_date", record.transfusionDate)
            put("transfusion_type", record.transfusionType)
            put("units_count", record.unitsCount)
            put("pre_hb_gdl", record.preHbGdl)
            put("post_hb_gdl", record.postHbGdl)
            put("hospital", record.hospital)
            put("had_reaction", if (record.hadReaction) 1 else 0)
            put("reaction_notes", record.reactionNotes)
        }
        db.update("transfusions", values, "id = ?", arrayOf(record.id.toString()))
    }

    fun deleteTransfusion(id: Long) {
        dbHelper.writableDatabase.delete("transfusions", "id = ?", arrayOf(id.toString()))
    }

    fun getCheckedChecklistIds(): Set<String> {
        val db = dbHelper.readableDatabase
        val result = mutableSetOf<String>()
        db.rawQuery("SELECT item_id FROM checklist_state WHERE is_checked = 1", null).use { c ->
            while (c.moveToNext()) {
                result.add(c.getString(0))
            }
        }
        return result
    }

    fun setChecklistItemChecked(itemId: String, checked: Boolean) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("item_id", itemId)
            put("is_checked", if (checked) 1 else 0)
        }
        db.insertWithOnConflict(
            "checklist_state",
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllPainEpisodes(): List<PainEpisodeRecord> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<PainEpisodeRecord>()
        db.rawQuery(
            "SELECT * FROM pain_episodes ORDER BY episode_date DESC, created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    PainEpisodeRecord(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        episodeDate = c.getString(c.getColumnIndexOrThrow("episode_date")),
                        timeOfDay = c.getString(c.getColumnIndexOrThrow("time_of_day")),
                        intensity = c.getInt(c.getColumnIndexOrThrow("intensity")),
                        bodyZone = c.getString(c.getColumnIndexOrThrow("body_zone")),
                        durationLabel = c.getString(c.getColumnIndexOrThrow("duration_label")),
                        probableTrigger = c.getString(c.getColumnIndexOrThrow("probable_trigger")),
                        actionsAndRelief = c.getString(c.getColumnIndexOrThrow("actions_and_relief")),
                        wentToEr = c.getInt(c.getColumnIndexOrThrow("went_to_er")) == 1,
                        notes = c.getString(c.getColumnIndexOrThrow("notes")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return list
    }

    fun insertPainEpisode(record: PainEpisodeRecord): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("episode_date", record.episodeDate)
            put("time_of_day", record.timeOfDay)
            put("intensity", record.intensity.coerceIn(0, 10))
            put("body_zone", record.bodyZone)
            put("duration_label", record.durationLabel)
            put("probable_trigger", record.probableTrigger)
            put("actions_and_relief", record.actionsAndRelief)
            put("went_to_er", if (record.wentToEr) 1 else 0)
            put("notes", record.notes)
            put("created_at", record.createdAt)
        }
        return db.insert("pain_episodes", null, values)
    }

    fun updatePainEpisode(record: PainEpisodeRecord) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("episode_date", record.episodeDate)
            put("time_of_day", record.timeOfDay)
            put("intensity", record.intensity.coerceIn(0, 10))
            put("body_zone", record.bodyZone)
            put("duration_label", record.durationLabel)
            put("probable_trigger", record.probableTrigger)
            put("actions_and_relief", record.actionsAndRelief)
            put("went_to_er", if (record.wentToEr) 1 else 0)
            put("notes", record.notes)
        }
        db.update("pain_episodes", values, "id = ?", arrayOf(record.id.toString()))
    }

    fun deletePainEpisode(id: Long) {
        dbHelper.writableDatabase.delete("pain_episodes", "id = ?", arrayOf(id.toString()))
    }

    fun getAllReminders(): List<CareReminderRecord> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<CareReminderRecord>()
        db.rawQuery(
            "SELECT * FROM care_reminders ORDER BY is_enabled DESC, hour ASC, minute ASC, created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(readReminderRow(c))
            }
        }
        return list
    }

    fun getReminderById(id: Long): CareReminderRecord? {
        val db = dbHelper.readableDatabase
        db.rawQuery("SELECT * FROM care_reminders WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (!c.moveToFirst()) return null
            return readReminderRow(c)
        }
    }

    fun insertReminder(record: CareReminderRecord): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("title", record.title)
            put("category", record.category.storageKey)
            put("frequency", record.frequency.storageKey)
            put("hour", record.hour.coerceIn(0, 23))
            put("minute", record.minute.coerceIn(0, 59))
            put("target_date", record.targetDate)
            put("note", record.note)
            put("is_enabled", if (record.isEnabled) 1 else 0)
            put("last_completed_at", record.lastCompletedAt)
            put("created_at", record.createdAt)
        }
        return db.insert("care_reminders", null, values)
    }

    fun updateReminder(record: CareReminderRecord) {
        val values = ContentValues().apply {
            put("title", record.title)
            put("category", record.category.storageKey)
            put("frequency", record.frequency.storageKey)
            put("hour", record.hour.coerceIn(0, 23))
            put("minute", record.minute.coerceIn(0, 59))
            put("target_date", record.targetDate)
            put("note", record.note)
            put("is_enabled", if (record.isEnabled) 1 else 0)
        }
        dbHelper.writableDatabase.update("care_reminders", values, "id = ?", arrayOf(record.id.toString()))
    }

    fun updateReminderEnabled(id: Long, enabled: Boolean) {
        val values = ContentValues().apply {
            put("is_enabled", if (enabled) 1 else 0)
        }
        dbHelper.writableDatabase.update("care_reminders", values, "id = ?", arrayOf(id.toString()))
    }

    fun markReminderCompletedNow(id: Long, timestampLabel: String) {
        val values = ContentValues().apply {
            put("last_completed_at", timestampLabel)
        }
        dbHelper.writableDatabase.update("care_reminders", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteReminder(id: Long) {
        dbHelper.writableDatabase.delete("care_reminders", "id = ?", arrayOf(id.toString()))
    }

    fun getAllVaccines(): List<VaccineControlRecord> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<VaccineControlRecord>()
        db.rawQuery(
            "SELECT * FROM vaccine_records ORDER BY is_applied ASC, applied_date DESC, created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val catRaw = c.getString(c.getColumnIndexOrThrow("category"))
                val cat = VaccineRecordCategory.entries.firstOrNull { it.storageKey == catRaw }
                    ?: VaccineRecordCategory.VACCINE
                list.add(
                    VaccineControlRecord(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        vaccineName = c.getString(c.getColumnIndexOrThrow("vaccine_name")),
                        category = cat,
                        appliedDate = c.getString(c.getColumnIndexOrThrow("applied_date")),
                        nextDueDate = c.getString(c.getColumnIndexOrThrow("next_due_date")),
                        isApplied = c.getInt(c.getColumnIndexOrThrow("is_applied")) == 1,
                        notes = c.getString(c.getColumnIndexOrThrow("notes")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return list
    }

    fun insertVaccine(record: VaccineControlRecord): Long {
        val values = ContentValues().apply {
            put("vaccine_name", record.vaccineName)
            put("category", record.category.storageKey)
            put("applied_date", record.appliedDate)
            put("next_due_date", record.nextDueDate)
            put("is_applied", if (record.isApplied) 1 else 0)
            put("notes", record.notes)
            put("created_at", record.createdAt)
        }
        return dbHelper.writableDatabase.insert("vaccine_records", null, values)
    }

    fun updateVaccine(record: VaccineControlRecord) {
        val values = ContentValues().apply {
            put("vaccine_name", record.vaccineName)
            put("category", record.category.storageKey)
            put("applied_date", record.appliedDate)
            put("next_due_date", record.nextDueDate)
            put("is_applied", if (record.isApplied) 1 else 0)
            put("notes", record.notes)
        }
        dbHelper.writableDatabase.update("vaccine_records", values, "id = ?", arrayOf(record.id.toString()))
    }

    fun deleteVaccine(id: Long) {
        dbHelper.writableDatabase.delete("vaccine_records", "id = ?", arrayOf(id.toString()))
    }

    fun exportBackupPayload(): LocalBackupPayload = LocalBackupPayload(
        schemaVersion = 1,
        appName = "Alerta y Cuidado Falciforme",
        exportedAtIso = ClinicalCalculators.todayIsoDate(),
        profile = getProfile().toDto(),
        labs = getAllLabs().map { it.toDto() },
        transfusions = getAllTransfusions().map { it.toDto() },
        painEpisodes = getAllPainEpisodes().map { it.toDto() },
        reminders = getAllReminders().map { it.toDto() },
        vaccines = getAllVaccines().map { it.toDto() },
        checkedChecklistIds = getCheckedChecklistIds().toList()
    )

    fun restoreBackupPayload(payload: LocalBackupPayload) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val profile = payload.profile.toDomain()
            val profileValues = ContentValues().apply {
                put("id", 1)
                put("has_accepted_disclaimer", if (profile.hasAcceptedDisclaimer) 1 else 0)
                put("country_code", profile.countryCode)
                put("sos_mode", profile.sosMode.storageKey)
                put("name_or_initials", profile.nameOrInitials)
                put("birth_date", profile.birthDateIso)
                put("age_years", profile.ageYears)
                put("weight_kg", profile.weightKg)
                put("genotype", profile.genotype)
                put("baseline_hb_gdl", profile.baselineHbGdl)
                put("baseline_hb_date", profile.baselineHbDate)
                put("blood_type_phenotype", profile.bloodTypeAndPhenotype)
                put("alloantibodies", profile.alloantibodies)
                put("daily_medications", profile.dailyMedications)
                put("home_pain_plan", profile.homePainPlan)
                put("allergies", profile.allergies)
                put("risk_history", profile.riskHistory)
                put("hematologist_name", profile.hematologistName)
                put("hematologist_phone", profile.hematologistPhone)
                put("emergency_contact_name", profile.emergencyContactName)
                put("emergency_contact_relation", profile.emergencyContactRelation)
                put("emergency_contact_phone", profile.emergencyContactPhone)
            }
            db.insertWithOnConflict("patient_profile", null, profileValues, SQLiteDatabase.CONFLICT_REPLACE)

            db.delete("lab_results", null, null)
            payload.labs.forEach { dto ->
                val r = dto.toDomain()
                db.insert("lab_results", null, ContentValues().apply {
                    put("test_date", r.testDate)
                    put("hb_gdl", r.hbGdl)
                    put("hematocrit_pct", r.hematocritPct)
                    put("reticulocytes_pct", r.reticulocytesPct)
                    put("leukocytes", r.leukocytes)
                    put("anc_neutrophils", r.ancNeutrophils)
                    put("platelets", r.platelets)
                    put("bilirubin", r.bilirubin)
                    put("ferritin_ngml", r.ferritinNgMl)
                    put("creatinine_mgdl", r.creatinineMgDl)
                    put("tcd_status", r.tcdStatus)
                    put("notes", r.notes)
                    put("created_at", r.createdAt)
                })
            }

            db.delete("transfusions", null, null)
            payload.transfusions.forEach { dto ->
                val r = dto.toDomain()
                db.insert("transfusions", null, ContentValues().apply {
                    put("transfusion_date", r.transfusionDate)
                    put("transfusion_type", r.transfusionType)
                    put("units_count", r.unitsCount)
                    put("pre_hb_gdl", r.preHbGdl)
                    put("post_hb_gdl", r.postHbGdl)
                    put("hospital", r.hospital)
                    put("had_reaction", if (r.hadReaction) 1 else 0)
                    put("reaction_notes", r.reactionNotes)
                    put("created_at", r.createdAt)
                })
            }

            db.delete("pain_episodes", null, null)
            payload.painEpisodes.forEach { dto ->
                val r = dto.toDomain()
                db.insert("pain_episodes", null, ContentValues().apply {
                    put("episode_date", r.episodeDate)
                    put("time_of_day", r.timeOfDay)
                    put("intensity", r.intensity)
                    put("body_zone", r.bodyZone)
                    put("duration_label", r.durationLabel)
                    put("probable_trigger", r.probableTrigger)
                    put("actions_and_relief", r.actionsAndRelief)
                    put("went_to_er", if (r.wentToEr) 1 else 0)
                    put("notes", r.notes)
                    put("created_at", r.createdAt)
                })
            }

            db.delete("care_reminders", null, null)
            payload.reminders.forEach { dto ->
                val r = dto.toDomain()
                db.insert("care_reminders", null, ContentValues().apply {
                    put("title", r.title)
                    put("category", r.category.storageKey)
                    put("frequency", r.frequency.storageKey)
                    put("hour", r.hour)
                    put("minute", r.minute)
                    put("target_date", r.targetDate)
                    put("note", r.note)
                    put("is_enabled", if (r.isEnabled) 1 else 0)
                    put("last_completed_at", r.lastCompletedAt)
                    put("created_at", r.createdAt)
                })
            }

            db.delete("vaccine_records", null, null)
            payload.vaccines.forEach { dto ->
                val r = dto.toDomain()
                db.insert("vaccine_records", null, ContentValues().apply {
                    put("vaccine_name", r.vaccineName)
                    put("category", r.category.storageKey)
                    put("applied_date", r.appliedDate)
                    put("next_due_date", r.nextDueDate)
                    put("is_applied", if (r.isApplied) 1 else 0)
                    put("notes", r.notes)
                    put("created_at", r.createdAt)
                })
            }

            db.delete("checklist_state", null, null)
            payload.checkedChecklistIds.forEach { itemId ->
                db.insertWithOnConflict("checklist_state", null, ContentValues().apply {
                    put("item_id", itemId)
                    put("is_checked", 1)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun readReminderRow(c: android.database.Cursor): CareReminderRecord {
        val catRaw = c.getString(c.getColumnIndexOrThrow("category"))
        val freqRaw = c.getString(c.getColumnIndexOrThrow("frequency"))
        val category = ReminderCategory.entries.firstOrNull { it.storageKey == catRaw }
            ?: ReminderCategory.DAILY_MEDICATION
        val frequency = ReminderFrequency.entries.firstOrNull { it.storageKey == freqRaw }
            ?: ReminderFrequency.DAILY
        return CareReminderRecord(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            title = c.getString(c.getColumnIndexOrThrow("title")),
            category = category,
            frequency = frequency,
            hour = c.getInt(c.getColumnIndexOrThrow("hour")),
            minute = c.getInt(c.getColumnIndexOrThrow("minute")),
            targetDate = c.getString(c.getColumnIndexOrThrow("target_date")),
            note = c.getString(c.getColumnIndexOrThrow("note")),
            isEnabled = c.getInt(c.getColumnIndexOrThrow("is_enabled")) == 1,
            lastCompletedAt = c.getColumnIndex("last_completed_at").let { if (it >= 0) c.getString(it).orEmpty() else "" },
            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
        )
    }

    fun getSetting(key: String): String? {
        val db = dbHelper.readableDatabase
        db.rawQuery("SELECT setting_value FROM app_settings WHERE setting_key = ?", arrayOf(key)).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun setSetting(key: String, value: String) {
        val values = ContentValues().apply {
            put("setting_key", key)
            put("setting_value", value)
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            "app_settings",
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }
}

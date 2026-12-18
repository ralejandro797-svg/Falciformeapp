package org.alertaycuidado.falciforme.data.repository

import android.content.ContentValues
import android.content.Context
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.local.FalciformeDatabaseHelper
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.ReminderCategory
import org.alertaycuidado.falciforme.data.local.ReminderFrequency
import org.alertaycuidado.falciforme.data.local.SosTriggerMode
import org.alertaycuidado.falciforme.data.local.TransfusionRecord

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
            put("created_at", record.createdAt)
        }
        return db.insert("care_reminders", null, values)
    }

    fun updateReminderEnabled(id: Long, enabled: Boolean) {
        val values = ContentValues().apply {
            put("is_enabled", if (enabled) 1 else 0)
        }
        dbHelper.writableDatabase.update("care_reminders", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteReminder(id: Long) {
        dbHelper.writableDatabase.delete("care_reminders", "id = ?", arrayOf(id.toString()))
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

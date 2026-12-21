package org.alertaycuidado.falciforme.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

enum class SosTriggerMode(val storageKey: String, val label: String) {
    HOLD_2S("HOLD_2S", "Mantener presionado 2 segundos"),
    SLIDE("SLIDE", "Deslizar para activar (accesibilidad)")
}

data class PatientProfile(
    val hasAcceptedDisclaimer: Boolean = false,
    val countryCode: String = "MX",
    val sosMode: SosTriggerMode = SosTriggerMode.HOLD_2S,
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

data class LabResultRecord(
    val id: Long = 0L,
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
    val createdAt: Long = System.currentTimeMillis()
)

data class TransfusionRecord(
    val id: Long = 0L,
    val transfusionDate: String,
    val transfusionType: String,
    val unitsCount: Int = 1,
    val preHbGdl: String = "",
    val postHbGdl: String = "",
    val hospital: String = "",
    val hadReaction: Boolean = false,
    val reactionNotes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class PainEpisodeRecord(
    val id: Long = 0L,
    val episodeDate: String,
    val timeOfDay: String = "",
    val intensity: Int,
    val bodyZone: String,
    val durationLabel: String = "",
    val probableTrigger: String = "",
    val actionsAndRelief: String = "",
    val wentToEr: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class ReminderCategory(val storageKey: String, val label: String) {
    DAILY_MEDICATION("MEDICACION_DIARIA", "Medicación diaria"),
    ANNUAL_OR_APPOINTMENT("CITA_ESTUDIO", "Cita o estudio de control")
}

enum class ReminderFrequency(val storageKey: String, val label: String) {
    DAILY("DAILY", "Todos los días"),
    ANNUAL_DATE("ANNUAL_DATE", "Cada año en esta fecha"),
    SPECIFIC_DATE("SPECIFIC_DATE", "Una sola fecha")
}

data class CareReminderRecord(
    val id: Long = 0L,
    val title: String,
    val category: ReminderCategory,
    val frequency: ReminderFrequency,
    val hour: Int,
    val minute: Int,
    val targetDate: String = "",
    val note: String = "",
    val isEnabled: Boolean = true,
    val lastCompletedAt: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class VaccineRecordCategory(val storageKey: String, val label: String) {
    VACCINE("VACUNA", "Vacuna / Inmunización"),
    SCREENING("ESTUDIO", "Estudio / Control")
}

data class VaccineControlRecord(
    val id: Long = 0L,
    val vaccineName: String,
    val category: VaccineRecordCategory = VaccineRecordCategory.VACCINE,
    val appliedDate: String = "",
    val nextDueDate: String = "",
    val isApplied: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

class FalciformeDatabaseHelper private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    init {
        // Permite lecturas concurrentes sin bloqueos entre UI y BroadcastReceivers.
        setWriteAheadLoggingEnabled(true)
    }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS patient_profile (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                has_accepted_disclaimer INTEGER NOT NULL DEFAULT 0,
                country_code TEXT NOT NULL DEFAULT 'MX',
                sos_mode TEXT NOT NULL DEFAULT 'HOLD_2S',
                name_or_initials TEXT NOT NULL DEFAULT '',
                birth_date TEXT NOT NULL DEFAULT '',
                age_years TEXT NOT NULL DEFAULT '',
                weight_kg TEXT NOT NULL DEFAULT '',
                genotype TEXT NOT NULL DEFAULT 'HbSS',
                baseline_hb_gdl TEXT NOT NULL DEFAULT '',
                baseline_hb_date TEXT NOT NULL DEFAULT '',
                blood_type_phenotype TEXT NOT NULL DEFAULT '',
                alloantibodies TEXT NOT NULL DEFAULT '',
                daily_medications TEXT NOT NULL DEFAULT '',
                home_pain_plan TEXT NOT NULL DEFAULT '',
                allergies TEXT NOT NULL DEFAULT '',
                risk_history TEXT NOT NULL DEFAULT '',
                hematologist_name TEXT NOT NULL DEFAULT '',
                hematologist_phone TEXT NOT NULL DEFAULT '',
                emergency_contact_name TEXT NOT NULL DEFAULT '',
                emergency_contact_relation TEXT NOT NULL DEFAULT '',
                emergency_contact_phone TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT OR IGNORE INTO patient_profile (id) VALUES (1)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS lab_results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                test_date TEXT NOT NULL,
                hb_gdl TEXT NOT NULL DEFAULT '',
                hematocrit_pct TEXT NOT NULL DEFAULT '',
                reticulocytes_pct TEXT NOT NULL DEFAULT '',
                leukocytes TEXT NOT NULL DEFAULT '',
                anc_neutrophils TEXT NOT NULL DEFAULT '',
                platelets TEXT NOT NULL DEFAULT '',
                bilirubin TEXT NOT NULL DEFAULT '',
                ferritin_ngml TEXT NOT NULL DEFAULT '',
                creatinine_mgdl TEXT NOT NULL DEFAULT '',
                tcd_status TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS transfusions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                transfusion_date TEXT NOT NULL,
                transfusion_type TEXT NOT NULL,
                units_count INTEGER NOT NULL DEFAULT 1,
                pre_hb_gdl TEXT NOT NULL DEFAULT '',
                post_hb_gdl TEXT NOT NULL DEFAULT '',
                hospital TEXT NOT NULL DEFAULT '',
                had_reaction INTEGER NOT NULL DEFAULT 0,
                reaction_notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS checklist_state (
                item_id TEXT PRIMARY KEY,
                is_checked INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS pain_episodes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                episode_date TEXT NOT NULL,
                time_of_day TEXT NOT NULL DEFAULT '',
                intensity INTEGER NOT NULL DEFAULT 0,
                body_zone TEXT NOT NULL,
                duration_label TEXT NOT NULL DEFAULT '',
                probable_trigger TEXT NOT NULL DEFAULT '',
                actions_and_relief TEXT NOT NULL DEFAULT '',
                went_to_er INTEGER NOT NULL DEFAULT 0,
                notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS care_reminders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                frequency TEXT NOT NULL,
                hour INTEGER NOT NULL DEFAULT 8,
                minute INTEGER NOT NULL DEFAULT 0,
                target_date TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL DEFAULT '',
                is_enabled INTEGER NOT NULL DEFAULT 1,
                last_completed_at TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS vaccine_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                vaccine_name TEXT NOT NULL,
                category TEXT NOT NULL DEFAULT 'VACUNA',
                applied_date TEXT NOT NULL DEFAULT '',
                next_due_date TEXT NOT NULL DEFAULT '',
                is_applied INTEGER NOT NULL DEFAULT 1,
                notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS app_settings (
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
        addColumnIfMissing(db, "patient_profile", "birth_date", "TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "care_reminders", "last_completed_at", "TEXT NOT NULL DEFAULT ''")
    }

    private fun addColumnIfMissing(
        db: SQLiteDatabase,
        table: String,
        column: String,
        definition: String
    ) {
        val existingColumns = mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0) existingColumns.add(c.getString(nameIdx))
            }
        }
        if (column !in existingColumns) {
            db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
        }
    }

    companion object {
        private const val DATABASE_NAME = "alerta_cuidado_falciforme.db"
        private const val DATABASE_VERSION = 4

        @Volatile
        private var instance: FalciformeDatabaseHelper? = null

        fun getInstance(context: Context): FalciformeDatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: FalciformeDatabaseHelper(context.applicationContext).also { instance = it }
            }
    }
}

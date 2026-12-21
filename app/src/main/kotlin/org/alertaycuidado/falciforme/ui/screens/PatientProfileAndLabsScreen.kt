package org.alertaycuidado.falciforme.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.SosTriggerMode
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.domain.Phase4LabGuidanceEngine
import org.alertaycuidado.falciforme.domain.TransfusionRiskWindow
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.components.SectionMenuCard
import org.alertaycuidado.falciforme.ui.components.SubScreenBackBar
import org.alertaycuidado.falciforme.ui.theme.AppColors
import org.alertaycuidado.falciforme.ui.theme.AppThemeMode
import java.util.Locale

private enum class ProfileSubTab(
    val icon: String,
    val label: String,
    val description: String
) {
    BASAL(
        icon = "🪪",
        label = "Ficha Basal",
        description = "Datos sanos, genotipo, Hb basal, fenotipo, medicamentos y contactos SOS."
    ),
    PAIN_DIARY(
        icon = "😣",
        label = "Bitácora de Dolor",
        description = "Registra intensidad (0–10), zona corporal, desencadenantes y alertas de riesgo."
    ),
    REMINDERS(
        icon = "⏰",
        label = "Recordatorios Locales",
        description = "Alertas en tu teléfono para medicación diaria, vacunas y citas anuales."
    ),
    PDF_EXPORT(
        icon = "📄",
        label = "Exportar PDFs",
        description = "Resumen clínico, carta médica de viaje/avión y guía para escuela o guardería."
    ),
    LABS(
        icon = "🧪",
        label = "Análisis y Gráficas",
        description = "Historial de laboratorio, tendencias y orientación educativa para consulta."
    ),
    TRANSFUSIONS(
        icon = "🩸",
        label = "Transfusiones",
        description = "Registro de unidades recibidas, reacciones y vigilancia de 21 días."
    )
}

private val genotypeOptions = listOf("HbSS", "HbSβ⁰", "HbSC", "HbSβ⁺", "Otro")
private val tcdOptions = listOf("No aplica / Pendiente", "Normal", "Condicional", "Elevado / Anormal")
private val transfusionTypes = listOf("Simple", "Intercambio / Eritrocitaféresis")

@Composable
fun PatientProfileAndLabsScreen(
    profile: PatientProfile,
    labs: List<LabResultRecord>,
    transfusions: List<TransfusionRecord>,
    painEpisodes: List<PainEpisodeRecord> = emptyList(),
    reminders: List<CareReminderRecord> = emptyList(),
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onSetThemeMode: (AppThemeMode) -> Unit = {},
    totalUnits: Int,
    riskWindow: TransfusionRiskWindow?,
    onSaveProfile: (PatientProfile) -> Unit,
    onAddLab: (LabResultRecord) -> Unit,
    onDeleteLab: (Long) -> Unit,
    onAddTransfusion: (TransfusionRecord) -> Unit,
    onDeleteTransfusion: (Long) -> Unit,
    onAddPainEpisode: (PainEpisodeRecord) -> Unit = {},
    onDeletePainEpisode: (Long) -> Unit = {},
    onAddReminder: (CareReminderRecord) -> Unit = {},
    onToggleReminder: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteReminder: (Long) -> Unit = {},
    onOpenDoctorScreen: () -> Unit,
    menuResetNonce: Int = 0
) {
    var selectedTab by rememberSaveable { mutableStateOf<ProfileSubTab?>(null) }

    LaunchedEffect(menuResetNonce) {
        if (menuResetNonce > 0) selectedTab = null
    }

    val activeTab = selectedTab
    if (activeTab == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    color = AppColors.SafeGreenContainer,
                    contentColor = AppColors.OnSafeGreenContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AppColors.SafeGreen.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔒 Privacidad 100% Local: Tu ficha clínica, análisis, transfusiones y bitácora se guardan únicamente en este teléfono y jamás salen a internet. Las consultas opcionales de Noticias oficiales o Clima/Altitud nunca envían datos médicos ni personales.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.OnSafeGreenContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text(
                            text = "Tema:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    items(AppThemeMode.entries) { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = {
                                Text(
                                    text = mode.label,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }

            if (riskWindow?.isWithin21Days == true) {
                item {
                    Surface(
                        color = AppColors.SosRedContainer,
                        contentColor = AppColors.OnSosRedContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, AppColors.SosRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⚠️ Ventana post-transfusión activa (${riskWindow.daysSinceTransfusion} días desde ${riskWindow.lastDateFormatted}).",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.OnSosRedContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                SectionHeader(
                    title = "Mi Ficha Clínica",
                    subtitle = "Elige el apartado que deseas consultar o llenar:"
                )
            }

            items(ProfileSubTab.entries) { tab ->
                val accent = when (tab) {
                    ProfileSubTab.BASAL -> AppColors.ClinicalBlue
                    ProfileSubTab.PAIN_DIARY -> AppColors.AmberAlert
                    ProfileSubTab.REMINDERS -> AppColors.TealSupport
                    ProfileSubTab.PDF_EXPORT -> AppColors.SafeGreen
                    ProfileSubTab.LABS -> AppColors.ClinicalBlue
                    ProfileSubTab.TRANSFUSIONS -> AppColors.SosRed
                }
                val badge = when (tab) {
                    ProfileSubTab.PAIN_DIARY -> painEpisodes.size.takeIf { it > 0 }?.toString()
                    ProfileSubTab.REMINDERS -> reminders.count { it.isEnabled }.takeIf { it > 0 }?.let { "$it activo(s)" }
                    ProfileSubTab.LABS -> labs.size.takeIf { it > 0 }?.toString()
                    ProfileSubTab.TRANSFUSIONS -> transfusions.size.takeIf { it > 0 }?.toString()
                    else -> null
                }
                SectionMenuCard(
                    icon = tab.icon,
                    title = tab.label,
                    description = tab.description,
                    accentColor = accent,
                    badgeText = badge,
                    onClick = { selectedTab = tab }
                )
            }
        }
        return
    }

    BackHandler { selectedTab = null }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SubScreenBackBar(
                menuTitle = "Mi Ficha",
                currentScreenTitle = "${activeTab.icon} ${activeTab.label}",
                accentColor = if (activeTab == ProfileSubTab.TRANSFUSIONS) AppColors.SosRed else AppColors.ClinicalBlue,
                onBackToMenu = { selectedTab = null }
            )
        }

        when (activeTab) {
            ProfileSubTab.BASAL -> {
                item {
                    BasalProfileEditor(
                        profile = profile,
                        onSaveProfile = onSaveProfile,
                        onOpenDoctorScreen = onOpenDoctorScreen
                    )
                }
            }

            ProfileSubTab.PAIN_DIARY -> {
                painDiarySectionItems(
                    painEpisodes = painEpisodes,
                    onAddPainEpisode = onAddPainEpisode,
                    onDeletePainEpisode = onDeletePainEpisode
                )
            }

            ProfileSubTab.REMINDERS -> {
                careRemindersSectionItems(
                    reminders = reminders,
                    onAddReminder = onAddReminder,
                    onToggleReminder = onToggleReminder,
                    onDeleteReminder = onDeleteReminder
                )
            }

            ProfileSubTab.PDF_EXPORT -> {
                pdfExportSectionItems(
                    profile = profile,
                    labs = labs,
                    transfusions = transfusions,
                    painEpisodes = painEpisodes,
                    riskWindow = riskWindow
                )
            }

            ProfileSubTab.LABS -> {
                item {
                    LabEntryForm(onAddLab = onAddLab)
                }
                item {
                    LabTrendsAndGuidancePanel(
                        profile = profile,
                        labs = labs,
                        totalTransfusedUnits = totalUnits,
                        riskWindow = riskWindow
                    )
                }
                item {
                    SectionHeader(
                        title = "Historial de Análisis (${labs.size})",
                        subtitle = "Comparación informativa frente a tu Hemoglobina Basal Sana. Siempre confirma interpretación con tu hematólogo."
                    )
                }
                if (labs.isEmpty()) {
                    item {
                        EmptyRecordCard("Aún no hay análisis registrados. Agrega aquí tu biometría hemática, reticulocitos, ferritina o Doppler Transcraneal.")
                    }
                } else {
                    items(labs, key = { it.id }) { lab ->
                        LabHistoryCard(
                            lab = lab,
                            baselineHb = profile.baselineHbGdl,
                            onDelete = { onDeleteLab(lab.id) }
                        )
                    }
                }
            }

            ProfileSubTab.TRANSFUSIONS -> {
                if (riskWindow?.isWithin21Days == true) {
                    item {
                        Surface(
                            color = AppColors.SosRedContainer,
                            contentColor = AppColors.OnSosRedContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, AppColors.SosRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠️ Ventana de vigilancia post-transfusión (${riskWindow.daysSinceTransfusion} días desde ${riskWindow.lastDateFormatted}): si aparece fiebre, dolor agudo, palidez o orina oscura en los primeros 21 días, acudir a Urgencias e informar la fecha de transfusión.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.OnSosRedContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                item {
                    Surface(
                        color = AppColors.ClinicalBlueContainer,
                        contentColor = AppColors.OnClinicalBlueContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Resumen acumulado: ${transfusions.size} transfusiones · $totalUnits unidades registradas (útil para vigilar ferritina y quelación de hierro).",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.OnClinicalBlueContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                item {
                    TransfusionEntryForm(onAddTransfusion = onAddTransfusion)
                }
                item {
                    SectionHeader(
                        title = "Historial de Transfusiones (${transfusions.size})",
                        subtitle = "Dato clave para prevenir aloinmunización, sobrecarga férrica y DHTR."
                    )
                }
                if (transfusions.isEmpty()) {
                    item {
                        EmptyRecordCard("Sin transfusiones registradas.")
                    }
                } else {
                    items(transfusions, key = { it.id }) { tr ->
                        TransfusionHistoryCard(
                            record = tr,
                            onDelete = { onDeleteTransfusion(tr.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BasalProfileEditor(
    profile: PatientProfile,
    onSaveProfile: (PatientProfile) -> Unit,
    onOpenDoctorScreen: () -> Unit
) {
    var name by rememberSaveable(profile.nameOrInitials) { mutableStateOf(profile.nameOrInitials) }
    var age by rememberSaveable(profile.ageYears) { mutableStateOf(profile.ageYears) }
    var weight by rememberSaveable(profile.weightKg) { mutableStateOf(profile.weightKg) }
    var genotype by rememberSaveable(profile.genotype) { mutableStateOf(profile.genotype) }
    var baseHb by rememberSaveable(profile.baselineHbGdl) { mutableStateOf(profile.baselineHbGdl) }
    var baseHbDate by rememberSaveable(profile.baselineHbDate) { mutableStateOf(profile.baselineHbDate) }
    var phenotype by rememberSaveable(profile.bloodTypeAndPhenotype) { mutableStateOf(profile.bloodTypeAndPhenotype) }
    var alloantibodies by rememberSaveable(profile.alloantibodies) { mutableStateOf(profile.alloantibodies) }
    var meds by rememberSaveable(profile.dailyMedications) { mutableStateOf(profile.dailyMedications) }
    var painPlan by rememberSaveable(profile.homePainPlan) { mutableStateOf(profile.homePainPlan) }
    var allergies by rememberSaveable(profile.allergies) { mutableStateOf(profile.allergies) }
    var riskHistory by rememberSaveable(profile.riskHistory) { mutableStateOf(profile.riskHistory) }
    var hematologistName by rememberSaveable(profile.hematologistName) { mutableStateOf(profile.hematologistName) }
    var hematologistPhone by rememberSaveable(profile.hematologistPhone) { mutableStateOf(profile.hematologistPhone) }
    var contactName by rememberSaveable(profile.emergencyContactName) { mutableStateOf(profile.emergencyContactName) }
    var contactRelation by rememberSaveable(profile.emergencyContactRelation) { mutableStateOf(profile.emergencyContactRelation) }
    var contactPhone by rememberSaveable(profile.emergencyContactPhone) { mutableStateOf(profile.emergencyContactPhone) }
    var sosMode by rememberSaveable(profile.sosMode) { mutableStateOf(profile.sosMode) }
    var savedToast by rememberSaveable { mutableStateOf(false) }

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
                text = "Datos Basales en Estado Sano",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = AppColors.ClinicalBlue
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; savedToast = false },
                label = { Text("Nombre o iniciales") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it; savedToast = false },
                    label = { Text("Edad (años)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it; savedToast = false },
                    label = { Text("Peso (kg)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }

            Text(
                text = "Genotipo conocido:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(genotypeOptions) { g ->
                    FilterChip(
                        selected = genotype == g,
                        onClick = { genotype = g; savedToast = false },
                        label = { Text(g) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = baseHb,
                    onValueChange = { baseHb = it; savedToast = false },
                    label = { Text("Hb Basal (g/dL)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = baseHbDate,
                    onValueChange = { baseHbDate = it; savedToast = false },
                    label = { Text("Fecha (MM/AAAA)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = phenotype,
                onValueChange = { phenotype = it; savedToast = false },
                label = { Text("Grupo Rh y fenotipo extendido") },
                placeholder = { Text("Ej. O+, fenotipo C/c, E/e, K") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = alloantibodies,
                onValueChange = { alloantibodies = it; savedToast = false },
                label = { Text("Aloanticuerpos conocidos (si hay)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = meds,
                onValueChange = { meds = it; savedToast = false },
                label = { Text("Medicamentos diarios") },
                placeholder = { Text("Ej. Hidroxiurea, Penicilina V, Ácido fólico") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = painPlan,
                onValueChange = { painPlan = it; savedToast = false },
                label = { Text("Plan analgésico basal médico") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = allergies,
                onValueChange = { allergies = it; savedToast = false },
                label = { Text("Alergias a medicamentos") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = riskHistory,
                onValueChange = { riskHistory = it; savedToast = false },
                label = { Text("Antecedentes clínicos clave") },
                placeholder = { Text("Ej. STA previo, secuestro esplénico, DTC elevado") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = hematologistName,
                onValueChange = { hematologistName = it; savedToast = false },
                label = { Text("Nombre del Hematólogo / Hospital") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = hematologistPhone,
                onValueChange = { hematologistPhone = it; savedToast = false },
                label = { Text("Teléfono Hematólogo / Clínica") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            OutlinedTextField(
                value = contactName,
                onValueChange = { contactName = it; savedToast = false },
                label = { Text("Contacto de emergencia SOS (Nombre)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = contactRelation,
                    onValueChange = { contactRelation = it; savedToast = false },
                    label = { Text("Parentesco") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it; savedToast = false },
                    label = { Text("Teléfono SOS") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
            }

            Text(
                text = "Modo de activación del Botón SOS:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            SosTriggerMode.entries.forEach { m ->
                FilterChip(
                    selected = sosMode == m,
                    onClick = { sosMode = m; savedToast = false },
                    label = { Text(m.label) }
                )
            }

            Button(
                onClick = {
                    onSaveProfile(
                        profile.copy(
                            sosMode = sosMode,
                            nameOrInitials = name.trim(),
                            ageYears = age.trim(),
                            weightKg = weight.trim(),
                            genotype = genotype,
                            baselineHbGdl = baseHb.trim(),
                            baselineHbDate = baseHbDate.trim(),
                            bloodTypeAndPhenotype = phenotype.trim(),
                            alloantibodies = alloantibodies.trim(),
                            dailyMedications = meds.trim(),
                            homePainPlan = painPlan.trim(),
                            allergies = allergies.trim(),
                            riskHistory = riskHistory.trim(),
                            hematologistName = hematologistName.trim(),
                            hematologistPhone = hematologistPhone.trim(),
                            emergencyContactName = contactName.trim(),
                            emergencyContactRelation = contactRelation.trim(),
                            emergencyContactPhone = contactPhone.trim()
                        )
                    )
                    savedToast = true
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidGreenButton)
            ) {
                Text(
                    text = "💾 Guardar Ficha en el Teléfono",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            if (savedToast) {
                Text(
                    text = "✓ Ficha guardada localmente.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SafeGreen
                )
            }

            OutlinedButton(
                onClick = onOpenDoctorScreen,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🩺 Vista previa: Pantalla para el Médico",
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LabEntryForm(onAddLab: (LabResultRecord) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var testDate by rememberSaveable { mutableStateOf(ClinicalCalculators.todayIsoDate()) }
    var dateError by rememberSaveable { mutableStateOf<String?>(null) }
    var hb by rememberSaveable { mutableStateOf("") }
    var hct by rememberSaveable { mutableStateOf("") }
    var retic by rememberSaveable { mutableStateOf("") }
    var wbc by rememberSaveable { mutableStateOf("") }
    var anc by rememberSaveable { mutableStateOf("") }
    var plt by rememberSaveable { mutableStateOf("") }
    var bili by rememberSaveable { mutableStateOf("") }
    var ferritin by rememberSaveable { mutableStateOf("") }
    var creat by rememberSaveable { mutableStateOf("") }
    var tcd by rememberSaveable { mutableStateOf(tcdOptions.first()) }
    var notes by rememberSaveable { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "➕ Registrar Análisis de Laboratorio",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (expanded) "Cerrar ▲" else "Abrir ▼",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue,
                    maxLines = 1,
                    softWrap = false
                )
            }

            if (expanded) {
                OutlinedTextField(
                    value = testDate,
                    onValueChange = { testDate = it; dateError = null },
                    label = { Text("Fecha (AAAA-MM-DD)") },
                    isError = dateError != null,
                    supportingText = dateError?.let { err -> { Text(err) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hb,
                        onValueChange = { hb = it },
                        label = { Text("Hb (g/dL)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = hct,
                        onValueChange = { hct = it },
                        label = { Text("Hematocrito (%)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = retic,
                        onValueChange = { retic = it },
                        label = { Text("Reticulocitos (%)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = ferritin,
                        onValueChange = { ferritin = it },
                        label = { Text("Ferritina (ng/mL)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wbc,
                        onValueChange = { wbc = it },
                        label = { Text("Leucocitos") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = anc,
                        onValueChange = { anc = it },
                        label = { Text("Neutrófilos (ANC)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plt,
                        onValueChange = { plt = it },
                        label = { Text("Plaquetas") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bili,
                        onValueChange = { bili = it },
                        label = { Text("Bilirrubina") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = creat,
                    onValueChange = { creat = it },
                    label = { Text("Creatinina / Albuminuria") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text("Doppler Transcraneal (DTC):", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tcdOptions) { opt ->
                        FilterChip(
                            selected = tcd == opt,
                            onClick = { tcd = opt },
                            label = { Text(opt) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (ej. en consulta sano vs crisis)") },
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
                Button(
                    onClick = {
                        val raw = testDate.ifBlank { ClinicalCalculators.todayIsoDate() }
                        val validDate = ClinicalCalculators.normalizeValidClinicalDate(raw, allowFuture = false)
                        if (validDate == null) {
                            dateError = "Usa una fecha válida (AAAA-MM-DD o DD/MM/AAAA, no futura)."
                            return@Button
                        }
                        dateError = null
                        testDate = validDate
                        onAddLab(
                            LabResultRecord(
                                testDate = validDate,
                                hbGdl = hb.trim(),
                                hematocritPct = hct.trim(),
                                reticulocytesPct = retic.trim(),
                                leukocytes = wbc.trim(),
                                ancNeutrophils = anc.trim(),
                                platelets = plt.trim(),
                                bilirubin = bili.trim(),
                                ferritinNgMl = ferritin.trim(),
                                creatinineMgDl = creat.trim(),
                                tcdStatus = tcd,
                                notes = notes.trim()
                            )
                        )
                        hb = ""; hct = ""; retic = ""; wbc = ""; anc = ""
                        plt = ""; bili = ""; ferritin = ""; creat = ""; notes = ""
                        expanded = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar Análisis", textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun LabHistoryCard(
    lab: LabResultRecord,
    baselineHb: String,
    onDelete: () -> Unit
) {
    val currentHb = Phase4LabGuidanceEngine.parseLabNumber(lab.hbGdl)
    val basal = Phase4LabGuidanceEngine.parseLabNumber(baselineHb)
    val deltaText = if (currentHb != null && basal != null) {
        val diff = currentHb - basal
        val sign = if (diff >= 0) "+" else ""
        String.format(Locale.US, "Comparación vs. Hb basal (%.1f g/dL): %s%.1f g/dL (dato informativo; validar con hematólogo)", basal, sign, diff)
    } else null

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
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
                    text = "📅 ${lab.testDate}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDelete) {
                    Text(
                        text = "Eliminar",
                        color = AppColors.SosRed,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            val lines = buildList {
                if (lab.hbGdl.isNotBlank()) add("Hemoglobina: ${lab.hbGdl} g/dL")
                if (lab.hematocritPct.isNotBlank()) add("Hematocrito: ${lab.hematocritPct} %")
                if (lab.reticulocytesPct.isNotBlank()) add("Reticulocitos: ${lab.reticulocytesPct} %")
                if (lab.leukocytes.isNotBlank()) add("Leucocitos: ${lab.leukocytes}")
                if (lab.ancNeutrophils.isNotBlank()) add("Neutrófilos (ANC): ${lab.ancNeutrophils}")
                if (lab.platelets.isNotBlank()) add("Plaquetas: ${lab.platelets}")
                if (lab.bilirubin.isNotBlank()) add("Bilirrubina: ${lab.bilirubin}")
                if (lab.ferritinNgMl.isNotBlank()) add("Ferritina: ${lab.ferritinNgMl} ng/mL")
                if (lab.creatinineMgDl.isNotBlank()) add("Función renal: ${lab.creatinineMgDl}")
                if (lab.tcdStatus.isNotBlank() && lab.tcdStatus != "No aplica / Pendiente") add("DTC: ${lab.tcdStatus}")
                if (lab.notes.isNotBlank()) add("Notas: ${lab.notes}")
            }
            lines.forEach {
                Text(text = "• $it", style = MaterialTheme.typography.bodySmall)
            }
            if (deltaText != null) {
                Surface(
                    color = AppColors.ClinicalBlueContainer,
                    contentColor = AppColors.OnClinicalBlueContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.OnClinicalBlueContainer,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TransfusionEntryForm(onAddTransfusion: (TransfusionRecord) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var date by rememberSaveable { mutableStateOf(ClinicalCalculators.todayIsoDate()) }
    var dateError by rememberSaveable { mutableStateOf<String?>(null) }
    var type by rememberSaveable { mutableStateOf(transfusionTypes.first()) }
    var units by rememberSaveable { mutableStateOf("1") }
    var preHb by rememberSaveable { mutableStateOf("") }
    var postHb by rememberSaveable { mutableStateOf("") }
    var hospital by rememberSaveable { mutableStateOf("") }
    var hadReaction by rememberSaveable { mutableStateOf(false) }
    var reactionNotes by rememberSaveable { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AppColors.SosRed.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "➕ Registrar Transfusión de Sangre",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SosRed,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (expanded) "Cerrar ▲" else "Abrir ▼",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SosRed,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (expanded) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it; dateError = null },
                    label = { Text("Fecha (AAAA-MM-DD)") },
                    isError = dateError != null,
                    supportingText = dateError?.let { err -> { Text(err) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(transfusionTypes) { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = units,
                        onValueChange = { units = it },
                        label = { Text("Unidades") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = preHb,
                        onValueChange = { preHb = it },
                        label = { Text("Hb pre") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = postHb,
                        onValueChange = { postHb = it },
                        label = { Text("Hb post") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = hospital,
                    onValueChange = { hospital = it },
                    label = { Text("Hospital / Banco de sangre") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hadReaction, onCheckedChange = { hadReaction = it })
                    Text("¿Hubo alguna reacción o molestia posterior?", style = MaterialTheme.typography.bodySmall)
                }
                if (hadReaction) {
                    OutlinedTextField(
                        value = reactionNotes,
                        onValueChange = { reactionNotes = it },
                        label = { Text("Describe la reacción") },
                        placeholder = { Text("Ej. fiebre, urticaria, orina oscura") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                dateError?.let { err ->
                    Text(
                        text = "⚠️ $err",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.SosRed
                    )
                }
                Button(
                    onClick = {
                        val raw = date.ifBlank { ClinicalCalculators.todayIsoDate() }
                        val validDate = ClinicalCalculators.normalizeValidClinicalDate(raw, allowFuture = false)
                        if (validDate == null) {
                            dateError = "Usa una fecha válida (AAAA-MM-DD o DD/MM/AAAA, no futura)."
                            return@Button
                        }
                        dateError = null
                        date = validDate
                        onAddTransfusion(
                            TransfusionRecord(
                                transfusionDate = validDate,
                                transfusionType = type,
                                unitsCount = units.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                preHbGdl = preHb.trim(),
                                postHbGdl = postHb.trim(),
                                hospital = hospital.trim(),
                                hadReaction = hadReaction,
                                reactionNotes = reactionNotes.trim()
                            )
                        )
                        units = "1"; preHb = ""; postHb = ""; hospital = ""
                        hadReaction = false; reactionNotes = ""; expanded = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidRedButton)
                ) {
                    Text("Guardar Transfusión", color = Color.White, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun TransfusionHistoryCard(
    record: TransfusionRecord,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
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
                    text = "🩸 ${record.transfusionDate} · ${record.transfusionType}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SosRed,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onDelete) {
                    Text(
                        text = "Eliminar",
                        color = AppColors.SosRed,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Text("• Unidades: ${record.unitsCount}", style = MaterialTheme.typography.bodySmall)
            if (record.preHbGdl.isNotBlank() || record.postHbGdl.isNotBlank()) {
                Text(
                    "• Hemoglobina pre/post: ${record.preHbGdl.ifBlank { "--" }} → ${record.postHbGdl.ifBlank { "--" }} g/dL",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (record.hospital.isNotBlank()) {
                Text("• Lugar: ${record.hospital}", style = MaterialTheme.typography.bodySmall)
            }
            if (record.hadReaction) {
                Text(
                    "⚠️ Reacción reportada: ${record.reactionNotes.ifBlank { "Sí" }}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.SosRed
                )
            }
        }
    }
}

@Composable
private fun EmptyRecordCard(message: String) {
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

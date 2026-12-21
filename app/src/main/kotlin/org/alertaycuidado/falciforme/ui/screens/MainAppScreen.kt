package org.alertaycuidado.falciforme.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.data.local.VaccineControlRecord
import org.alertaycuidado.falciforme.model.LatAmPresetCity
import org.alertaycuidado.falciforme.sos.SosAudioState
import org.alertaycuidado.falciforme.ui.AppTab
import org.alertaycuidado.falciforme.ui.MainUiState
import org.alertaycuidado.falciforme.ui.theme.AppColors
import org.alertaycuidado.falciforme.ui.theme.AppThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    uiState: MainUiState,
    sosAudioState: SosAudioState,
    isDarkTheme: Boolean = false,
    onSetThemeMode: (AppThemeMode) -> Unit = {},
    onAcceptDisclaimer: () -> Unit,
    onOpenDisclaimerDialog: (Boolean) -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSosHaptic: () -> Unit,
    onActivateSos: () -> Unit,
    onSilenceSosSound: () -> Unit,
    onReactivateSosAlarm: () -> Unit,
    onCloseSos: () -> Unit,
    onOpenDoctorScreen: () -> Unit,
    onCloseDoctorScreen: () -> Unit,
    onSaveProfile: (PatientProfile) -> Unit,
    onAddLab: (LabResultRecord) -> Unit,
    onUpdateLab: (LabResultRecord) -> Unit = {},
    onDeleteLab: (Long) -> Unit,
    onAddTransfusion: (TransfusionRecord) -> Unit,
    onUpdateTransfusion: (TransfusionRecord) -> Unit = {},
    onDeleteTransfusion: (Long) -> Unit,
    onAddPainEpisode: (PainEpisodeRecord) -> Unit = {},
    onUpdatePainEpisode: (PainEpisodeRecord) -> Unit = {},
    onDeletePainEpisode: (Long) -> Unit = {},
    onAddReminder: (CareReminderRecord) -> Unit = {},
    onUpdateReminder: (CareReminderRecord) -> Unit = {},
    onMarkReminderCompleted: (Long) -> Unit = {},
    onToggleReminder: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteReminder: (Long) -> Unit = {},
    onAddVaccine: (VaccineControlRecord) -> Unit = {},
    onUpdateVaccine: (VaccineControlRecord) -> Unit = {},
    onDeleteVaccine: (Long) -> Unit = {},
    onBuildBackupJson: () -> String = { "" },
    onRestoreBackupJson: (String) -> Result<String> = { Result.failure(IllegalStateException("No disponible")) },
    onToggleChecklist: (String, Boolean) -> Unit,
    onSyncNewsNow: () -> Unit = {},
    onSyncGeneralNewsNow: () -> Unit = {},
    onSetHomeAltitude: () -> Unit = {},
    onClearHomeAltitude: () -> Unit = {},
    onFetchWeatherByCoordinates: (Double, Double, String) -> Unit = { _, _, _ -> },
    onSelectWeatherCity: (LatAmPresetCity) -> Unit = {},
    onSearchWeatherCity: (String) -> Unit = {}
) {
    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text("Cargando guía clínica...")
            }
        }
        return
    }

    val content = uiState.content
    if (content == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(uiState.loadError ?: "No se pudo cargar la base clínica local.")
        }
        return
    }

    if (uiState.isDoctorScreenOpen) {
        BackHandler { onCloseDoctorScreen() }
        DoctorEmergencyOverlay(
            profile = uiState.profile,
            lastTransfusion = uiState.transfusions.firstOrNull(),
            transfusionRiskWindow = uiState.latestTransfusionRiskWindow,
            guidelines = content.emergency.doctorGuidelines,
            onClose = onCloseDoctorScreen
        )
        return
    }

    if (uiState.isSosActive) {
        // El botón Atrás se gestiona dentro de SosActiveOverlay (pide confirmación antes de cerrar).
        SosActiveOverlay(
            sosConfig = content.emergency.sosConfig,
            profile = uiState.profile,
            country = uiState.selectedCountry,
            audioState = sosAudioState,
            onSilenceSound = onSilenceSosSound,
            onReactivateAlarm = onReactivateSosAlarm,
            onOpenDoctorScreen = onOpenDoctorScreen,
            onCloseSos = onCloseSos
        )
        return
    }

    var menuResetNonce by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Alerta y Cuidado Falciforme",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Guía gratuita · México y LatAm",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = Color(0xFFFFEBEE)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.BrandTopBarRed,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                actions = {
                    TextButton(
                        onClick = {
                            onSetThemeMode(if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK)
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 1.dp),
                        contentPadding = PaddingValues(horizontal = 5.dp)
                    ) {
                        Text(
                            text = if (isDarkTheme) "☀️" else "🌙",
                            fontSize = 16.sp,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    TextButton(
                        onClick = onOpenDoctorScreen,
                        modifier = Modifier.defaultMinSize(minWidth = 1.dp),
                        contentPadding = PaddingValues(horizontal = 5.dp)
                    ) {
                        Text(
                            text = "🩺 Médico",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    TextButton(
                        onClick = { onOpenDisclaimerDialog(true) },
                        modifier = Modifier.defaultMinSize(minWidth = 1.dp),
                        contentPadding = PaddingValues(horizontal = 5.dp)
                    ) {
                        Text(
                            text = "ℹ️ Aviso",
                            color = Color(0xFFFFEBEE),
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = uiState.selectedTab == tab,
                        onClick = {
                            if (uiState.selectedTab == tab) {
                                menuResetNonce++
                            } else {
                                onSelectTab(tab)
                            }
                        },
                        icon = { Text(tab.iconText, fontSize = 18.sp) },
                        label = { Text(tab.label, maxLines = 1, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                AppTab.SOS -> SosAndEmergencyScreen(
                    catalog = content.emergency,
                    profile = uiState.profile,
                    selectedCountry = uiState.selectedCountry,
                    onSelectCountry = onSelectCountry,
                    onSosHaptic = onSosHaptic,
                    onActivateSos = onActivateSos,
                    onOpenDoctorScreen = onOpenDoctorScreen
                )

                AppTab.PREVENTION -> PreventionAndStagesScreen(
                    catalog = content.stagesClimateTravel,
                    checkedChecklistIds = uiState.checkedChecklistIds,
                    onToggleChecklist = onToggleChecklist,
                    weatherSnapshot = uiState.weatherSnapshot,
                    weatherEvaluation = uiState.weatherEvaluation,
                    isWeatherLoading = uiState.isWeatherLoading,
                    weatherStatusMessage = uiState.weatherStatusMessage,
                    citySearchResults = uiState.citySearchResults,
                    homeAltitudeMeters = uiState.homeAltitudeMeters,
                    onSetHomeAltitude = onSetHomeAltitude,
                    onClearHomeAltitude = onClearHomeAltitude,
                    onFetchWeatherByCoordinates = onFetchWeatherByCoordinates,
                    onSelectWeatherCity = onSelectWeatherCity,
                    onSearchWeatherCity = onSearchWeatherCity,
                    recommendedStageId = uiState.ageInfo?.recommendedStageId,
                    menuResetNonce = menuResetNonce
                )

                AppTab.NUTRITION -> NutritionAndRemediesScreen(
                    catalog = content.nutritionAndRemedies,
                    initialWeightKg = uiState.profile.weightKg,
                    isUnderSixMonthsDefault = uiState.ageInfo?.isUnderSixMonths == true,
                    menuResetNonce = menuResetNonce
                )

                AppTab.MEDICAL_GUIDE -> MedicalGuideAndNewsScreen(
                    catalog = content.medications,
                    newsCatalog = uiState.newsCatalog,
                    lastNewsSyncLabel = uiState.lastNewsSyncLabel,
                    isNewsSyncing = uiState.isNewsSyncing,
                    newsSyncMessage = uiState.newsSyncMessage,
                    onSyncNewsNow = onSyncNewsNow,
                    generalNews = uiState.generalNews,
                    lastGeneralNewsSyncLabel = uiState.lastGeneralNewsSyncLabel,
                    isGeneralNewsLoading = uiState.isGeneralNewsLoading,
                    generalNewsStatusMessage = uiState.generalNewsStatusMessage,
                    onSyncGeneralNewsNow = onSyncGeneralNewsNow
                )

                AppTab.PROFILE -> PatientProfileAndLabsScreen(
                    profile = uiState.profile,
                    labs = uiState.labs,
                    transfusions = uiState.transfusions,
                    painEpisodes = uiState.painEpisodes,
                    reminders = uiState.reminders,
                    vaccines = uiState.vaccines,
                    selectedCountry = uiState.selectedCountry,
                    themeMode = uiState.themeMode,
                    onSetThemeMode = onSetThemeMode,
                    totalUnits = uiState.totalTransfusedUnits,
                    riskWindow = uiState.latestTransfusionRiskWindow,
                    onSaveProfile = onSaveProfile,
                    onAddLab = onAddLab,
                    onUpdateLab = onUpdateLab,
                    onDeleteLab = onDeleteLab,
                    onAddTransfusion = onAddTransfusion,
                    onUpdateTransfusion = onUpdateTransfusion,
                    onDeleteTransfusion = onDeleteTransfusion,
                    onAddPainEpisode = onAddPainEpisode,
                    onUpdatePainEpisode = onUpdatePainEpisode,
                    onDeletePainEpisode = onDeletePainEpisode,
                    onAddReminder = onAddReminder,
                    onUpdateReminder = onUpdateReminder,
                    onMarkReminderCompleted = onMarkReminderCompleted,
                    onToggleReminder = onToggleReminder,
                    onDeleteReminder = onDeleteReminder,
                    onAddVaccine = onAddVaccine,
                    onUpdateVaccine = onUpdateVaccine,
                    onDeleteVaccine = onDeleteVaccine,
                    onBuildBackupJson = onBuildBackupJson,
                    onRestoreBackupJson = onRestoreBackupJson,
                    onOpenDoctorScreen = onOpenDoctorScreen,
                    menuResetNonce = menuResetNonce
                )
            }
        }
    }

    if (!uiState.profile.hasAcceptedDisclaimer || uiState.isDisclaimerDialogOpen) {
        AlertDialog(
            onDismissRequest = {
                if (uiState.profile.hasAcceptedDisclaimer) onOpenDisclaimerDialog(false)
            },
            title = {
                Text(
                    text = "⚠️ Aviso Médico y Ético Importante",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Esta aplicación es una guía educativa y de registro personal creada sin fines de lucro para apoyar a familias y pacientes con Enfermedad de Células Falciformes.\n\n" +
                        "• NO diagnostica enfermedades ni receta dosis individualizadas.\n" +
                        "• Cada persona es distinta según su genotipo (SS, SC, Sβ⁰, Sβ⁺) y factores propios; todo tratamiento o ajuste debe validarse con su hematólogo.\n" +
                        "• Tus datos médicos se guardan 100% dentro de este teléfono y funcionan sin internet (offline). La red solo se usa si consultas Noticias oficiales o el Radar de Clima/Altitud (enviando únicamente las coordenadas o ciudad elegida a Open-Meteo, nunca datos clínicos).\n" +
                        "• Ante fiebre ≥ 38.3 °C, dificultad para respirar, dedo/mano/pie hinchado o signos de coágulo/ACV, acuda de inmediato a Urgencias.",
                    textAlign = TextAlign.Justify,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAcceptDisclaimer()
                        onOpenDisclaimerDialog(false)
                    }
                ) {
                    Text("Entendido y continuar")
                }
            }
        )
    }
}

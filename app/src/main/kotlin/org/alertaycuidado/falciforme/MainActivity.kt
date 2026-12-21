package org.alertaycuidado.falciforme

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import org.alertaycuidado.falciforme.ui.AppViewModel
import org.alertaycuidado.falciforme.ui.screens.MainAppScreen
import org.alertaycuidado.falciforme.ui.theme.AlertaYCuidadoFalciformeTheme
import org.alertaycuidado.falciforme.ui.theme.AppThemeMode

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Solo al abrir desde el acceso directo (no al rotar la pantalla).
        if (savedInstanceState == null) handleSosShortcut(intent)
        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val sosAudioState by viewModel.sosAudioState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = when (uiState.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            AlertaYCuidadoFalciformeTheme(darkTheme = effectiveDark) {
                MainAppScreen(
                    uiState = uiState,
                    sosAudioState = sosAudioState,
                    isDarkTheme = effectiveDark,
                    onSetThemeMode = viewModel::setThemeMode,
                    onAcceptDisclaimer = viewModel::acceptDisclaimer,
                    onOpenDisclaimerDialog = viewModel::setDisclaimerDialogOpen,
                    onSelectTab = viewModel::selectTab,
                    onSelectCountry = viewModel::selectCountry,
                    onSosHaptic = viewModel::triggerSosConfirmationHaptic,
                    onActivateSos = viewModel::activateSos,
                    onSilenceSosSound = viewModel::silenceSosSound,
                    onReactivateSosAlarm = viewModel::reactivateSosAlarm,
                    onCloseSos = viewModel::closeSos,
                    onOpenDoctorScreen = viewModel::openDoctorScreen,
                    onCloseDoctorScreen = viewModel::closeDoctorScreen,
                    onSaveProfile = viewModel::saveProfile,
                    onAddLab = viewModel::addLabResult,
                    onUpdateLab = viewModel::updateLabResult,
                    onDeleteLab = viewModel::deleteLabResult,
                    onAddTransfusion = viewModel::addTransfusion,
                    onUpdateTransfusion = viewModel::updateTransfusion,
                    onDeleteTransfusion = viewModel::deleteTransfusion,
                    onAddPainEpisode = viewModel::addPainEpisode,
                    onUpdatePainEpisode = viewModel::updatePainEpisode,
                    onDeletePainEpisode = viewModel::deletePainEpisode,
                    onAddReminder = viewModel::addReminder,
                    onUpdateReminder = viewModel::updateReminder,
                    onMarkReminderCompleted = viewModel::markReminderCompleted,
                    onToggleReminder = viewModel::toggleReminderEnabled,
                    onDeleteReminder = viewModel::deleteReminder,
                    onAddVaccine = viewModel::addVaccine,
                    onUpdateVaccine = viewModel::updateVaccine,
                    onDeleteVaccine = viewModel::deleteVaccine,
                    onBuildBackupJson = viewModel::buildBackupJson,
                    onRestoreBackupJson = viewModel::restoreFromBackupJson,
                    onToggleChecklist = viewModel::toggleChecklistItem,
                    onSyncNewsNow = viewModel::syncNewsNow,
                    onSyncGeneralNewsNow = viewModel::syncGeneralNewsNow,
                    onSetHomeAltitude = viewModel::setHomeAltitudeFromCurrentSnapshot,
                    onClearHomeAltitude = viewModel::clearHomeAltitude,
                    onFetchWeatherByCoordinates = viewModel::fetchWeatherForCoordinates,
                    onSelectWeatherCity = viewModel::fetchWeatherForCity,
                    onSearchWeatherCity = viewModel::searchWeatherCities
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSosShortcut(intent)
    }

    private fun handleSosShortcut(intent: Intent?) {
        if (intent?.action == ACTION_SOS) {
            viewModel.requestSosFromShortcut()
            // Evita reactivar la alerta si Android vuelve a entregar el mismo intent.
            intent.action = Intent.ACTION_MAIN
        }
    }

    companion object {
        const val ACTION_SOS = "org.alertaycuidado.falciforme.ACTION_SOS"
    }
}

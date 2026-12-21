package org.alertaycuidado.falciforme.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.alertaycuidado.falciforme.data.backup.LocalBackupManager
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.local.LabResultRecord
import org.alertaycuidado.falciforme.data.local.PainEpisodeRecord
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.data.local.VaccineControlRecord
import org.alertaycuidado.falciforme.data.remote.Phase3ConnectivityRepository
import org.alertaycuidado.falciforme.data.repository.AllClinicalContent
import org.alertaycuidado.falciforme.data.repository.ClinicalContentLoader
import org.alertaycuidado.falciforme.data.repository.PatientRecordsRepository
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.domain.PatientAgeInfo
import org.alertaycuidado.falciforme.domain.Phase3ClinicalEvaluator
import org.alertaycuidado.falciforme.domain.TransfusionRiskWindow
import org.alertaycuidado.falciforme.model.EmergencyCountry
import org.alertaycuidado.falciforme.model.EnvironmentalEvaluation
import org.alertaycuidado.falciforme.model.GeneralNewsItem
import org.alertaycuidado.falciforme.model.LatAmPresetCity
import org.alertaycuidado.falciforme.model.NewsFeedCatalog
import org.alertaycuidado.falciforme.model.WeatherAltitudeSnapshot
import org.alertaycuidado.falciforme.reminders.ReminderScheduler
import org.alertaycuidado.falciforme.sos.SosAlertController
import org.alertaycuidado.falciforme.sos.SosAudioState
import org.alertaycuidado.falciforme.ui.theme.AppThemeMode

enum class AppTab(val label: String, val iconText: String) {
    SOS("SOS", "🚨"),
    PREVENTION("Escudo", "🛡️"),
    NUTRITION("Nutrición", "💧"),
    MEDICAL_GUIDE("Guía", "💊"),
    PROFILE("Mi Ficha", "📋")
}

data class MainUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val content: AllClinicalContent? = null,
    val profile: PatientProfile = PatientProfile(),
    val labs: List<LabResultRecord> = emptyList(),
    val transfusions: List<TransfusionRecord> = emptyList(),
    val painEpisodes: List<PainEpisodeRecord> = emptyList(),
    val reminders: List<CareReminderRecord> = emptyList(),
    val vaccines: List<VaccineControlRecord> = emptyList(),
    val checkedChecklistIds: Set<String> = emptySet(),
    val selectedTab: AppTab = AppTab.SOS,
    val isSosActive: Boolean = false,
    val isDoctorScreenOpen: Boolean = false,
    val isDisclaimerDialogOpen: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val newsCatalog: NewsFeedCatalog? = null,
    val homeAltitudeMeters: Double? = null,
    val lastNewsSyncLabel: String = "Catálogo verificado incluido",
    val isNewsSyncing: Boolean = false,
    val newsSyncMessage: String? = null,
    val generalNews: List<GeneralNewsItem> = emptyList(),
    val lastGeneralNewsSyncLabel: String = "Toca actualizar con internet",
    val isGeneralNewsLoading: Boolean = false,
    val generalNewsStatusMessage: String? = null,
    val weatherSnapshot: WeatherAltitudeSnapshot? = null,
    val weatherEvaluation: EnvironmentalEvaluation? = null,
    val isWeatherLoading: Boolean = false,
    val weatherStatusMessage: String? = null,
    val citySearchResults: List<LatAmPresetCity> = emptyList()
) {
    val selectedCountry: EmergencyCountry?
        get() = content?.emergency?.countries?.firstOrNull { it.code == profile.countryCode }
            ?: content?.emergency?.countries?.firstOrNull()

    val latestTransfusionRiskWindow: TransfusionRiskWindow?
        get() = ClinicalCalculators.evaluateTransfusionRiskWindow(transfusions.firstOrNull()?.transfusionDate)

    val totalTransfusedUnits: Int
        get() = transfusions.sumOf { it.unitsCount }

    val ageInfo: PatientAgeInfo?
        get() = ClinicalCalculators.computeAgeFromBirthDate(profile.birthDateIso)
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val contentLoader = ClinicalContentLoader(application)
    private val recordsRepository = PatientRecordsRepository(application)
    private val connectivityRepository = Phase3ConnectivityRepository(application, recordsRepository)
    private val sosController = SosAlertController(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val sosAudioState: StateFlow<SosAudioState> = sosController.audioState

    /** SOS solicitado desde el acceso directo antes de que termine la carga inicial. */
    private val pendingSosRequest = java.util.concurrent.atomic.AtomicBoolean(false)

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                ReminderScheduler.ensureNotificationChannel(getApplication())
                val content = contentLoader.loadAll()
                val profile = recordsRepository.getProfile()
                val labs = recordsRepository.getAllLabs()
                val transfusions = recordsRepository.getAllTransfusions()
                val painEpisodes = recordsRepository.getAllPainEpisodes()
                val reminders = recordsRepository.getAllReminders()
                val vaccines = recordsRepository.getAllVaccines()
                val checked = recordsRepository.getCheckedChecklistIds()
                val newsCatalog = connectivityRepository.loadInitialNews()
                val lastNewsSyncLabel = connectivityRepository.getLastNewsSyncLabel()
                val cachedGeneralNews = connectivityRepository.loadCachedGeneralNews()
                val lastGeneralNewsSyncLabel = connectivityRepository.getLastGeneralNewsSyncLabel()
                val themeMode = AppThemeMode.fromStorageKey(recordsRepository.getSetting("theme_mode"))
                val homeAltitude = connectivityRepository.getHomeAltitudeMeters()
                val cachedWeather = connectivityRepository.loadCachedWeatherSnapshot()
                val weatherEval = cachedWeather?.let {
                    Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(it, homeAltitude)
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = null,
                        content = content,
                        profile = profile,
                        labs = labs,
                        transfusions = transfusions,
                        painEpisodes = painEpisodes,
                        reminders = reminders,
                        vaccines = vaccines,
                        checkedChecklistIds = checked,
                        themeMode = themeMode,
                        newsCatalog = newsCatalog,
                        homeAltitudeMeters = homeAltitude,
                        lastNewsSyncLabel = lastNewsSyncLabel,
                        generalNews = cachedGeneralNews,
                        lastGeneralNewsSyncLabel = lastGeneralNewsSyncLabel,
                        weatherSnapshot = cachedWeather,
                        weatherEvaluation = weatherEval
                    )
                }
                if (connectivityRepository.shouldAutoSyncNews()) {
                    syncNewsInternal(isBackgroundAuto = true)
                }
                if (connectivityRepository.shouldAutoSyncGeneralNews()) {
                    syncGeneralNewsInternal(isBackgroundAuto = true)
                }
                if (pendingSosRequest.getAndSet(false)) {
                    launch(Dispatchers.Main) { activateSos() }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = err.message ?: "Error al cargar la guía clínica."
                    )
                }
                if (pendingSosRequest.getAndSet(false)) {
                    launch(Dispatchers.Main) { activateSos() }
                }
            }
        }
    }

    fun acceptDisclaimer() {
        val updated = _uiState.value.profile.copy(hasAcceptedDisclaimer = true)
        saveProfile(updated)
    }

    fun setDisclaimerDialogOpen(open: Boolean) {
        _uiState.update { it.copy(isDisclaimerDialogOpen = open) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.setSetting("theme_mode", mode.storageKey)
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectCountry(countryCode: String) {
        val updated = _uiState.value.profile.copy(countryCode = countryCode)
        saveProfile(updated)
    }

    fun saveProfile(profile: PatientProfile) {
        _uiState.update { it.copy(profile = profile) }
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.saveProfile(profile)
        }
    }

    fun addLabResult(record: LabResultRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.insertLab(record)
            val refreshed = recordsRepository.getAllLabs()
            _uiState.update { it.copy(labs = refreshed) }
        }
    }

    fun updateLabResult(record: LabResultRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.updateLab(record)
            val refreshed = recordsRepository.getAllLabs()
            _uiState.update { it.copy(labs = refreshed) }
        }
    }

    fun deleteLabResult(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.deleteLab(id)
            val refreshed = recordsRepository.getAllLabs()
            _uiState.update { it.copy(labs = refreshed) }
        }
    }

    fun addTransfusion(record: TransfusionRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.insertTransfusion(record)
            val refreshed = recordsRepository.getAllTransfusions()
            _uiState.update { it.copy(transfusions = refreshed) }
        }
    }

    fun updateTransfusion(record: TransfusionRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.updateTransfusion(record)
            val refreshed = recordsRepository.getAllTransfusions()
            _uiState.update { it.copy(transfusions = refreshed) }
        }
    }

    fun deleteTransfusion(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.deleteTransfusion(id)
            val refreshed = recordsRepository.getAllTransfusions()
            _uiState.update { it.copy(transfusions = refreshed) }
        }
    }

    fun addPainEpisode(record: PainEpisodeRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.insertPainEpisode(record)
            val refreshed = recordsRepository.getAllPainEpisodes()
            _uiState.update { it.copy(painEpisodes = refreshed) }
        }
    }

    fun updatePainEpisode(record: PainEpisodeRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.updatePainEpisode(record)
            val refreshed = recordsRepository.getAllPainEpisodes()
            _uiState.update { it.copy(painEpisodes = refreshed) }
        }
    }

    fun deletePainEpisode(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.deletePainEpisode(id)
            val refreshed = recordsRepository.getAllPainEpisodes()
            _uiState.update { it.copy(painEpisodes = refreshed) }
        }
    }

    fun addReminder(record: CareReminderRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            val newId = recordsRepository.insertReminder(record)
            val saved = record.copy(id = newId)
            if (saved.isEnabled) {
                ReminderScheduler.scheduleReminder(getApplication(), saved)
            }
            val refreshed = recordsRepository.getAllReminders()
            _uiState.update { it.copy(reminders = refreshed) }
        }
    }

    fun updateReminder(record: CareReminderRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.updateReminder(record)
            if (record.isEnabled) {
                ReminderScheduler.scheduleReminder(getApplication(), record)
            } else {
                ReminderScheduler.cancelReminder(getApplication(), record.id)
            }
            val refreshed = recordsRepository.getAllReminders()
            _uiState.update { it.copy(reminders = refreshed) }
        }
    }

    fun markReminderCompleted(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val stamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.forLanguageTag("es-MX"))
                .format(java.util.Date())
            recordsRepository.markReminderCompletedNow(id, stamp)
            val refreshed = recordsRepository.getAllReminders()
            _uiState.update { it.copy(reminders = refreshed) }
        }
    }

    fun toggleReminderEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.updateReminderEnabled(id, enabled)
            val updated = recordsRepository.getReminderById(id)
            if (updated != null && enabled) {
                ReminderScheduler.scheduleReminder(getApplication(), updated)
            } else {
                ReminderScheduler.cancelReminder(getApplication(), id)
            }
            val refreshed = recordsRepository.getAllReminders()
            _uiState.update { it.copy(reminders = refreshed) }
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            ReminderScheduler.cancelReminder(getApplication(), id)
            recordsRepository.deleteReminder(id)
            val refreshed = recordsRepository.getAllReminders()
            _uiState.update { it.copy(reminders = refreshed) }
        }
    }

    fun addVaccine(record: VaccineControlRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.insertVaccine(record)
            val refreshed = recordsRepository.getAllVaccines()
            _uiState.update { it.copy(vaccines = refreshed) }
        }
    }

    fun updateVaccine(record: VaccineControlRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.updateVaccine(record)
            val refreshed = recordsRepository.getAllVaccines()
            _uiState.update { it.copy(vaccines = refreshed) }
        }
    }

    fun deleteVaccine(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.deleteVaccine(id)
            val refreshed = recordsRepository.getAllVaccines()
            _uiState.update { it.copy(vaccines = refreshed) }
        }
    }

    fun buildBackupJson(): String =
        LocalBackupManager.encodeBackupJson(recordsRepository.exportBackupPayload())

    fun restoreFromBackupJson(rawJson: String): Result<String> {
        val parsed = LocalBackupManager.decodeBackupJson(rawJson)
        return parsed.mapCatching { payload ->
            val oldIds = recordsRepository.getAllReminders().map { it.id }
            oldIds.forEach { ReminderScheduler.cancelReminder(getApplication(), it) }
            recordsRepository.restoreBackupPayload(payload)
            ReminderScheduler.rescheduleAllEnabled(getApplication(), recordsRepository)

            val profile = recordsRepository.getProfile()
            val labs = recordsRepository.getAllLabs()
            val transfusions = recordsRepository.getAllTransfusions()
            val painEpisodes = recordsRepository.getAllPainEpisodes()
            val reminders = recordsRepository.getAllReminders()
            val vaccines = recordsRepository.getAllVaccines()
            val checked = recordsRepository.getCheckedChecklistIds()

            _uiState.update {
                it.copy(
                    profile = profile,
                    labs = labs,
                    transfusions = transfusions,
                    painEpisodes = painEpisodes,
                    reminders = reminders,
                    vaccines = vaccines,
                    checkedChecklistIds = checked
                )
            }
            "Respaldo restaurado: ${labs.size} análisis, ${transfusions.size} transfusiones, ${painEpisodes.size} dolor, ${vaccines.size} vacunas/controles, ${reminders.size} recordatorios."
        }
    }

    fun syncNewsNow() {
        viewModelScope.launch(Dispatchers.IO) {
            syncNewsInternal(isBackgroundAuto = false)
        }
    }

    fun syncGeneralNewsNow() {
        viewModelScope.launch(Dispatchers.IO) {
            syncGeneralNewsInternal(isBackgroundAuto = false)
        }
    }

    private fun syncGeneralNewsInternal(isBackgroundAuto: Boolean) {
        if (!isBackgroundAuto) {
            _uiState.update {
                it.copy(
                    isGeneralNewsLoading = true,
                    generalNewsStatusMessage = "Buscando noticias recientes en español..."
                )
            }
        }
        val result = connectivityRepository.syncGeneralNewsFromRemote()
        result.onSuccess { items ->
            val syncLabel = connectivityRepository.getLastGeneralNewsSyncLabel()
            _uiState.update {
                it.copy(
                    generalNews = items,
                    lastGeneralNewsSyncLabel = syncLabel,
                    isGeneralNewsLoading = false,
                    generalNewsStatusMessage = if (isBackgroundAuto) null else "✅ ${items.size} noticias recientes cargadas."
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isGeneralNewsLoading = false,
                    generalNewsStatusMessage = if (isBackgroundAuto) null else "⚠️ ${err.message ?: "No se pudieron actualizar las noticias"}"
                )
            }
        }
    }

    private fun syncNewsInternal(isBackgroundAuto: Boolean) {
        if (!isBackgroundAuto) {
            _uiState.update {
                it.copy(
                    isNewsSyncing = true,
                    newsSyncMessage = "Sincronizando noticias médicas..."
                )
            }
        }
        val result = connectivityRepository.syncNewsFromRemote()
        result.onSuccess { merged ->
            val syncLabel = connectivityRepository.getLastNewsSyncLabel()
            _uiState.update {
                it.copy(
                    newsCatalog = merged,
                    lastNewsSyncLabel = syncLabel,
                    isNewsSyncing = false,
                    newsSyncMessage = if (isBackgroundAuto) null else "✅ Noticias al día (${merged.articles.size} artículos)."
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isNewsSyncing = false,
                    newsSyncMessage = if (isBackgroundAuto) null else "⚠️ ${err.message ?: "No se pudo sincronizar"}"
                )
            }
        }
    }

    fun fetchWeatherForCity(city: LatAmPresetCity) {
        fetchWeatherForCoordinates(city.latitude, city.longitude, city.displayLabel)
    }

    fun fetchWeatherForCoordinates(latitude: Double, longitude: Double, locationLabel: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isWeatherLoading = true,
                    weatherStatusMessage = "Consultando clima y altitud de $locationLabel en Open-Meteo..."
                )
            }
            val result = connectivityRepository.fetchWeatherAndSave(latitude, longitude, locationLabel)
            result.onSuccess { snapshot ->
                val evaluation = Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(
                    snapshot,
                    _uiState.value.homeAltitudeMeters
                )
                _uiState.update {
                    it.copy(
                        weatherSnapshot = snapshot,
                        weatherEvaluation = evaluation,
                        isWeatherLoading = false,
                        weatherStatusMessage = "✅ Lectura guardada (${snapshot.fetchedAtLabel})"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isWeatherLoading = false,
                        weatherStatusMessage = "⚠️ ${err.message ?: "No se pudo consultar Open-Meteo"}"
                    )
                }
            }
        }
    }

    /** Marca la ubicación consultada como "donde vivo" (persona aclimatada a esa altitud). */
    fun setHomeAltitudeFromCurrentSnapshot() {
        val snapshot = _uiState.value.weatherSnapshot ?: return
        applyHomeAltitude(snapshot.elevationMeters)
    }

    fun clearHomeAltitude() {
        applyHomeAltitude(null)
    }

    private fun applyHomeAltitude(altitude: Double?) {
        _uiState.update { state ->
            state.copy(
                homeAltitudeMeters = altitude,
                weatherEvaluation = state.weatherSnapshot?.let {
                    Phase3ClinicalEvaluator.evaluateWeatherAndAltitude(it, altitude)
                }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            connectivityRepository.saveHomeAltitudeMeters(altitude)
        }
    }

    fun searchWeatherCities(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isWeatherLoading = true,
                    weatherStatusMessage = "Buscando ciudades..."
                )
            }
            val result = connectivityRepository.searchCityOnline(query)
            result.onSuccess { cities ->
                _uiState.update {
                    it.copy(
                        isWeatherLoading = false,
                        citySearchResults = cities,
                        weatherStatusMessage = if (cities.isEmpty()) {
                            "No se encontraron coincidencias para \"$query\"."
                        } else {
                            "Toca una ciudad encontrada para ver su altitud y clima:"
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isWeatherLoading = false,
                        weatherStatusMessage = "⚠️ ${err.message ?: "Error al buscar ciudad"}"
                    )
                }
            }
        }
    }

    fun toggleChecklistItem(itemId: String, checked: Boolean) {
        _uiState.update { state ->
            val next = if (checked) state.checkedChecklistIds + itemId else state.checkedChecklistIds - itemId
            state.copy(checkedChecklistIds = next)
        }
        viewModelScope.launch(Dispatchers.IO) {
            recordsRepository.setChecklistItemChecked(itemId, checked)
        }
    }

    fun triggerSosConfirmationHaptic() {
        sosController.triggerConfirmationHaptic()
    }

    fun requestSosFromShortcut() {
        pendingSosRequest.set(true)
        // Si la carga ya terminó, se activa aquí; si no, la activa loadInitialData al terminar.
        if (!_uiState.value.isLoading && pendingSosRequest.getAndSet(false)) {
            activateSos()
        }
    }

    fun activateSos() {
        _uiState.update { it.copy(isSosActive = true) }
        sosController.startSosAlarm()
    }

    fun silenceSosSound() {
        sosController.silenceSound()
    }

    fun reactivateSosAlarm() {
        sosController.startSosAlarm()
    }

    fun closeSos() {
        sosController.silenceSound()
        _uiState.update { it.copy(isSosActive = false) }
    }

    fun openDoctorScreen() {
        _uiState.update { it.copy(isDoctorScreenOpen = true) }
    }

    fun closeDoctorScreen() {
        _uiState.update { it.copy(isDoctorScreenOpen = false) }
    }

    override fun onCleared() {
        super.onCleared()
        sosController.stopAndRelease()
    }
}

package com.garagevault.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garagevault.app.AppGraph
import com.garagevault.app.data.model.DocumentItem
import com.garagevault.app.data.model.RecurrenceType
import com.garagevault.app.data.model.Reminder
import com.garagevault.app.data.model.Vehicle
import com.garagevault.app.data.model.VehicleDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GarageViewModel(private val appGraph: AppGraph) : ViewModel() {

    private val repository = appGraph.repository

    val vehicles: StateFlow<List<Vehicle>> = repository.vehicles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReminders: StateFlow<List<Reminder>> = repository.reminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val selectedVehicleId = MutableStateFlow<Long?>(null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val documentsForSelected: StateFlow<List<DocumentItem>> = selectedVehicleId
        .flatMapLatest { id -> if (id == null) kotlinx.coroutines.flow.flowOf(emptyList()) else repository.documents(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val remindersForSelected: StateFlow<List<Reminder>> = selectedVehicleId
        .flatMapLatest { id -> if (id == null) kotlinx.coroutines.flow.flowOf(emptyList()) else repository.remindersForVehicle(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val detailsForSelected: StateFlow<List<VehicleDetail>> = selectedVehicleId
        .flatMapLatest { id -> if (id == null) kotlinx.coroutines.flow.flowOf(emptyList()) else repository.vehicleDetails(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val darkThemeOverride: StateFlow<Boolean?> = appGraph.settingsRepository.useSystemDarkTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { appGraph.settingsRepository.setDarkTheme(enabled) }
    }

    fun selectVehicle(id: Long?) {
        selectedVehicleId.value = id
    }

    fun documentsFlow(vehicleId: Long) = repository.documents(vehicleId)

    fun remindersFlow(vehicleId: Long) = repository.remindersForVehicle(vehicleId)

    fun saveVehicle(vehicle: Vehicle, photoUri: Uri?) {
        viewModelScope.launch { repository.saveVehicle(vehicle, photoUri) }
    }

    fun deleteVehicle(vehicle: Vehicle) {
        viewModelScope.launch { repository.deleteVehicle(vehicle) }
    }

    fun addDocument(vehicleId: Long, category: String, title: String, uri: Uri, fileName: String) {
        viewModelScope.launch { repository.addDocument(vehicleId, category, title, uri, fileName) }
    }

    fun addVersion(vehicleId: Long, documentId: Long, uri: Uri, fileName: String) {
        viewModelScope.launch { repository.addVersion(vehicleId, documentId, uri, fileName) }
    }

    fun deleteDocument(document: DocumentItem) {
        viewModelScope.launch { repository.deleteDocument(document) }
    }

    fun versionsFlow(documentId: Long) = repository.versions(documentId)

    fun saveReminder(reminder: Reminder) {
        viewModelScope.launch { repository.saveReminder(reminder) }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch { repository.deleteReminder(reminder) }
    }

    fun markReminderDone(reminder: Reminder) {
        viewModelScope.launch { repository.markReminderDone(reminder) }
    }

    fun saveDetail(detail: VehicleDetail) {
        viewModelScope.launch { repository.saveDetail(detail) }
    }

    fun deleteDetail(detail: VehicleDetail) {
        viewModelScope.launch { repository.deleteDetail(detail) }
    }

    fun exportBackup(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching { appGraph.backupManager.exportTo(uri) }.isSuccess
            onDone(ok)
        }
    }

    fun importBackup(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching { appGraph.backupManager.importFrom(uri) }.isSuccess
            onDone(ok)
        }
    }

    fun storageSizeBytes(): Long = repository.storageSizeBytes()
}

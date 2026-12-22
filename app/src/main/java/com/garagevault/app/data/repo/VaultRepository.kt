package com.garagevault.app.data.repo

import android.content.Context
import android.net.Uri
import com.garagevault.app.data.db.AppDatabase
import com.garagevault.app.data.files.FileStore
import com.garagevault.app.data.model.DocumentItem
import com.garagevault.app.data.model.DocumentVersion
import com.garagevault.app.data.model.RecurrenceType
import com.garagevault.app.data.model.Reminder
import com.garagevault.app.data.model.Vehicle
import com.garagevault.app.data.model.VehicleDetail
import kotlinx.coroutines.flow.Flow

class VaultRepository(
    private val db: AppDatabase,
    private val fileStore: FileStore
) {
    fun vehicles(): Flow<List<Vehicle>> = db.vehicleDao().observeAll()

    suspend fun getVehicle(id: Long): Vehicle? = db.vehicleDao().getById(id)

    suspend fun saveVehicle(vehicle: Vehicle, photoUri: Uri?): Long {
        val id = db.vehicleDao().upsert(vehicle)
        val resolvedId = if (vehicle.id == 0L) id else vehicle.id
        if (photoUri != null) {
            val path = fileStore.copyVehiclePhoto(resolvedId, photoUri)
            db.vehicleDao().upsert(vehicle.copy(id = resolvedId, photoPath = path))
        }
        return resolvedId
    }

    suspend fun deleteVehicle(vehicle: Vehicle) {
        db.vehicleDao().delete(vehicle)
        fileStore.deleteVehicleFiles(vehicle.id)
    }

    fun documents(vehicleId: Long): Flow<List<DocumentItem>> =
        db.documentDao().observeForVehicle(vehicleId)

    fun versions(documentId: Long): Flow<List<DocumentVersion>> =
        db.documentDao().observeVersions(documentId)

    suspend fun addDocument(
        vehicleId: Long,
        category: String,
        title: String,
        uri: Uri,
        originalFileName: String
    ): Long {
        val documentId = db.documentDao().upsert(
            DocumentItem(vehicleId = vehicleId, category = category, title = title)
        )
        addVersion(vehicleId, documentId, uri, originalFileName)
        return documentId
    }

    suspend fun addVersion(
        vehicleId: Long,
        documentId: Long,
        uri: Uri,
        originalFileName: String
    ) {
        val latest = db.documentDao().getLatestVersion(documentId)
        val nextVersion = (latest?.versionNumber ?: 0) + 1
        val (path, size) = fileStore.copyDocumentVersion(
            vehicleId, documentId, nextVersion, uri, originalFileName
        )
        db.documentDao().insertVersion(
            DocumentVersion(
                documentId = documentId,
                versionNumber = nextVersion,
                fileName = originalFileName,
                filePath = path,
                mimeType = fileStore.mimeTypeFor(originalFileName),
                sizeBytes = size
            )
        )
    }

    suspend fun deleteDocument(document: DocumentItem) {
        db.documentDao().delete(document)
        fileStore.deleteDocumentFiles(document.vehicleId, document.id)
    }

    suspend fun deleteVersion(version: DocumentVersion) {
        db.documentDao().deleteVersion(version)
        fileStore.deleteFile(version.filePath)
    }

    fun reminders(): Flow<List<Reminder>> = db.reminderDao().observeAll()

    fun remindersForVehicle(vehicleId: Long): Flow<List<Reminder>> =
        db.reminderDao().observeForVehicle(vehicleId)

    suspend fun saveReminder(reminder: Reminder): Long = db.reminderDao().upsert(reminder)

    suspend fun deleteReminder(reminder: Reminder) = db.reminderDao().delete(reminder)

    suspend fun markReminderDone(reminder: Reminder) {
        if (reminder.recurrence == RecurrenceType.NONE) {
            db.reminderDao().delete(reminder)
        } else {
            val nextDue = nextDueDate(reminder.dueDate, reminder.recurrence, reminder.customDays)
            db.reminderDao().update(reminder.copy(dueDate = nextDue, isDone = false, lastNotifiedDate = 0))
        }
    }

    fun vehicleDetails(vehicleId: Long): Flow<List<VehicleDetail>> =
        db.vehicleDetailDao().observeForVehicle(vehicleId)

    suspend fun saveDetail(detail: VehicleDetail): Long = db.vehicleDetailDao().upsert(detail)

    suspend fun deleteDetail(detail: VehicleDetail) = db.vehicleDetailDao().delete(detail)

    fun storageSizeBytes(): Long = fileStore.totalSizeBytes()
}

fun nextDueDate(currentDue: Long, recurrence: RecurrenceType, customDays: Int): Long {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = currentDue
    when (recurrence) {
        RecurrenceType.MONTHLY -> cal.add(java.util.Calendar.MONTH, 1)
        RecurrenceType.QUARTERLY -> cal.add(java.util.Calendar.MONTH, 3)
        RecurrenceType.HALF_YEARLY -> cal.add(java.util.Calendar.MONTH, 6)
        RecurrenceType.YEARLY -> cal.add(java.util.Calendar.YEAR, 1)
        RecurrenceType.CUSTOM_DAYS -> cal.add(java.util.Calendar.DAY_OF_YEAR, customDays.coerceAtLeast(1))
        RecurrenceType.NONE -> {}
    }
    return cal.timeInMillis
}

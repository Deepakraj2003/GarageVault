package com.garagevault.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.garagevault.app.data.model.DocumentItem
import com.garagevault.app.data.model.DocumentVersion
import com.garagevault.app.data.model.Reminder
import com.garagevault.app.data.model.Vehicle
import com.garagevault.app.data.model.VehicleDetail
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<Vehicle>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun getById(id: Long): Vehicle?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(vehicle: Vehicle): Long

    @Delete
    suspend fun delete(vehicle: Vehicle)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE vehicleId = :vehicleId ORDER BY createdAt DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<DocumentItem>>

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun getById(id: Long): DocumentItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: DocumentItem): Long

    @Delete
    suspend fun delete(document: DocumentItem)

    @Query("SELECT * FROM document_versions WHERE documentId = :documentId ORDER BY versionNumber DESC")
    fun observeVersions(documentId: Long): Flow<List<DocumentVersion>>

    @Query("SELECT * FROM document_versions WHERE documentId = :documentId ORDER BY versionNumber DESC LIMIT 1")
    suspend fun getLatestVersion(documentId: Long): DocumentVersion?

    @Query("SELECT * FROM document_versions WHERE documentId = :documentId ORDER BY versionNumber DESC")
    suspend fun getVersionsOnce(documentId: Long): List<DocumentVersion>

    @Insert
    suspend fun insertVersion(version: DocumentVersion): Long

    @Delete
    suspend fun deleteVersion(version: DocumentVersion)

    @Query("SELECT * FROM documents WHERE vehicleId = :vehicleId")
    suspend fun getForVehicleOnce(vehicleId: Long): List<DocumentItem>

    @Query("SELECT * FROM document_versions WHERE documentId IN (SELECT id FROM documents WHERE vehicleId = :vehicleId)")
    suspend fun getVersionsForVehicleOnce(vehicleId: Long): List<DocumentVersion>

    @Query("SELECT * FROM documents")
    suspend fun getAllDocumentsOnce(): List<DocumentItem>

    @Query("SELECT * FROM document_versions")
    suspend fun getAllVersionsOnce(): List<DocumentVersion>
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY dueDate ASC")
    fun observeAll(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE vehicleId = :vehicleId ORDER BY dueDate ASC")
    fun observeForVehicle(vehicleId: Long): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE isDone = 0")
    suspend fun getPending(): List<Reminder>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: Reminder): Long

    @Update
    suspend fun update(reminder: Reminder)

    @Delete
    suspend fun delete(reminder: Reminder)
}

@Dao
interface VehicleDetailDao {
    @Query("SELECT * FROM vehicle_details WHERE vehicleId = :vehicleId ORDER BY sortOrder ASC")
    fun observeForVehicle(vehicleId: Long): Flow<List<VehicleDetail>>

    @Query("SELECT * FROM vehicle_details")
    suspend fun getAllOnce(): List<VehicleDetail>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(detail: VehicleDetail): Long

    @Delete
    suspend fun delete(detail: VehicleDetail)
}

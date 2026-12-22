package com.garagevault.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.garagevault.app.data.model.DocumentItem
import com.garagevault.app.data.model.DocumentVersion
import com.garagevault.app.data.model.Reminder
import com.garagevault.app.data.model.Vehicle
import com.garagevault.app.data.model.VehicleDetail

@Database(
    entities = [
        Vehicle::class,
        DocumentItem::class,
        DocumentVersion::class,
        Reminder::class,
        VehicleDetail::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun documentDao(): DocumentDao
    abstract fun reminderDao(): ReminderDao
    abstract fun vehicleDetailDao(): VehicleDetailDao
}

package com.garagevault.app.data.db

import androidx.room.TypeConverter
import com.garagevault.app.data.model.RecurrenceType

class Converters {
    @TypeConverter
    fun fromRecurrence(value: RecurrenceType): String = value.name

    @TypeConverter
    fun toRecurrence(value: String): RecurrenceType =
        RecurrenceType.entries.firstOrNull { it.name == value } ?: RecurrenceType.NONE
}

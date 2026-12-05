package lk.kdu.ac.mc.edureachcensus.database // Package declaration for the database

import androidx.room.TypeConverter // Import TypeConverter for Room to handle custom types
import java.util.Date // Import Date class for timestamp conversion

/**
 * Class containing methods to convert custom types to and from types Room can persist.
 */
class Converters {
    // Convert a Long timestamp from the database back into a Java Date object
    @TypeConverter
    fun fromTimestamp(value: Long?): Date? = value?.let { Date(it) }

    // Convert a Java Date object into a Long timestamp for storage in the database
    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? = date?.time
}

package cl.inacap.farmastock.data.local

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate

/** Fechas como números: ordenables en SQL y sin ambigüedad de zona horaria. Los enums los maneja Room por nombre. */
class Converters {
    @TypeConverter fun fromLocalDate(value: LocalDate?): Long? = value?.toEpochDay()
    @TypeConverter fun toLocalDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)
    @TypeConverter fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()
    @TypeConverter fun toInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)
}

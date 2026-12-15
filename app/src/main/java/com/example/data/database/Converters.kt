package com.example.data.database

import androidx.room.TypeConverter
import com.example.models.FrameCategory
import com.example.models.JobStatus
import com.example.models.LensIndication
import com.example.models.MovementType
import java.math.BigDecimal

class Converters {
    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let { BigDecimal(it) }

    @TypeConverter
    fun fromFrameCategory(value: FrameCategory): String = value.name

    @TypeConverter
    fun toFrameCategory(value: String): FrameCategory = FrameCategory.valueOf(value)

    @TypeConverter
    fun fromMovementType(value: MovementType): String = value.name

    @TypeConverter
    fun toMovementType(value: String): MovementType = MovementType.valueOf(value)

    @TypeConverter
    fun fromLensIndication(value: LensIndication): String = value.name

    @TypeConverter
    fun toLensIndication(value: String): LensIndication = LensIndication.valueOf(value)

    @TypeConverter
    fun fromJobStatus(value: JobStatus): String = value.name

    @TypeConverter
    fun toJobStatus(value: String): JobStatus = JobStatus.valueOf(value)
}

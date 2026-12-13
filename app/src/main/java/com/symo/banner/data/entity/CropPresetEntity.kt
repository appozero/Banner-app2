package com.symo.banner.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "crop_presets")
data class CropPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isDefault: Boolean = false,
    val cropTop: Float,
    val cropBottom: Float,
    val cropLeft: Float,
    val cropRight: Float
)

package com.symo.banner.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.symo.banner.data.entity.CropPresetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CropPresetDao {
    @Query("SELECT * FROM crop_presets ORDER BY id DESC")
    fun getAllPresets(): Flow<List<CropPresetEntity>>

    @Query("SELECT * FROM crop_presets WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultPreset(): CropPresetEntity?

    @Query("UPDATE crop_presets SET isDefault = 0")
    suspend fun clearDefaultFlags()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: CropPresetEntity): Long

    @Delete
    suspend fun deletePreset(preset: CropPresetEntity)

    @Query("DELETE FROM crop_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long)
}

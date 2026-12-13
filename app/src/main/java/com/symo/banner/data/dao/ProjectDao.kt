package com.symo.banner.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.symo.banner.data.entity.BannerProjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM banner_projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<BannerProjectEntity>>

    @Query("SELECT * FROM banner_projects WHERE id = :id")
    suspend fun getProjectById(id: Long): BannerProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: BannerProjectEntity): Long

    @Update
    suspend fun updateProject(project: BannerProjectEntity)

    @Delete
    suspend fun deleteProject(project: BannerProjectEntity)

    @Query("DELETE FROM banner_projects WHERE id = :id")
    suspend fun deleteProjectById(id: Long)
}

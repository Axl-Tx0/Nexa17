package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface OfflineModelDao {
    @Query("SELECT * FROM offline_models")
    fun observeInstalled(): Flow<List<OfflineModelEntity>>

    @Query("SELECT * FROM offline_models WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OfflineModelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OfflineModelEntity)

    @Query("DELETE FROM offline_models WHERE id = :id")
    suspend fun deleteById(id: String)
}

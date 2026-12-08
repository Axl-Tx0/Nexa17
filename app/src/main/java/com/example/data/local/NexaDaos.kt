package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE ownerUid = :ownerUid ORDER BY updatedAt DESC")
    fun observeByOwner(ownerUid: String): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id AND ownerUid = :ownerUid LIMIT 1")
    suspend fun getByIdForOwner(id: String, ownerUid: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id AND ownerUid = :ownerUid")
    suspend fun deleteByIdForOwner(id: String, ownerUid: String)

    @Query("SELECT COUNT(*) FROM projects WHERE ownerUid != ''")
    suspend fun countOwnedProjects(): Int

    @Query("UPDATE projects SET ownerUid = :ownerUid WHERE ownerUid = ''")
    suspend fun claimLegacyUnownedProjects(ownerUid: String)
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

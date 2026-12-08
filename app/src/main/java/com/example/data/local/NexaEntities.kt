package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val ownerUid: String = "",
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val payloadJson: String
)

@Entity(tableName = "offline_models")
data class OfflineModelEntity(
    @PrimaryKey val id: String,
    val installedFilePath: String,
    val downloadedBytes: Long,
    val installedAt: Long
)

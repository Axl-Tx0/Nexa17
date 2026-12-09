package com.example.data.repository

import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.domain.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val ownerUid: String = ""
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val projects: Flow<List<VideoProject>> = projectDao.observeByOwner(ownerUid).map { entities ->
        entities.mapNotNull { entity ->
            runCatching {
                json.decodeFromString<VideoProject>(entity.payloadJson).let { decoded ->
                    if (decoded.ownerUid.isBlank() && ownerUid.isNotBlank()) {
                        decoded.copy(ownerUid = ownerUid)
                    } else {
                        decoded
                    }
                }
            }.getOrNull()
        }
    }.flowOn(Dispatchers.Default)

    suspend fun claimLegacyUnownedIfFirstOwner() {
        if (ownerUid.isBlank()) return
        if (projectDao.countOwnedProjects() == 0) {
            projectDao.claimLegacyUnownedProjects(ownerUid)
        }
    }

    suspend fun getProject(id: String): VideoProject? {
        val entity = if (ownerUid.isNotBlank()) {
            projectDao.getByIdForOwner(id, ownerUid)
        } else {
            projectDao.getById(id)
        } ?: return null
        return runCatching {
            json.decodeFromString<VideoProject>(entity.payloadJson).let { decoded ->
                if (decoded.ownerUid.isBlank() && ownerUid.isNotBlank()) {
                    decoded.copy(ownerUid = ownerUid)
                } else {
                    decoded
                }
            }
        }.getOrNull()
    }

    suspend fun saveProject(project: VideoProject): VideoProject {
        val now = System.currentTimeMillis()
        val effectiveOwner = project.ownerUid.ifBlank { ownerUid }
        val updated = project.copy(
            ownerUid = effectiveOwner,
            updatedAt = maxOf(now, project.updatedAt)
        )
        val payload = json.encodeToString(updated)
        projectDao.upsert(
            ProjectEntity(
                id = updated.id,
                ownerUid = effectiveOwner,
                name = updated.name,
                createdAt = updated.createdAt,
                updatedAt = updated.updatedAt,
                payloadJson = payload
            )
        )
        return updated
    }

    suspend fun upsertExactFromCloud(cloudProject: VideoProject) {
        val effectiveOwner = cloudProject.ownerUid.ifBlank { ownerUid }
        val normalized = cloudProject.copy(ownerUid = effectiveOwner)
        val payload = json.encodeToString(normalized)
        projectDao.upsert(
            ProjectEntity(
                id = normalized.id,
                ownerUid = effectiveOwner,
                name = normalized.name,
                createdAt = normalized.createdAt,
                updatedAt = normalized.updatedAt,
                payloadJson = payload
            )
        )
    }

    suspend fun duplicateProject(project: VideoProject): VideoProject {
        val now = System.currentTimeMillis()
        val copy = project.copy(
            id = UUID.randomUUID().toString(),
            ownerUid = ownerUid,
            name = "${project.name} (Copia)",
            createdAt = now,
            updatedAt = now,
            lastExportPath = null
        )
        return saveProject(copy)
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteByIdForOwner(id, ownerUid)
    }
}

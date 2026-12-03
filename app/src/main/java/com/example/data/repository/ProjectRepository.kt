package com.example.data.repository

import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.domain.model.VideoProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class ProjectRepository(
    private val projectDao: ProjectDao
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val projects: Flow<List<VideoProject>> = projectDao.observeAll().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { json.decodeFromString<VideoProject>(entity.payloadJson) }.getOrNull()
        }
    }

    suspend fun getProject(id: String): VideoProject? {
        val entity = projectDao.getById(id) ?: return null
        return runCatching { json.decodeFromString<VideoProject>(entity.payloadJson) }.getOrNull()
    }

    suspend fun saveProject(project: VideoProject): VideoProject {
        val now = System.currentTimeMillis()
        val updated = project.copy(updatedAt = now)
        val payload = json.encodeToString(updated)
        projectDao.upsert(
            ProjectEntity(
                id = updated.id,
                name = updated.name,
                createdAt = updated.createdAt,
                updatedAt = updated.updatedAt,
                payloadJson = payload
            )
        )
        return updated
    }

    suspend fun duplicateProject(project: VideoProject): VideoProject {
        val now = System.currentTimeMillis()
        val copy = project.copy(
            id = UUID.randomUUID().toString(),
            name = "${project.name} (Copia)",
            createdAt = now,
            updatedAt = now,
            lastExportPath = null
        )
        return saveProject(copy)
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteById(id)
    }
}

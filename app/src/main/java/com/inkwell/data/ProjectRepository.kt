package com.inkwell.data

import android.content.Context
import androidx.lifecycle.LiveData
import com.inkwell.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ProjectRepository(private val context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val dao = database.projectDao()
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun getAllProjects(): Flow<List<Project>> = dao.getAllProjects().map { entities ->
        entities.map { entity ->
            try {
                json.decodeFromString<Project>(entity.jsonData)
            } catch (e: Exception) {
                Project(id = entity.id, name = entity.name)
            }
        }
    }

    suspend fun getProjectById(id: String): Project? {
        val entity = dao.getProjectById(id)
        return entity?.let {
            try {
                json.decodeFromString<Project>(it.jsonData)
            } catch (e: Exception) {
                Project(id = it.id, name = it.name)
            }
        }
    }

    suspend fun saveProject(project: Project) {
        val jsonString = json.encodeToString(project)
        val entity = ProjectEntity.fromProject(project, jsonString)
        dao.insert(entity)
    }

    suspend fun deleteProject(id: String) {
        dao.deleteById(id)
    }

    suspend fun searchProjects(query: String): Flow<List<Project>> = dao.searchProjects("%$query%").map { entities ->
        entities.map { entity ->
            try {
                json.decodeFromString<Project>(entity.jsonData)
            } catch (e: Exception) {
                Project(id = entity.id, name = entity.name)
            }
        }
    }

    fun exportProject(project: Project): String {
        return json.encodeToString(project)
    }

    suspend fun importProject(jsonString: String): Project {
        val project = json.decodeFromString<Project>(jsonString)
        saveProject(project)
        return project
    }
}
package com.inkwell.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "projects")
@Serializable
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val modifiedAt: Long,
    val jsonData: String,
    val thumbnailPath: String? = null,
    val version: Int = 2
) {
    companion object {
        fun fromProject(project: com.inkwell.model.Project, json: String): ProjectEntity {
            return ProjectEntity(
                id = project.id,
                name = project.name,
                createdAt = project.createdAt,
                modifiedAt = project.modifiedAt,
                jsonData = json,
                version = project.version
            )
        }
    }
}
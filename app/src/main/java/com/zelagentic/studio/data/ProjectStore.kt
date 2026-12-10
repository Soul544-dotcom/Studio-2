package com.zelagentic.studio.data

import android.content.Context
import com.google.gson.Gson
import java.io.File

private const val STORE_TAG = "ProjectStore"

class ProjectStore(private val context: Context) {
    private val gson = Gson()
    private val rootDir = File(context.filesDir, "projects")

    // TODO: Dispatchers.IO is not applied here because the contract fixes these signatures as non-suspend.
    // Files are small JSON documents; callers in MainViewModel invoke them synchronously.

    private fun ensureDir() {
        if (!rootDir.exists()) {
            val created = rootDir.mkdirs()
            if (!created && !rootDir.exists()) {
                ZelLogger.error(STORE_TAG, "ensureDir", "Failed to create directory ${rootDir.absolutePath}")
            }
        }
    }

    fun loadProjects(): List<Project> {
        ensureDir()
        val files = rootDir.listFiles()?.filter { it.isFile && it.name.endsWith(".json") } ?: return emptyList()
        return files.mapNotNull { file ->
            try {
                gson.fromJson(file.readText(Charsets.UTF_8), Project::class.java)
            } catch (e: Exception) {
                ZelLogger.error(STORE_TAG, "loadProjects", "Failed to parse ${file.name}", e)
                null
            }
        }.sortedBy { it.name }
    }

    fun saveProject(project: Project) {
        ensureDir()
        try {
            File(rootDir, "${project.id}.json").writeText(gson.toJson(project), Charsets.UTF_8)
        } catch (e: Exception) {
            ZelLogger.error(STORE_TAG, "saveProject", "Failed to save project ${project.id}", e)
        }
    }

    fun deleteProject(id: String) {
        try {
            val target = File(rootDir, "$id.json")
            if (target.exists() && !target.delete()) {
                ZelLogger.error(STORE_TAG, "deleteProject", "Delete returned false for $id")
            }
        } catch (e: Exception) {
            ZelLogger.error(STORE_TAG, "deleteProject", "Failed to delete project $id", e)
        }
    }
}

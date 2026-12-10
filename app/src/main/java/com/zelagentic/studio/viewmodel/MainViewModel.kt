package com.zelagentic.studio.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zelagentic.studio.data.AgentNode
import com.zelagentic.studio.data.Connection
import com.zelagentic.studio.data.GitHubExporter
import com.zelagentic.studio.data.GraphEngine
import com.zelagentic.studio.data.Project
import com.zelagentic.studio.data.ProjectStore
import com.zelagentic.studio.data.ZelLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private companion object {
        const val TAG = "MainViewModel"
    }

    private val store = ProjectStore(app)

    val projects = MutableStateFlow<List<Project>>(emptyList())
    val activeProject = MutableStateFlow<Project?>(null)
    val selectedNode = MutableStateFlow<AgentNode?>(null)

    // UI State
    val isExecuting = MutableStateFlow(false)
    val executionResult = MutableStateFlow<String?>(null)
    val nodeStatuses = MutableStateFlow<Map<String, String>>(emptyMap()) // nodeId -> status
    val isDeploying = MutableStateFlow(false)
    val deployResult = MutableStateFlow<Boolean?>(null)

    init {
        loadProjects()
    }

    fun loadProjects() {
        projects.value = store.loadProjects()
    }

    fun createProject(name: String) {
        val newProj = Project(UUID.randomUUID().toString(), name, emptyList(), emptyList())
        store.saveProject(newProj)
        loadProjects()
        activeProject.value = newProj
    }

    fun openProject(project: Project) {
        activeProject.value = project
    }

    fun addNode(node: AgentNode) {
        val proj = activeProject.value ?: return
        val updated = proj.copy(nodes = proj.nodes + node)
        store.saveProject(updated)
        activeProject.value = updated
    }

    fun updateNodePosition(nodeId: String, dx: Float, dy: Float) {
        val proj = activeProject.value ?: return
        val updatedNodes = proj.nodes.map {
            if (it.id == nodeId) it.copy(x = it.x + dx, y = it.y + dy) else it
        }
        activeProject.value = proj.copy(nodes = updatedNodes)
    }

    fun saveNodeConfig(node: AgentNode) {
        val proj = activeProject.value ?: return
        val updatedNodes = proj.nodes.map { if (it.id == node.id) node else it }
        val updated = proj.copy(nodes = updatedNodes)
        store.saveProject(updated)
        activeProject.value = updated
        selectedNode.value = null
    }

    fun addConnection(fromId: String, toId: String) {
        val proj = activeProject.value ?: return
        val updated = proj.copy(connections = proj.connections + Connection(fromId, toId))
        store.saveProject(updated)
        activeProject.value = updated
    }

    fun executeGraph(prompt: String) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            isExecuting.value = true
            executionResult.value = null
            nodeStatuses.value = emptyMap()
            try {
                val result = GraphEngine.executePipeline(proj, prompt) { nodeId, status ->
                    nodeStatuses.value = nodeStatuses.value + (nodeId to status)
                }
                executionResult.value = result
            } catch (e: Exception) {
                ZelLogger.error(TAG, "executeGraph", "Graph execution failed: ${e.message}", e)
                executionResult.value = "Error: ${e.message}"
            } finally {
                isExecuting.value = false
            }
        }
    }

    fun deployToGitHub(pat: String, repoName: String) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            isDeploying.value = true
            deployResult.value = GitHubExporter.exportProject(pat, repoName, proj)
            isDeploying.value = false
        }
    }
}

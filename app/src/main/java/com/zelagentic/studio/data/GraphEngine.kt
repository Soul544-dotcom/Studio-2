package com.zelagentic.studio.data

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object GraphEngine {
    private const val TAG = "GraphEngine"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    // Executes the pipeline starting from the Senior Agent
    suspend fun executePipeline(
        project: Project,
        userPrompt: String,
        onNodeUpdate: (String, String) -> Unit // nodeId, status (THINKING, DONE, ERROR)
    ): String {
        return withContext(Dispatchers.IO) {
            val senior = project.nodes.firstOrNull { it.isSenior }
            if (senior == null) {
                val message = "No Senior Agent node found in project '${project.name}'"
                ZelLogger.error(TAG, "executePipeline", message)
                throw IllegalStateException(message)
            }

            try {
                onNodeUpdate(senior.id, "THINKING")

                val systemContent = buildSystemContent(project, senior)
                val messages = JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("role", "system")
                        addProperty("content", systemContent)
                    })
                    add(JsonObject().apply {
                        addProperty("role", "user")
                        addProperty("content", userPrompt)
                    })
                }
                val payload = JsonObject().apply {
                    addProperty("model", senior.model)
                    add("messages", messages)
                }

                val request = Request.Builder()
                    .url(senior.baseUrl.trimEnd('/') + "/chat/completions")
                    .addHeader("Authorization", "Bearer ${senior.apiKey}")
                    .addHeader("Content-Type", "application/json")
                    .post(gson.toJson(payload).toRequestBody(JSON_MEDIA))
                    .build()

                val content = client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("LLM HTTP ${response.code}: ${raw.take(300)}")
                    }
                    parseContent(raw)
                }

                onNodeUpdate(senior.id, "DONE")
                content
            } catch (e: Exception) {
                onNodeUpdate(senior.id, "ERROR")
                ZelLogger.error(TAG, "executePipeline", "Senior agent call failed: ${e.message}", e)
                throw e
            }
        }
    }

    // Builds the system message: the Senior's prompt plus a textual description of the graph topology.
    private fun buildSystemContent(project: Project, senior: AgentNode): String {
        return buildString {
            append(senior.systemPrompt)
            append("\n\n[Graph topology for project '")
            append(project.name)
            append("']\n")
            project.nodes.forEach { node ->
                append("- ")
                append(node.title)
                append(" (")
                append(node.nodeType)
                append(if (node.isSenior) ", SENIOR" else ", WORKER")
                append(")\n")
            }
            project.connections.forEach { conn ->
                val from = project.nodes.find { it.id == conn.fromNodeId }?.title ?: conn.fromNodeId
                val to = project.nodes.find { it.id == conn.toNodeId }?.title ?: conn.toNodeId
                append("- wire: ")
                append(from)
                append(" -> ")
                append(to)
                append('\n')
            }
        }
    }

    private fun parseContent(raw: String): String {
        val root = gson.fromJson(raw, JsonObject::class.java)
        val choices = root?.getAsJsonArray("choices")
        if (choices == null || choices.size() == 0) {
            throw IllegalStateException("LLM response has no choices")
        }
        return choices.get(0).asJsonObject
            .getAsJsonObject("message")
            .get("content")
            .asString
    }
}

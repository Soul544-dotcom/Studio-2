package com.zelagentic.studio.data

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object GitHubExporter {
    private const val TAG = "GitHubExporter"
    private const val API = "https://api.github.com"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    suspend fun exportProject(pat: String, repoName: String, project: Project): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                // 1. Create a private repository for the authenticated user.
                val createBody = JsonObject().apply {
                    addProperty("name", repoName)
                    addProperty("private", true)
                }
                val createRequest = baseRequest(pat, "$API/user/repos")
                    .post(gson.toJson(createBody).toRequestBody(JSON_MEDIA))
                    .build()

                val owner = client.newCall(createRequest).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Repo create failed HTTP ${response.code}: ${raw.take(300)}")
                    }
                    val json = gson.fromJson(raw, JsonObject::class.java)
                    json.getAsJsonObject("owner").get("login").asString
                }

                // 2. Push generated backend files.
                val files = buildBackendFiles(project)
                for ((path, content) in files) {
                    putFile(pat, owner, repoName, path, content)
                }
                true
            } catch (e: Exception) {
                ZelLogger.error(TAG, "exportProject", "Export to GitHub failed: ${e.message}", e)
                false
            }
        }
    }

    private fun baseRequest(pat: String, url: String): Request.Builder {
        return Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $pat")
            .addHeader("Accept", "application/vnd.github+json")
            .addHeader("X-GitHub-Api-Version", "2022-11-28")
            .addHeader("User-Agent", "ZelAgenticStudio")
    }

    private fun putFile(pat: String, owner: String, repo: String, path: String, content: String) {
        val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val body = JsonObject().apply {
            addProperty("message", "Add $path via Zel Agentic Studio")
            addProperty("content", encoded)
        }
        val request = baseRequest(pat, "$API/repos/$owner/$repo/contents/$path")
            .put(gson.toJson(body).toRequestBody(JSON_MEDIA))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val raw = response.body?.string().orEmpty()
                throw IllegalStateException("PUT $path failed HTTP ${response.code}: ${raw.take(300)}")
            }
        }
    }

    private fun buildBackendFiles(project: Project): Map<String, String> {
        // API keys are stripped from the exported repo; they must be supplied via environment variables.
        val sanitizedNodes = project.nodes.map { it.copy(apiKey = "") }
        // Single quotes are escaped so the JSON can sit safely inside a Python r'''...''' literal.
        val nodesJson = gson.toJson(sanitizedNodes).replace("'", "\\u0027")

        val mainPy = """
            import json
            import os

            NODES_JSON = r'''$nodesJson'''

            AGENTS = json.loads(NODES_JSON)


            def mask(value):
                if not value:
                    return "<not set>"
                return value[:4] + "****"


            def main():
                print("Zel Agentic Studio - backend configuration")
                print("=" * 48)
                for node in AGENTS:
                    env_name = "ZEL_API_KEY_" + node["id"].replace("-", "_").upper()
                    api_key = os.environ.get(env_name, "")
                    role = "SENIOR" if node.get("isSenior") else "WORKER"
                    print("[" + role + "] " + str(node.get("title")))
                    print("  type:          " + str(node.get("nodeType")))
                    print("  baseUrl:       " + str(node.get("baseUrl")))
                    print("  model:         " + str(node.get("model")))
                    print("  apiKey:        " + mask(api_key) + "  (from " + env_name + ")")
                    print("  systemPrompt:  " + str(node.get("systemPrompt")))
                    print("-" * 48)


            if __name__ == "__main__":
                main()
        """.trimIndent() + "\n"

        val requirementsTxt = "fastapi\nuvicorn\nrequests\n"

        val backendWorkflow = """
            name: Zel Backend

            on:
              push:
              workflow_dispatch:

            jobs:
              run-backend:
                runs-on: ubuntu-latest
                steps:
                  - uses: actions/checkout@v4
                  - uses: actions/setup-python@v5
                    with:
                      python-version: '3.11'
                  - name: Install dependencies
                    run: pip install -r requirements.txt
                  - name: Run backend
                    run: python main.py
        """.trimIndent() + "\n"

        return linkedMapOf(
            "main.py" to mainPy,
            "requirements.txt" to requirementsTxt,
            ".github/workflows/backend.yml" to backendWorkflow
        )
    }
}

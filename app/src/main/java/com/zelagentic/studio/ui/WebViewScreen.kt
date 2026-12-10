package com.zelagentic.studio.ui

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.gson.Gson
import com.zelagentic.studio.data.GraphEngine
import com.zelagentic.studio.data.Project
import com.zelagentic.studio.data.ZelLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Fallback dashboard used when a project has no custom indexHtml.
private val DEFAULT_DASHBOARD_HTML = """
<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <style>
    body { margin: 0; padding: 16px; background: #0A0E1A; color: #E8ECF5; font-family: sans-serif; }
    h2 { color: #00E5A0; margin-top: 0; }
    textarea { width: 100%; box-sizing: border-box; background: #111827; color: #E8ECF5; border: 1px solid #2A3350; border-radius: 10px; padding: 10px; }
    button { margin-top: 10px; padding: 12px 18px; border: 0; border-radius: 12px; background: linear-gradient(90deg, #00E5A0, #7C4DFF); color: #0A0E1A; font-weight: bold; }
    pre { white-space: pre-wrap; background: #111827; border-radius: 12px; padding: 12px; margin-top: 14px; border: 1px solid #1B2440; }
  </style>
</head>
<body>
  <h2>Zel Dashboard</h2>
  <textarea id="prompt" rows="4" placeholder="Ask the Senior agent..."></textarea>
  <button onclick="runAgent()">Execute</button>
  <pre id="output">Ready.</pre>
  <script>
    function runAgent() {
      var p = document.getElementById('prompt').value;
      document.getElementById('output').textContent = 'Running...';
      if (window.AndroidAgent) {
        window.AndroidAgent.execute(p);
      } else {
        document.getElementById('output').textContent = 'Bridge unavailable.';
      }
    }
    window.onAgentNodeUpdate = function (id, status) {};
    window.onAgentResult = function (text) { document.getElementById('output').textContent = text; };
    window.onAgentError = function (text) { document.getElementById('output').textContent = 'Error: ' + text; };
  </script>
</body>
</html>
""".trimIndent()

/**
 * Bridge exposed to the page as window.AndroidAgent.
 * Calls run off the WebView's binder thread; results are posted back onto the main thread.
 */
class AgentBridge(
    private val project: Project,
    private val scope: CoroutineScope,
    private val webView: WebView
) {
    private val gson = Gson()
    private val mainHandler = Handler(Looper.getMainLooper())

    private companion object {
        const val TAG = "AgentBridge"
    }

    @JavascriptInterface
    fun execute(prompt: String) {
        scope.launch {
            try {
                val result = GraphEngine.executePipeline(project, prompt) { nodeId, status ->
                    dispatchToPage("onAgentNodeUpdate", gson.toJson(nodeId), gson.toJson(status))
                }
                dispatchToPage("onAgentResult", gson.toJson(result))
            } catch (e: Exception) {
                ZelLogger.error(TAG, "execute", "Dashboard execution failed: ${e.message}", e)
                dispatchToPage("onAgentError", gson.toJson(e.message ?: "Unknown error"))
            }
        }
    }

    private fun dispatchToPage(functionName: String, vararg jsArgs: String) {
        val script = "window.$functionName && window.$functionName(${jsArgs.joinToString(",")});"
        mainHandler.post {
            webView.evaluateJavascript(script, null)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(project: Project, modifier: Modifier = Modifier.fillMaxSize()) {
    val scope = rememberCoroutineScope()
    val html = if (project.indexHtml.isBlank()) DEFAULT_DASHBOARD_HTML else project.indexHtml

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                addJavascriptInterface(AgentBridge(project, scope, this), "AndroidAgent")
                loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        }
    )
}

package com.zelagentic.studio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelagentic.studio.data.Project
import com.zelagentic.studio.data.ProjectStore
import com.zelagentic.studio.ui.CanvasScreen
import com.zelagentic.studio.ui.CommandCenterScreen
import com.zelagentic.studio.ui.ProjectListScreen
import com.zelagentic.studio.ui.WebViewScreen
import com.zelagentic.studio.ui.ZelBackground
import com.zelagentic.studio.ui.ZelError
import com.zelagentic.studio.ui.ZelEmerald
import com.zelagentic.studio.ui.ZelTextPrimary
import com.zelagentic.studio.ui.ZelTheme
import com.zelagentic.studio.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Screen { PROJECTS, CANVAS, COMMAND }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZelTheme {
                ZelStudioRoot(
                    onOpenDashboard = { projectId ->
                        val intent = Intent(this, WebViewActivity::class.java)
                            .putExtra(WebViewActivity.EXTRA_PROJECT_ID, projectId)
                        startActivity(intent)
                    }
                )
            }
        }
    }
}

@Composable
private fun ZelStudioRoot(onOpenDashboard: (String) -> Unit) {
    val viewModel: MainViewModel = viewModel()
    var screen by rememberSaveable { mutableStateOf(Screen.PROJECTS) }

    BackHandler(enabled = screen != Screen.PROJECTS) {
        screen = if (screen == Screen.COMMAND) Screen.CANVAS else Screen.PROJECTS
    }

    when (screen) {
        Screen.PROJECTS -> ProjectListScreen(
            viewModel = viewModel,
            onOpenProject = { screen = Screen.CANVAS }
        )
        Screen.CANVAS -> CanvasScreen(
            viewModel = viewModel,
            onBack = {
                viewModel.loadProjects()
                screen = Screen.PROJECTS
            },
            onOpenCommandCenter = { screen = Screen.COMMAND }
        )
        Screen.COMMAND -> CommandCenterScreen(
            viewModel = viewModel,
            onBack = { screen = Screen.CANVAS },
            onOpenDashboard = {
                val id = viewModel.activeProject.value?.id
                if (id != null) onOpenDashboard(id)
            }
        )
    }
}

/** Hosts the local HTML runner (project.indexHtml) with the AndroidAgent bridge. */
class WebViewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val projectId = intent.getStringExtra(EXTRA_PROJECT_ID)
        setContent {
            ZelTheme {
                DashboardHost(projectId = projectId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_PROJECT_ID = "com.zelagentic.studio.EXTRA_PROJECT_ID"
    }
}

@Composable
private fun DashboardHost(projectId: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    var loaded by remember { mutableStateOf(false) }
    var project by remember { mutableStateOf<Project?>(null) }

    LaunchedEffect(projectId) {
        project = if (projectId == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ProjectStore(context.applicationContext).loadProjects().firstOrNull { it.id == projectId }
            }
        }
        loaded = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZelBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Close dashboard",
                    tint = ZelTextPrimary
                )
            }
            Text(
                text = project?.name ?: "Dashboard",
                color = ZelTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        val current = project
        when {
            !loaded -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ZelEmerald)
            }
            current == null -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "Project not found", color = ZelError)
            }
            else -> WebViewScreen(
                project = current,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }
}

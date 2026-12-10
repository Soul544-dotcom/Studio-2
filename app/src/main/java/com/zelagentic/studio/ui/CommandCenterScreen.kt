package com.zelagentic.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.ZelLogger
import com.zelagentic.studio.viewmodel.MainViewModel

private data class ChatMessage(val fromUser: Boolean, val text: String)

@Composable
fun CommandCenterScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenDashboard: () -> Unit
) {
    val project by viewModel.activeProject.collectAsState()
    val executionResult by viewModel.executionResult.collectAsState()
    val isExecuting by viewModel.isExecuting.collectAsState()
    val nodeStatuses by viewModel.nodeStatuses.collectAsState()
    val isDeploying by viewModel.isDeploying.collectAsState()
    val deployResult by viewModel.deployResult.collectAsState()
    val logEntries by ZelLogger.entries.collectAsState()

    var prompt by remember { mutableStateOf("") }
    var showDeployDialog by remember { mutableStateOf(false) }
    var pat by remember { mutableStateOf("") }
    var repoName by remember { mutableStateOf("") }
    var showLogs by remember { mutableStateOf(true) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val listState = rememberLazyListState()

    // Append the Senior agent's answer to the chat whenever a new result lands.
    LaunchedEffect(executionResult) {
        val result = executionResult
        if (result != null) {
            messages.add(ChatMessage(fromUser = false, text = result))
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun submit() {
        val text = prompt.trim()
        if (text.isEmpty()) return
        messages.add(ChatMessage(fromUser = true, text = text))
        prompt = ""
        if (project == null) {
            messages.add(ChatMessage(fromUser = false, text = "No active project. Open a project first."))
            return
        }
        viewModel.executeGraph(text)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZelBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back to canvas",
                    tint = ZelTextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel("Command center")
                Text(
                    text = project?.name ?: "No project",
                    color = ZelTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GlowButton(
                    text = "Dashboard",
                    onClick = onOpenDashboard,
                    accent = ZelEmerald,
                    enabled = project != null
                )
                GlowButton(
                    text = "Deploy",
                    onClick = {
                        viewModel.deployResult.value = null
                        showDeployDialog = true
                    },
                    accent = ZelPurple,
                    enabled = project != null && !isDeploying
                )
            }
        }

        // Agent status board
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionLabel("Agents")
            val nodes = project?.nodes.orEmpty()
            if (nodes.isEmpty()) {
                Text(
                    text = "No agents yet. Add nodes on the canvas.",
                    color = ZelTextSecondary,
                    fontSize = 12.sp
                )
            }
            nodes.forEach { node ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = (if (node.isSenior) "\u2605 " else "") + node.title,
                        color = ZelTextPrimary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = nodeStatuses[node.id] ?: "IDLE",
                        color = when (nodeStatuses[node.id]) {
                            "DONE" -> ZelEmerald
                            "THINKING" -> ZelPurple
                            "ERROR" -> ZelError
                            else -> ZelTextSecondary
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Chat transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { message ->
                ChatBubble(message)
            }
        }

        // Live log panel
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionLabel("Logs (${logEntries.size})")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showLogs = !showLogs }) {
                    Text(if (showLogs) "Hide" else "Show", color = ZelEmerald)
                }
                TextButton(onClick = { ZelLogger.clear() }) {
                    Text("Clear", color = ZelTextSecondary)
                }
            }
        }
        if (showLogs) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(Color(0xFF060912), RoundedCornerShape(12.dp))
                    .border(1.dp, ZelOutline, RoundedCornerShape(12.dp))
                    .padding(8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (logEntries.isEmpty()) {
                    Text(text = "No log entries.", color = ZelTextSecondary, fontSize = 11.sp)
                }
                logEntries.takeLast(60).forEach { entry ->
                    Text(
                        text = "[${entry.level}] ${entry.tag}.${entry.method}: ${entry.message}",
                        color = when (entry.level) {
                            "E" -> ZelError
                            "W" -> ZelWarning
                            else -> ZelTextSecondary
                        },
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Prompt input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PremiumTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = "Prompt for the Senior agent",
                modifier = Modifier.weight(1f),
                singleLine = false,
                minLines = 1
            )
            GlowButton(
                text = if (isExecuting) "Running" else "Execute",
                onClick = { submit() },
                enabled = !isExecuting && prompt.isNotBlank() && project != null
            )
        }
    }

    if (showDeployDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeploying) showDeployDialog = false },
            containerColor = ZelSurface,
            titleContentColor = ZelTextPrimary,
            textContentColor = ZelTextSecondary,
            title = { Text("Deploy to GitHub") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Creates a private repo with a Python backend (main.py, requirements.txt, workflow). API keys are not exported.",
                        fontSize = 12.sp
                    )
                    PremiumTextField(
                        value = pat,
                        onValueChange = { pat = it },
                        label = "GitHub personal access token",
                        isPassword = true
                    )
                    PremiumTextField(
                        value = repoName,
                        onValueChange = { repoName = it },
                        label = "Repository name"
                    )
                    if (isDeploying) {
                        CircularProgressIndicator(color = ZelEmerald)
                    }
                    deployResult?.let { ok ->
                        Text(
                            text = if (ok) "Deployed successfully." else "Deploy failed. Check the logs.",
                            color = if (ok) ZelEmerald else ZelError,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeploying && pat.isNotBlank() && repoName.isNotBlank(),
                    onClick = { viewModel.deployToGitHub(pat.trim(), repoName.trim()) }
                ) {
                    Text("Deploy", color = ZelEmerald)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeploying,
                    onClick = { showDeployDialog = false }
                ) {
                    Text("Close", color = ZelTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.fromUser
    val bubbleShape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(
                    if (isUser) ZelPurple.copy(alpha = 0.25f) else ZelSurfaceVariant,
                    bubbleShape
                )
                .border(
                    1.dp,
                    if (isUser) ZelPurple else ZelEmerald.copy(alpha = 0.4f),
                    bubbleShape
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isUser) "YOU" else "SENIOR AGENT",
                color = if (isUser) ZelPurple else ZelEmerald,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = message.text,
                color = ZelTextPrimary,
                fontSize = 14.sp
            )
        }
    }
}

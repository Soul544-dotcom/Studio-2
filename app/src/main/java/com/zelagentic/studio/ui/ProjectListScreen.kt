package com.zelagentic.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.viewmodel.MainViewModel

@Composable
fun ProjectListScreen(viewModel: MainViewModel, onOpenProject: () -> Unit) {
    val projects by viewModel.projects.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZelBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionLabel("Zel Agentic Studio")
            Text(
                text = "Your projects",
                color = ZelTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp
            )
        }

        GlowButton(
            text = "+ New project",
            onClick = {
                newName = ""
                showCreate = true
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (projects.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No projects yet. Create one to start building an agent graph.",
                    color = ZelTextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(projects, key = { it.id }) { project ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.openProject(project)
                            onOpenProject()
                        },
                    accent = ZelPurple
                ) {
                    Text(
                        text = project.name,
                        color = ZelTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.nodes.size} nodes \u00B7 ${project.connections.size} wires",
                        color = ZelTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = ZelSurface,
            titleContentColor = ZelTextPrimary,
            title = { Text("New project") },
            text = {
                PremiumTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "Project name"
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        viewModel.createProject(newName.trim())
                        showCreate = false
                        onOpenProject()
                    }
                ) {
                    Text("Create", color = ZelEmerald)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) {
                    Text("Cancel", color = ZelTextSecondary)
                }
            }
        )
    }
}

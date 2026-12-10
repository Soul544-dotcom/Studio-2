package com.zelagentic.studio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.AgentNode
import com.zelagentic.studio.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentConfigSheet(viewModel: MainViewModel, node: AgentNode, onDismiss: () -> Unit) {
    var draft by remember(node.id) { mutableStateOf(node) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ZelSurface,
        contentColor = ZelTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionLabel("Agent configuration")

            PremiumTextField(
                value = draft.title,
                onValueChange = { draft = draft.copy(title = it) },
                label = "Title"
            )

            SectionLabel("Role")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AGENT", "TOOL", "INPUT").forEach { type ->
                    FilterChip(
                        selected = draft.nodeType == type,
                        onClick = { draft = draft.copy(nodeType = type) },
                        label = { Text(type) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Senior agent",
                        color = ZelTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Entry point that synthesizes the graph",
                        color = ZelTextSecondary,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = draft.isSenior,
                    onCheckedChange = { draft = draft.copy(isSenior = it) }
                )
            }

            SectionLabel("Connection")
            PremiumTextField(
                value = draft.baseUrl,
                onValueChange = { draft = draft.copy(baseUrl = it) },
                label = "Base URL"
            )
            PremiumTextField(
                value = draft.apiKey,
                onValueChange = { draft = draft.copy(apiKey = it) },
                label = "API key",
                isPassword = true
            )
            PremiumTextField(
                value = draft.model,
                onValueChange = { draft = draft.copy(model = it) },
                label = "Model"
            )

            SectionLabel("System prompt")
            PremiumTextField(
                value = draft.systemPrompt,
                onValueChange = { draft = draft.copy(systemPrompt = it) },
                label = "System prompt",
                singleLine = false,
                minLines = 4
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowButton(
                    text = "Save",
                    onClick = {
                        val proj = viewModel.activeProject.value
                        val latest = proj?.nodes?.find { it.id == node.id } ?: node
                        if (draft.isSenior) {
                            // Only one Senior entry point is allowed; demote the others first.
                            proj?.nodes
                                ?.filter { it.isSenior && it.id != draft.id }
                                ?.forEach { other -> viewModel.saveNodeConfig(other.copy(isSenior = false)) }
                        }
                        // Preserve the latest canvas position; only config fields come from the draft.
                        viewModel.saveNodeConfig(draft.copy(x = latest.x, y = latest.y))
                    },
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = ZelTextSecondary)
                }
            }
        }
    }
}

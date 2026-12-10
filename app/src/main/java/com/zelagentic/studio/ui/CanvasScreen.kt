package com.zelagentic.studio.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.align
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.AgentNode
import com.zelagentic.studio.viewmodel.MainViewModel
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

internal val NODE_WIDTH: Dp = 180.dp
internal val NODE_HEIGHT: Dp = 96.dp

private const val MIN_SCALE = 0.4f
private const val MAX_SCALE = 2.5f

@Composable
fun CanvasScreen(viewModel: MainViewModel, onBack: () -> Unit, onOpenCommandCenter: () -> Unit) {
    val project by viewModel.activeProject.collectAsState()
    val selectedNode by viewModel.selectedNode.collectAsState()
    val nodeStatuses by viewModel.nodeStatuses.collectAsState()
    val density = LocalDensity.current

    // Viewport transform: screen = world * scale + offset (in px).
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var wireMode by remember { mutableStateOf(false) }
    var pendingFromId by remember { mutableStateOf<String?>(null) }

    val nodeWidthPx = with(density) { NODE_WIDTH.toPx() }
    val nodeHeightPx = with(density) { NODE_HEIGHT.toPx() }

    val currentProject = project
    val nodes = currentProject?.nodes.orEmpty()

    fun handleNodeTap(node: AgentNode) {
        if (!wireMode) {
            viewModel.selectedNode.value = node
            return
        }
        val source = pendingFromId
        if (source == null) {
            pendingFromId = node.id
            return
        }
        if (source != node.id) {
            val exists = currentProject?.connections?.any {
                it.fromNodeId == source && it.toNodeId == node.id
            } ?: false
            if (!exists) {
                viewModel.addConnection(source, node.id)
            }
        }
        pendingFromId = null
    }

    fun addNewNode() {
        val proj = currentProject ?: return
        val hasSenior = proj.nodes.any { it.isSenior }
        val index = proj.nodes.size + 1
        val node = AgentNode(
            id = UUID.randomUUID().toString(),
            title = if (hasSenior) "Worker $index" else "Senior Agent",
            nodeType = if (hasSenior) "TOOL" else "AGENT",
            x = (-offset.x + 80f) / scale + index * 16f,
            y = (-offset.y + 160f) / scale + index * 16f,
            isSenior = !hasSenior
        )
        viewModel.addNode(node)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0E1A))
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val oldScale = scale
                    val newScale = (oldScale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                    val ratio = newScale / oldScale
                    // Keep the point under the fingers stationary while zooming, then apply pan.
                    offset = centroid - (centroid - offset) * ratio + pan
                    scale = newScale
                }
            }
    ) {
        // Wires (rendered beneath nodes). Endpoints are at node right-edge -> left-edge, vertical centre.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = scale
            val o = offset
            val halfHeight = nodeHeightPx * s / 2f
            currentProject?.connections?.forEach { conn ->
                val from = nodes.find { it.id == conn.fromNodeId }
                val to = nodes.find { it.id == conn.toNodeId }
                if (from != null && to != null) {
                    val start = Offset(
                        from.x * s + o.x + nodeWidthPx * s,
                        from.y * s + o.y + halfHeight
                    )
                    val end = Offset(
                        to.x * s + o.x,
                        to.y * s + o.y + halfHeight
                    )
                    val path = buildWirePath(start, end)
                    // Outer glow, then bright core.
                    drawPath(
                        path,
                        color = Color(0xFF00E5A0).copy(alpha = 0.18f),
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path,
                        color = Color(0xFF00E5A0),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Nodes
        nodes.forEach { node ->
            val status = nodeStatuses[node.id] ?: "IDLE"
            val displayStatus = if (pendingFromId == node.id) "LINK" else status
            val screenX = node.x * scale + offset.x
            val screenY = node.y * scale + offset.y
            Box(
                modifier = Modifier
                    .offset { IntOffset(screenX.roundToInt(), screenY.roundToInt()) }
                    .size(width = NODE_WIDTH * scale, height = NODE_HEIGHT * scale)
                    .pointerInput(node.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            // dragAmount is in screen px; convert to world units.
                            viewModel.updateNodePosition(node.id, dragAmount.x / scale, dragAmount.y / scale)
                        }
                    }
                    .clickable { handleNodeTap(node) }
            ) {
                NodeCard(
                    node = node,
                    status = displayStatus,
                    modifier = Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                )
            }
        }

        // Top bar
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ZelTextPrimary
                )
            }
            Text(
                text = currentProject?.name ?: "Canvas",
                color = ZelTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            GlowButton(
                text = "Command",
                onClick = onOpenCommandCenter,
                accent = ZelPurple
            )
        }

        // Bottom toolbar
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (wireMode) {
                Text(
                    text = if (pendingFromId == null) "Wire mode: tap a source node" else "Wire mode: now tap the target node",
                    color = ZelTextSecondary,
                    fontSize = 12.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlowButton(
                    text = if (wireMode) "Wiring: ON" else "Wire",
                    onClick = {
                        wireMode = !wireMode
                        pendingFromId = null
                    },
                    accent = if (wireMode) ZelPurple else ZelEmerald
                )
                GlowButton(
                    text = "+ Node",
                    onClick = { addNewNode() },
                    accent = ZelPurple,
                    enabled = currentProject != null
                )
            }
        }
    }

    selectedNode?.let { node ->
        AgentConfigSheet(
            viewModel = viewModel,
            node = node,
            onDismiss = { viewModel.selectedNode.value = null }
        )
    }
}

// Cubic Bezier wire with horizontal tangents; handle length scales with horizontal distance.
private fun buildWirePath(start: Offset, end: Offset): Path {
    val handle = maxOf(60f, abs(end.x - start.x) * 0.5f)
    return Path().apply {
        moveTo(start.x, start.y)
        cubicTo(
            start.x + handle, start.y,
            end.x - handle, end.y,
            end.x, end.y
        )
    }
}

@Composable
fun NodeCard(node: AgentNode, status: String, modifier: Modifier = Modifier) {
    val accent = if (node.isSenior) ZelEmerald else ZelPurple
    val transition = rememberInfiniteTransition(label = "node-glow")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "node-pulse"
    )
    val borderAlpha = when (status) {
        "THINKING" -> pulse
        "ERROR" -> 1f
        "DONE" -> 0.9f
        else -> 0.55f
    }
    val borderColor = if (status == "ERROR") ZelError else accent
    val statusColor = when (status) {
        "ERROR" -> ZelError
        "DONE" -> ZelEmerald
        "THINKING" -> ZelPurple
        "LINK" -> ZelWarning
        else -> ZelTextSecondary
    }
    val shape = RoundedCornerShape(18.dp)

    Box(modifier = modifier.size(width = NODE_WIDTH, height = NODE_HEIGHT)) {
        // Contact shadow plate gives the card a lifted, 3D feel.
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 6.dp)
                .background(Color.Black.copy(alpha = 0.5f), shape)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .shadow(elevation = 12.dp, shape = shape, ambientColor = accent, spotColor = accent)
                .clip(shape)
                .background(Brush.linearGradient(listOf(Color(0xFF1F2A4D), Color(0xFF0C1224))))
                .border(BorderStroke(2.dp, borderColor.copy(alpha = borderAlpha)), shape)
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(accent, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = node.title,
                        color = ZelTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = node.nodeType + " \u00B7 " + (if (node.isSenior) "SENIOR" else "WORKER"),
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = node.model,
                    color = ZelTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = status,
                    color = statusColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

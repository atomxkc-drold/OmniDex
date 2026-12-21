package com.omnidex.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.security.MeshGraphEngine
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.EmptyState
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.motion.animatedProgress
import com.omnidex.app.ui.motion.tactileClickable
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.rowShape
import kotlin.math.hypot

@Composable
fun MeshScreen(
    entries: List<VaultEntry>,
    onBack: () -> Unit,
    onEntryClick: (Long) -> Unit
) {
    val colors = OmniDexTheme.colors
    val graph = remember(entries) { MeshGraphEngine.buildGraph(entries) }
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(0.65f, 2.4f)
        offset += panChange
    }
    val reveal = animatedProgress(1f, 900)
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        color = colors.textPrimary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium
    )
    val nodesById = remember(graph) { graph.nodes.associateBy { it.entry.id } }

    AppBackground(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Credential Mesh",
                        color = colors.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${graph.nodes.size} nodes · ${graph.edges.size} links",
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                RoundIconButton(
                    icon = Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Reset view",
                    onClick = {
                        scale = 1f
                        offset = Offset.Zero
                    },
                    tint = colors.accent,
                    background = colors.accentSoft
                )
            }
            Text(
                "Pinch to zoom · drag to pan · tap a node to open it",
                color = colors.textTertiary,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 8.dp)
            )
            if (graph.nodes.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.AccountTree,
                    title = "No mesh yet",
                    text = "Links appear when credentials share an app, category or a derived-token parent."
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(rowShape(OmniDexTheme.settings.cornerScale))
                        .background(colors.row.copy(alpha = 0.45f))
                        .transformable(transformState)
                        .pointerInput(graph, scale, offset) {
                            detectTapGestures { tap ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val hitRadius = 30.dp.toPx()
                                val graphFactor = (minOf(size.width, size.height) * 0.30f / 200f)
                                    .coerceAtLeast(0.8f)
                                val nearest = graph.nodes
                                    .map { node ->
                                        val point = center + Offset(
                                            node.x * graphFactor * scale,
                                            node.y * graphFactor * scale
                                        ) + offset
                                        node to hypot((tap.x - point.x).toDouble(), (tap.y - point.y).toDouble())
                                    }
                                    .filter { it.second < hitRadius }
                                    .minByOrNull { it.second }
                                nearest?.let { onEntryClick(it.first.entry.id) }
                            }
                        }
                ) {
                    val labelLayouts = remember(graph, labelStyle, textMeasurer) {
                        graph.nodes.associate { node ->
                            val label = node.entry.title.ifBlank { "Untitled" }.let {
                                if (it.length > 18) it.take(17) + "…" else it
                            }
                            node.entry.id to textMeasurer.measure(label, labelStyle)
                        }
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        // The engine lays nodes on a 200 px circle; expand it to
                        // fill the available canvas on any screen density.
                        val graphFactor = (minOf(size.width, size.height) * 0.30f / 200f)
                            .coerceAtLeast(0.8f)
                        fun position(x: Float, y: Float) =
                            Offset(
                                centerX + x * graphFactor * scale + offset.x,
                                centerY + y * graphFactor * scale + offset.y
                            )

                        graph.edges.forEach { edge ->
                            val from = nodesById[edge.fromId] ?: return@forEach
                            val to = nodesById[edge.toId] ?: return@forEach
                            val start = position(from.x, from.y)
                            val end = position(to.x, to.y)
                            val animatedEnd = Offset(
                                start.x + (end.x - start.x) * reveal,
                                start.y + (end.y - start.y) * reveal
                            )
                            drawLine(
                                color = colors.accent.copy(alpha = (0.10f + edge.weight / 24f).coerceAtMost(0.5f)),
                                start = start,
                                end = animatedEnd,
                                strokeWidth = (1.2f + edge.weight / 4f) * scale.coerceAtLeast(0.8f)
                            )
                        }
                        graph.nodes.forEach { node ->
                            val point = position(node.x, node.y)
                            val nodeColor = when {
                                node.degree == 0 -> colors.textSecondary
                                node.degree <= 2 -> colors.accent
                                else -> colors.warning
                            }
                            val radius = (9f + node.degree * 1.8f) * scale.coerceAtLeast(0.7f) * reveal
                            drawCircle(
                                color = nodeColor.copy(alpha = 0.22f),
                                radius = radius * 2.1f,
                                center = point
                            )
                            drawCircle(
                                color = nodeColor,
                                radius = radius,
                                center = point
                            )
                            drawCircle(
                                color = colors.canvas,
                                radius = radius * 0.32f,
                                center = point
                            )
                            val layout = labelLayouts[node.entry.id] ?: return@forEach
                            val labelWidth = layout.size.width.toFloat()
                            val labelHeight = layout.size.height.toFloat()
                            val labelTop = (point.y + radius + 5.dp.toPx())
                                .coerceIn(4.dp.toPx(), (size.height - labelHeight - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                            val labelLeft = (point.x - labelWidth / 2f - 6.dp.toPx())
                                .coerceIn(4.dp.toPx(), size.width - labelWidth - 8.dp.toPx())
                            drawRoundRect(
                                color = colors.canvas.copy(alpha = 0.82f * reveal),
                                topLeft = Offset(labelLeft, labelTop),
                                size = Size(labelWidth + 12.dp.toPx(), labelHeight + 2.dp.toPx()),
                                cornerRadius = CornerRadius(labelHeight / 2f, labelHeight / 2f)
                            )
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(labelLeft + 6.dp.toPx(), labelTop + 1.dp.toPx()),
                                alpha = reveal
                            )
                        }
                    }
                    MeshLegend(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MeshLegend(modifier: Modifier = Modifier) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.glassTop.copy(alpha = 0.9f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(colors.textSecondary, "isolated")
        LegendDot(colors.accent, "linked")
        LegendDot(colors.warning, "hub")
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, color = OmniDexTheme.colors.textSecondary, fontSize = 9.sp)
    }
}

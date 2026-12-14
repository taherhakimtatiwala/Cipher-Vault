package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VaultTheme
import kotlin.math.sqrt

@Composable
fun PatternLockView(
    modifier: Modifier = Modifier,
    selectedNodes: List<Int>,
    onPatternChange: (List<Int>) -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    enabled: Boolean = true,
    isError: Boolean = false,
    accentColor: Color = VaultTheme.colors.primaryAccent
) {
    val colors = VaultTheme.colors
    var currentTouchPosition by remember { mutableStateOf<Offset?>(null) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val paddingPx = with(density) { 32.dp.toPx() }
    val dotRadiusPx = with(density) { 6.dp.toPx() }
    val ringRadiusPx = with(density) { 20.dp.toPx() }
    val lineWidthPx = with(density) { 5.dp.toPx() }

    val activeColor = if (isError) colors.rose else accentColor
    val idleRingColor = colors.outline
    val idleDotColor = colors.textMuted

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, if (isError) colors.rose.copy(alpha = 0.6f) else colors.outline, RoundedCornerShape(16.dp))
            .padding(8.dp)
            .testTag("pattern_lock_view")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled, isError) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val width = size.width
                        val height = size.height

                        val availableW = width - 2 * paddingPx
                        val availableH = height - 2 * paddingPx
                        val stepX = availableW / 2f
                        val stepY = availableH / 2f
                        val hitRadius = minOf(stepX, stepY) * 0.45f

                        fun getNodePosition(index: Int): Offset {
                            val col = index % 3
                            val row = index / 3
                            return Offset(
                                x = paddingPx + col * stepX,
                                y = paddingPx + row * stepY
                            )
                        }

                        fun findHitNode(pos: Offset): Int? {
                            for (i in 0..8) {
                                val nodePos = getNodePosition(i)
                                val dist = sqrt((pos.x - nodePos.x) * (pos.x - nodePos.x) + (pos.y - nodePos.y) * (pos.y - nodePos.y))
                                if (dist <= hitRadius) {
                                    return i
                                }
                            }
                            return null
                        }

                        fun getIntermediate(from: Int?, to: Int): Int? {
                            if (from == null) return null
                            return when {
                                (from == 0 && to == 2) || (from == 2 && to == 0) -> 1
                                (from == 3 && to == 5) || (from == 5 && to == 3) -> 4
                                (from == 6 && to == 8) || (from == 8 && to == 6) -> 7
                                (from == 0 && to == 6) || (from == 6 && to == 0) -> 3
                                (from == 1 && to == 7) || (from == 7 && to == 1) -> 4
                                (from == 2 && to == 8) || (from == 8 && to == 2) -> 5
                                (from == 0 && to == 8) || (from == 8 && to == 0) -> 4
                                (from == 2 && to == 6) || (from == 6 && to == 2) -> 4
                                else -> null
                            }
                        }

                        val patternList = mutableListOf<Int>()
                        val startNode = findHitNode(down.position)
                        if (startNode != null) {
                            patternList.add(startNode)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPatternChange(patternList.toList())
                        }
                        currentTouchPosition = down.position

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                break
                            }
                            change.consume()
                            currentTouchPosition = change.position

                            val hit = findHitNode(change.position)
                            if (hit != null && hit !in patternList) {
                                val intermediate = getIntermediate(patternList.lastOrNull(), hit)
                                if (intermediate != null && intermediate !in patternList) {
                                    patternList.add(intermediate)
                                }
                                patternList.add(hit)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPatternChange(patternList.toList())
                            }
                        }

                        currentTouchPosition = null
                        if (patternList.isNotEmpty()) {
                            onPatternComplete(patternList.toList())
                        }
                    }
                }
        ) {
            val width = size.width
            val height = size.height

            val availableW = width - 2 * paddingPx
            val availableH = height - 2 * paddingPx
            val stepX = availableW / 2f
            val stepY = availableH / 2f

            fun getNodePosition(index: Int): Offset {
                val col = index % 3
                val row = index / 3
                return Offset(
                    x = paddingPx + col * stepX,
                    y = paddingPx + row * stepY
                )
            }

            // 1. Draw connected pattern lines
            if (selectedNodes.isNotEmpty()) {
                for (i in 0 until selectedNodes.size - 1) {
                    val p1 = getNodePosition(selectedNodes[i])
                    val p2 = getNodePosition(selectedNodes[i + 1])
                    drawLine(
                        color = activeColor,
                        start = p1,
                        end = p2,
                        strokeWidth = lineWidthPx,
                        cap = StrokeCap.Round
                    )
                }

                // Line to active finger position
                currentTouchPosition?.let { touchPos ->
                    val lastPoint = getNodePosition(selectedNodes.last())
                    drawLine(
                        color = activeColor.copy(alpha = 0.7f),
                        start = lastPoint,
                        end = touchPos,
                        strokeWidth = lineWidthPx * 0.8f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 2. Draw 9 nodes
            for (i in 0..8) {
                val nodePos = getNodePosition(i)
                val isSelected = i in selectedNodes
                if (isSelected) {
                    drawCircle(
                        color = activeColor.copy(alpha = 0.25f),
                        radius = ringRadiusPx,
                        center = nodePos
                    )
                    drawCircle(
                        color = activeColor,
                        radius = ringRadiusPx,
                        center = nodePos,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = activeColor,
                        radius = dotRadiusPx * 1.5f,
                        center = nodePos
                    )
                } else {
                    drawCircle(
                        color = idleRingColor,
                        radius = ringRadiusPx,
                        center = nodePos,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = idleDotColor,
                        radius = dotRadiusPx,
                        center = nodePos
                    )
                }
            }
        }
    }
}

package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val FAB_PREFS_NAME = "daynote_fab_prefs"
private const val KEY_FAB_NORM_X = "add_entry_norm_x"
private const val KEY_FAB_NORM_Y = "add_entry_norm_y"

internal fun computeAnchorOffsetFromNormalized(
    normX: Float,
    normY: Float,
    containerSize: IntSize,
    fabSize: IntSize,
    marginPx: Float
): Offset {
    if (containerSize.width <= 0 || containerSize.height <= 0 || fabSize.width <= 0 || fabSize.height <= 0) {
        return Offset.Zero
    }
    val minOffsetX = -(containerSize.width - fabSize.width - 2f * marginPx).coerceAtLeast(0f)
    val minOffsetY = -(containerSize.height - fabSize.height - 2f * marginPx).coerceAtLeast(0f)
    val clampedX = normX.coerceIn(0f, 1f)
    val clampedY = normY.coerceIn(0f, 1f)
    return Offset(
        x = (1f - clampedX) * minOffsetX,
        y = (1f - clampedY) * minOffsetY
    )
}

internal fun applyDragDeltaToNormalized(
    currentNormX: Float,
    currentNormY: Float,
    deltaX: Float,
    deltaY: Float,
    containerSize: IntSize,
    fabSize: IntSize,
    marginPx: Float
): Offset {
    val spanX = (containerSize.width - fabSize.width - 2f * marginPx).coerceAtLeast(0f)
    val spanY = (containerSize.height - fabSize.height - 2f * marginPx).coerceAtLeast(0f)
    val nextNormX = if (spanX > 0f) (currentNormX + deltaX / spanX).coerceIn(0f, 1f) else 1f
    val nextNormY = if (spanY > 0f) (currentNormY + deltaY / spanY).coerceIn(0f, 1f) else 1f
    return Offset(nextNormX, nextNormY)
}

@Composable
fun MovableAddEntryFabOverlay(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val marginDp = 16.dp
    val marginPx = with(density) { marginDp.toPx() }

    val initialPosition = remember(context) {
        val prefs = context.getSharedPreferences(FAB_PREFS_NAME, Context.MODE_PRIVATE)
        Offset(
            x = prefs.getFloat(KEY_FAB_NORM_X, 1f).coerceIn(0f, 1f),
            y = prefs.getFloat(KEY_FAB_NORM_Y, 1f).coerceIn(0f, 1f)
        )
    }

    var normX by remember { mutableFloatStateOf(initialPosition.x) }
    var normY by remember { mutableFloatStateOf(initialPosition.y) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var fabSize by remember { mutableStateOf(IntSize.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.06f
            isPressed -> 0.95f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "movable_fab_scale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    val currentOnClick by rememberUpdatedState(onClick)
    val currentContainerSize by rememberUpdatedState(containerSize)
    val currentFabSize by rememberUpdatedState(fabSize)
    val currentMarginPx by rememberUpdatedState(marginPx)

    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.BottomEnd
    ) {
        val anchorOffset = computeAnchorOffsetFromNormalized(
            normX = normX,
            normY = normY,
            containerSize = containerSize,
            fabSize = fabSize,
            marginPx = marginPx
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = if (isDragging) 14.dp else 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
            modifier = Modifier
                .padding(marginDp)
                .offset {
                    IntOffset(
                        x = anchorOffset.x.roundToInt(),
                        y = anchorOffset.y.roundToInt()
                    )
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .onSizeChanged { fabSize = it }
                .indication(interactionSource, ripple())
                .semantics {
                    role = Role.Button
                    contentDescription = "Add Entry. Drag to move button."
                    onClick(label = "Add Entry") {
                        currentOnClick()
                        true
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val press = PressInteraction.Press(down.position)
                        isPressed = true
                        interactionSource.tryEmit(press)
                        var dragStarted = false
                        val dragChange = awaitTouchSlopOrCancellation(down.id) { change, over ->
                            dragStarted = true
                            change.consume()
                            interactionSource.tryEmit(PressInteraction.Cancel(press))
                            isPressed = false
                            isDragging = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val next = applyDragDeltaToNormalized(
                                currentNormX = normX,
                                currentNormY = normY,
                                deltaX = over.x,
                                deltaY = over.y,
                                containerSize = currentContainerSize,
                                fabSize = currentFabSize,
                                marginPx = currentMarginPx
                            )
                            normX = next.x
                            normY = next.y
                        }
                        if (dragStarted && dragChange != null) {
                            try {
                                drag(dragChange.id) { change ->
                                    val delta = change.positionChange()
                                    if (delta != Offset.Zero) {
                                        val next = applyDragDeltaToNormalized(
                                            currentNormX = normX,
                                            currentNormY = normY,
                                            deltaX = delta.x,
                                            deltaY = delta.y,
                                            containerSize = currentContainerSize,
                                            fabSize = currentFabSize,
                                            marginPx = currentMarginPx
                                        )
                                        normX = next.x
                                        normY = next.y
                                    }
                                    change.consume()
                                }
                            } finally {
                                isDragging = false
                                isPressed = false
                                context.getSharedPreferences(FAB_PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putFloat(KEY_FAB_NORM_X, normX)
                                    .putFloat(KEY_FAB_NORM_Y, normY)
                                    .apply()
                            }
                        } else {
                            isPressed = false
                            val upChange = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (upChange != null && upChange.changedToUp()) {
                                upChange.consume()
                                interactionSource.tryEmit(PressInteraction.Release(press))
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnClick()
                            } else {
                                interactionSource.tryEmit(PressInteraction.Cancel(press))
                            }
                        }
                    }
                }
                .testTag("fab_add_entry")
        ) {
            Row(
                modifier = Modifier
                    .background(gradientBrush)
                    .defaultMinSize(minHeight = 56.dp)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DragIndicator,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f),
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Add Entry",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

package dev.pyktstudio.ui.gestures

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import java.awt.Cursor
import kotlin.math.abs

/**
 * 水平滑動切換主要介面（編輯 / 終端 / 設定）
 */
fun Modifier.ideSwipeNavigation(
    enabled: Boolean,
    thresholdPx: Float = 72f,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
): Modifier {
    if (!enabled) return this
    return this.pointerInput(enabled, thresholdPx) {
        var accumulatedDx = 0f
        detectHorizontalDragGestures(
            onDragStart = { accumulatedDx = 0f },
            onDragCancel = { accumulatedDx = 0f },
            onHorizontalDrag = { _, dragAmount -> accumulatedDx += dragAmount },
            onDragEnd = {
                if (abs(accumulatedDx) >= thresholdPx) {
                    if (accumulatedDx < 0f) onSwipeLeft() else onSwipeRight()
                }
                accumulatedDx = 0f
            }
        )
    }
}

/**
 * 子頁面左緣右滑返回手勢（例如從設定子選項返回設定首頁）
 */
fun Modifier.ideEdgeSwipeBack(
    enabled: Boolean,
    edgeWidthPx: Float = 64f,
    thresholdPx: Float = 56f,
    onBack: () -> Unit
): Modifier {
    if (!enabled) return this
    return this.pointerInput(enabled, edgeWidthPx, thresholdPx) {
        var allowSwipe = false
        var accumulatedDx = 0f
        detectHorizontalDragGestures(
            onDragStart = { offset ->
                allowSwipe = offset.x <= edgeWidthPx
                accumulatedDx = 0f
            },
            onDragCancel = {
                allowSwipe = false
                accumulatedDx = 0f
            },
            onHorizontalDrag = { _, dragAmount ->
                if (allowSwipe) accumulatedDx += dragAmount
            },
            onDragEnd = {
                if (allowSwipe && accumulatedDx >= thresholdPx) {
                    onBack()
                }
                allowSwipe = false
                accumulatedDx = 0f
            }
        )
    }
}

/**
 * 水平拖曳調整分割面板寬度（左側檔案欄）
 */
fun Modifier.ideHorizontalResize(
    onDeltaDp: (Float) -> Unit
): Modifier = this
    .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR)))
    .pointerInput(Unit) {
        detectDragGestures { change, dragAmount ->
            change.consume()
            onDeltaDp(dragAmount.x / density)
        }
    }

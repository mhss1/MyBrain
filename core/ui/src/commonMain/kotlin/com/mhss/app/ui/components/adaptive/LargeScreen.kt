package com.mhss.app.ui.components.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

@Composable
fun isLargeScreen(): Boolean {
    val windowSize = LocalWindowInfo.current.containerDpSize
    return minOf(windowSize.width, windowSize.height) >= LARGE_SCREEN_MIN_SIZE.dp
}

package com.wai.wnano.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.wai.wnano.ui.components.WearActionButton
import com.wai.wnano.ui.components.WearInfoCard
import com.wai.wnano.ui.components.WearListScreen

@Composable
fun LogScreen(
    logText: String,
    onRefresh: () -> Unit,
    onCleanup: () -> Unit
) {
    LaunchedEffect(Unit) { onRefresh() }
    WearListScreen(title = "日志") {
        item(key = "body") {
            WearInfoCard("最近日志", logText.ifBlank { "还没有日志" })
        }
        item(key = "refresh") {
            WearActionButton("刷新", onRefresh)
        }
        item(key = "clean") {
            WearActionButton("清理缓存和日志", onCleanup, danger = true)
        }
    }
}

package com.wai.wnano.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import com.wai.wnano.SessionUi
import com.wai.wnano.ui.components.WearActionButton
import com.wai.wnano.ui.components.WearInfoCard
import com.wai.wnano.ui.components.WearListScreen
import com.wai.wnano.ui.components.WearSectionHeader
import com.watch.osmo.core.OsmoClient

@Composable
fun HomeScreen(
    ui: SessionUi,
    onScan: () -> Unit,
    onCancel: () -> Unit,
    onConnect: (com.watch.osmo.core.CameraInfo) -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenSettings: () -> Unit
) {
    WearListScreen(
        title = "Wnano",
        edgeButton = {
            androidx.wear.compose.material3.EdgeButton(
                onClick = if (ui.busy || ui.scanning) onCancel else onScan
            ) {
                androidx.wear.compose.material3.Text(if (ui.busy || ui.scanning) "取消" else "扫描")
            }
        }
    ) {
        item(key = "status") {
            WearInfoCard(
                title = if (ui.wifiEnabled) "Osmo Nano" else "需要打开 WLAN",
                description = buildString {
                    append(ui.status)
                    if (!ui.wifiEnabled) {
                        append("\n连相机要打开手表 WLAN，用来加入相机热点。")
                    }
                }
            )
        }
        if (ui.cameras.isNotEmpty()) {
            item(key = "found") { WearSectionHeader("附近的 Nano") }
            items(ui.cameras, key = { it.address }) { camera ->
                WearActionButton(
                    label = camera.name.ifBlank { camera.modelName },
                    onClick = { onConnect(camera) },
                    secondary = "${camera.modelName}  ${camera.rssi} dBm",
                    enabled = !ui.busy
                )
            }
        }
        item(key = "more") { WearSectionHeader("手表") }
        item(key = "album") {
            WearActionButton("手表相册", onOpenAlbum, icon = Icons.Default.PhotoLibrary, secondary = "按拍摄时间查看已保存照片")
        }
        item(key = "settings") {
            WearActionButton("设置", onOpenSettings, icon = Icons.Default.Settings)
        }
        if (ui.state == OsmoClient.State.READY) {
            item(key = "ready") {
                WearInfoCard("已连接", ui.modelName.ifBlank { "Osmo Nano" })
            }
        }
    }
}

package com.wai.wnano.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wai.wnano.SessionUi
import com.wai.wnano.ui.components.WearActionButton
import com.wai.wnano.ui.components.WearCheckboxButton
import com.wai.wnano.ui.components.WearInfoCard
import com.wai.wnano.ui.components.WearListScreen
import com.watch.osmo.ui.Prefs

@Composable
fun SettingsScreen(
    ui: SessionUi,
    onKeepScreenOn: (Boolean) -> Unit,
    onVibrate: (Boolean) -> Unit,
    onOpenLog: () -> Unit
) {
    var vibrate by remember { mutableStateOf(Prefs.vibrate()) }
    WearListScreen(title = "设置") {
        item(key = "keep") {
            WearCheckboxButton("传输时保持亮屏", ui.keepScreenOn, onKeepScreenOn)
        }
        item(key = "vib") {
            WearCheckboxButton("点击振动", vibrate) {
                vibrate = it
                onVibrate(it)
            }
        }
        item(key = "device") {
            WearInfoCard(
                title = "适配机型",
                description = "目前仅适配 OPPO Watch X3 Mini。"
            )
        }
        item(key = "api") {
            WearInfoCard(
                title = "给其他应用的接口",
                description = "photo/1 返回最新一张压缩照片，长边默认 466。若提示找不到接口，先发 com.wai.wnano.action.WAKE。"
            )
        }
        item(key = "log") {
            WearActionButton("日志", onOpenLog)
        }
    }
}

package com.wai.wnano.ui.screens

import androidx.compose.runtime.Composable
import com.wai.wnano.SessionUi
import com.wai.wnano.ui.components.WearActionButton
import com.wai.wnano.ui.components.WearInfoCard
import com.wai.wnano.ui.components.WearListScreen

@Composable
fun TransferScreen(
    ui: SessionUi,
    onCancel: () -> Unit,
    onBack: () -> Unit
) {
    WearListScreen(title = "传输") {
        item(key = "summary") {
            WearInfoCard(
                title = if (ui.transferring) "正在下载 ${ui.transferDone}/${ui.transferTotal}"
                else ui.transferSummary.ifBlank { "传输结束" },
                description = "文件会保存到 DCIM/Wnano"
            )
        }
        items(ui.transferRows, key = { it.path }) { row ->
            val pct = if (row.total > 0) ((row.done * 100) / row.total).toInt() else 0
            WearInfoCard(
                title = row.name,
                description = if (row.finished) "完成" else "$pct%  ${row.done / 1024} / ${row.total / 1024} KB"
            )
        }
        item(key = "cancel") {
            if (ui.transferring) {
                WearActionButton("取消传输", onCancel, danger = true)
            } else {
                WearActionButton("返回相册", onBack, primary = true)
            }
        }
    }
}

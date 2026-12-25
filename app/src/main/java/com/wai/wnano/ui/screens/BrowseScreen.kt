package com.wai.wnano.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.wai.wnano.SessionUi
import com.wai.wnano.ui.components.WearActionButton
import com.wai.wnano.ui.components.WearInfoCard
import com.wai.wnano.ui.components.WearListScreen
import com.watch.osmo.proto.MediaFile
import com.watch.osmo.ui.Thumbs

@Composable
fun BrowseScreen(
    ui: SessionUi,
    thumbs: Thumbs,
    onToggle: (MediaFile) -> Unit,
    onSelectAll: () -> Unit,
    onDownload: () -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit
) {
    val rows = ui.media.chunked(3)
    WearListScreen(
        title = ui.modelName.ifBlank { "Nano 相册" },
        edgeButton = {
            com.wai.wnano.ui.components.WearBackButton(onDisconnect)
        }
    ) {
        item(key = "meta") {
            val status = ui.cameraStatus
            WearInfoCard(
                title = "${ui.media.size} 个文件，已选 ${ui.selected.size}",
                description = buildString {
                    if (status?.hasBattery() == true) append("电量 ${status.batteryPercent}%  ")
                    if (ui.albumNote.isNotBlank()) append(ui.albumNote)
                    else append("点选文件后下载到手表")
                }
            )
        }
        item(key = "actions") {
            WearActionButton(
                if (ui.selected.isEmpty()) "全选" else "下载所选",
                if (ui.selected.isEmpty()) onSelectAll else onDownload,
                primary = ui.selected.isNotEmpty()
            )
        }
        items(rows, key = { row -> row.joinToString { it.path } }) { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { file ->
                    MediaThumb(
                        file = file,
                        selected = file.path in ui.selected,
                        thumbs = thumbs,
                        modifier = Modifier.weight(1f),
                        onClick = { onToggle(file) }
                    )
                }
                repeat(3 - row.size) {
                    Box(Modifier.weight(1f))
                }
            }
        }
        if (ui.hasMore) {
            item(key = "more") {
                WearActionButton("加载更早的文件", onLoadMore)
            }
        }
        item(key = "refresh") {
            WearActionButton("重新读取列表", onRefresh)
        }
        item(key = "disconnect") {
            WearActionButton("断开相机", onDisconnect, danger = true)
        }
    }
}

@Composable
private fun MediaThumb(
    file: MediaFile,
    selected: Boolean,
    thumbs: Thumbs,
    modifier: Modifier,
    onClick: () -> Unit
) {
    var bitmap by remember(file.path) { mutableStateOf<Bitmap?>(null) }
    DisposableEffect(file.path) {
        val target = object : Thumbs.Target {
            override fun onThumb(bmp: Bitmap?) {
                bitmap = bmp
            }
            override fun isStale(): Boolean = false
        }
        thumbs.load(file, target)
        onDispose { }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
            .then(
                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = file.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                if (file.isVideo) "视频" else "照片",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

package com.wai.wnano.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.wai.wnano.album.AlbumIndex
import com.wai.wnano.album.AlbumPhoto
import com.wai.wnano.ui.components.WearInfoCard
import com.wai.wnano.ui.components.WearListScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlbumScreen() {
    var photos by remember { mutableStateOf<List<AlbumPhoto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        photos = withContext(Dispatchers.IO) { AlbumIndex.photosNewestFirst() }
        loading = false
    }
    val rows = photos.chunked(3)
    WearListScreen(title = "手表相册") {
        item(key = "meta") {
            WearInfoCard(
                title = if (loading) "正在扫描共享存储" else "${photos.size} 张照片",
                description = "按拍摄时间从新到旧。接口参数 1 就是最新一张。"
            )
        }
        items(rows, key = { row -> row.joinToString { it.file.absolutePath } }) { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { photo ->
                    LocalThumb(photo, Modifier.weight(1f))
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun LocalThumb(photo: AlbumPhoto, modifier: Modifier) {
    val bitmap = remember(photo.file.absolutePath) {
        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
        BitmapFactory.decodeFile(photo.file.absolutePath, opts)
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = photo.file.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(photo.file.name, style = MaterialTheme.typography.labelSmall)
        }
        if (photo.excludedFromMediaStore) {
            Text(
                "未入库",
                modifier = Modifier.padding(2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Suppress("unused")
private fun formatTime(ms: Long): String {
    return SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(ms))
}

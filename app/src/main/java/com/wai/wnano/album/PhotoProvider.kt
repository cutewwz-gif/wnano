package com.wai.wnano.album

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.watch.osmo.util.Diag
import java.io.FileNotFoundException

/**
 * Other watch apps call this to get the Nth album photo, newest first, as compressed JPEG.
 *
 * content://com.wai.wnano.provider/photos
 * content://com.wai.wnano.provider/photo/1
 * content://com.wai.wnano.provider/photo/1?maxEdge=466&quality=70
 */
class PhotoProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val scope = uri.getQueryParameter("scope") ?: "wnano"
        val photos = AlbumIndex.photosNewestFirst(scope)
        return when (MATCHER.match(uri)) {
            PHOTOS -> {
                val cursor = MatrixCursor(COLUMNS)
                photos.forEachIndexed { i, photo ->
                    cursor.addRow(
                        arrayOf(
                            i + 1,
                            photo.file.absolutePath,
                            photo.file.name,
                            photo.takenAtMs,
                            photo.file.length(),
                            if (photo.excludedFromMediaStore) 1 else 0
                        )
                    )
                }
                cursor
            }
            PHOTO -> {
                val index = uri.lastPathSegment?.toIntOrNull() ?: 0
                val photo = photos.getOrNull(index - 1)
                    ?: throw FileNotFoundException("没有第 $index 张照片")
                MatrixCursor(COLUMNS).apply {
                    addRow(
                        arrayOf(
                            index,
                            photo.file.absolutePath,
                            photo.file.name,
                            photo.takenAtMs,
                            photo.file.length(),
                            if (photo.excludedFromMediaStore) 1 else 0
                        )
                    )
                }
            }
            else -> throw IllegalArgumentException("未知 URI: $uri")
        }
    }

    override fun getType(uri: Uri): String {
        return when (MATCHER.match(uri)) {
            PHOTO -> "image/jpeg"
            PHOTOS -> "vnd.android.cursor.dir/vnd.wnano.photo"
            else -> "application/octet-stream"
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (MATCHER.match(uri) != PHOTO) {
            throw FileNotFoundException("只能打开单张照片: $uri")
        }
        val index = uri.lastPathSegment?.toIntOrNull()
            ?: throw FileNotFoundException("缺少照片序号")
        val scope = uri.getQueryParameter("scope") ?: "wnano"
        val photo = AlbumIndex.photoAt(index, scope)
            ?: throw FileNotFoundException("没有第 $index 张照片")
        val maxEdge = uri.getQueryParameter("maxEdge")?.toIntOrNull() ?: PhotoCompressor.DEFAULT_MAX_EDGE
        val quality = uri.getQueryParameter("quality")?.toIntOrNull() ?: PhotoCompressor.DEFAULT_QUALITY
        val bytes = try {
            PhotoCompressor.compress(photo.file, maxEdge, quality)
        } catch (t: Throwable) {
            Diag.e("压缩照片失败: ${photo.file}", t)
            throw FileNotFoundException("压缩失败: ${t.message}")
        }
        val pipe = ParcelFileDescriptor.createPipe()
        Thread({
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { it.write(bytes) }
            } catch (t: Throwable) {
                Diag.w("写出压缩照片失败: $t")
            }
        }, "wnano-photo-pipe").start()
        return pipe[0]
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0

    companion object {
        const val AUTHORITY = "com.wai.wnano.provider"
        val PHOTOS_URI: Uri = Uri.parse("content://$AUTHORITY/photos")
        fun photoUri(indexFromNewest: Int, maxEdge: Int = PhotoCompressor.DEFAULT_MAX_EDGE): Uri {
            return Uri.parse("content://$AUTHORITY/photo/$indexFromNewest?maxEdge=$maxEdge")
        }

        private const val PHOTOS = 1
        private const val PHOTO = 2
        private val MATCHER = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "photos", PHOTOS)
            addURI(AUTHORITY, "photo/#", PHOTO)
        }
        val COLUMNS = arrayOf(
            "index",
            "path",
            "name",
            "taken_at",
            "size",
            "nomedia"
        )
    }
}

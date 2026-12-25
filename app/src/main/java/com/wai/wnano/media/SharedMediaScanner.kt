package com.wai.wnano.media

import android.os.Environment
import com.wai.wnano.LocalMedia
import java.io.File
import java.util.Locale

object SharedMediaScanner {
    fun scan(): List<LocalMedia> = scan(Environment.getExternalStorageDirectory())

    fun scan(root: File?): List<LocalMedia> {
        val out = ArrayList<LocalMedia>()
        scanDir(root, out, excluded = false)
        return out.sortedByDescending { it.file.lastModified() }
    }

    fun wnanoAlbumDir(): File {
        return File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Wnano")
    }

    private fun scanDir(dir: File?, out: MutableList<LocalMedia>, excluded: Boolean) {
        if (dir == null || !dir.isDirectory) return
        val name = dir.name
        if (name == ".thumbnails" || name.equals("cache", ignoreCase = true)) return
        val path = dir.absolutePath.replace('\\', '/')
        if (path.endsWith("/Android/data") || path.endsWith("/Android/obb")) return
        val children = dir.listFiles() ?: return
        var nomedia = excluded
        for (child in children) {
            if (child.isFile && child.name == ".nomedia") {
                nomedia = true
            }
        }
        for (child in children) {
            if (child.isDirectory) {
                scanDir(child, out, nomedia)
            } else if (isMediaFile(child.name)) {
                out += LocalMedia(child, isVideo(child.name), nomedia)
            }
        }
    }

    fun isMediaFile(name: String): Boolean {
        val lower = name.lowercase(Locale.US)
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")
            || lower.endsWith(".webp") || lower.endsWith(".gif") || lower.endsWith(".bmp")
            || lower.endsWith(".dng") || lower.endsWith(".mp4") || lower.endsWith(".mov")
            || lower.endsWith(".mkv") || lower.endsWith(".webm") || lower.endsWith(".3gp")
    }

    fun isVideo(name: String): Boolean {
        val lower = name.lowercase(Locale.US)
        return lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".mkv")
            || lower.endsWith(".webm") || lower.endsWith(".3gp")
    }
}

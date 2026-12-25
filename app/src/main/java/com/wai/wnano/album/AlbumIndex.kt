package com.wai.wnano.album

import android.media.ExifInterface
import com.wai.wnano.media.SharedMediaScanner
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class AlbumPhoto(
    val file: File,
    val takenAtMs: Long,
    val excludedFromMediaStore: Boolean
)

object AlbumIndex {
    private val djiName = Regex("""(?:DJI_|CAM_)?(\d{14})""", RegexOption.IGNORE_CASE)
    private val exifFormats = listOf(
        "yyyy:MM:dd HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss",
        "yyyyMMddHHmmss"
    )

    fun photosNewestFirst(scope: String = "all"): List<AlbumPhoto> {
        val wnanoOnly = scope.equals("wnano", ignoreCase = true) ||
            scope.equals("nano", ignoreCase = true) ||
            scope.equals("camera", ignoreCase = true)
        val scanned = if (wnanoOnly) {
            SharedMediaScanner.scan(SharedMediaScanner.wnanoAlbumDir())
        } else {
            SharedMediaScanner.scan()
        }.filter { !it.video }
        return scanned
            .map { media ->
                AlbumPhoto(
                    file = media.file,
                    takenAtMs = captureTimeMs(media.file),
                    excludedFromMediaStore = media.excludedFromMediaStore
                )
            }
            .sortedWith(compareByDescending<AlbumPhoto> { it.takenAtMs }.thenByDescending { it.file.name })
    }

    fun photoAt(indexFromNewest: Int, scope: String = "wnano"): AlbumPhoto? {
        if (indexFromNewest < 1) return null
        val photos = photosNewestFirst(scope)
        return photos.getOrNull(indexFromNewest - 1)
    }

    fun captureTimeMs(file: File): Long {
        readExifTime(file)?.let { return it }
        parseDjiName(file.name)?.let { return it }
        return file.lastModified()
    }

    private fun readExifTime(file: File): Long? {
        return try {
            val exif = ExifInterface(file.absolutePath)
            val raw = sequenceOf(
                ExifInterface.TAG_DATETIME_ORIGINAL,
                ExifInterface.TAG_DATETIME_DIGITIZED,
                ExifInterface.TAG_DATETIME
            ).mapNotNull { tag -> exif.getAttribute(tag)?.takeIf { it.isNotBlank() } }
                .firstOrNull() ?: return null
            parseExif(raw)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseExif(raw: String): Long? {
        for (pattern in exifFormats) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US)
                fmt.timeZone = TimeZone.getDefault()
                fmt.isLenient = false
                return fmt.parse(raw)?.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun parseDjiName(name: String): Long? {
        val stamp = djiName.find(name)?.groupValues?.getOrNull(1) ?: return null
        return try {
            val fmt = SimpleDateFormat("yyyyMMddHHmmss", Locale.US)
            fmt.timeZone = TimeZone.getDefault()
            fmt.isLenient = false
            fmt.parse(stamp)?.time
        } catch (_: Exception) {
            null
        }
    }
}

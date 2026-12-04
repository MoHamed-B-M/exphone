package dev.alenajam.opendialer.core.common

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A picture the system camera is about to write, plus the file it will fill. */
data class CallingCardCapture(
    val uri: Uri,
    val file: File,
)

/**
 * Keeps calling-card artwork in internal storage so a temporary `content://` URI can never
 * expire and break the call screen, and hands the camera a writable FileProvider target.
 */
object CallingCardImageStore {
    private const val FILE_PREFIX = "calling_card_image"
    private const val CAPTURE_DIRECTORY = "calling_card"
    private const val FILE_PROVIDER_SUFFIX = ".fileprovider"

    /**
     * Copies [uri] into `filesDir` and returns the stable absolute path, or null on failure.
     *
     * Every saved card gets its own unique file, so editing one contact can never overwrite the
     * artwork of another.
     */
    suspend fun copyToInternalStorage(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            val stamp = "${System.currentTimeMillis()}_${System.nanoTime()}"
            val temporary = File(context.filesDir, "${FILE_PREFIX}_$stamp.tmp")
            try {
                val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
                input.use { source ->
                    temporary.outputStream().use { target ->
                        source.copyTo(target)
                    }
                }
                if (temporary.length() == 0L) return@withContext null

                val destination = File(context.filesDir, "${FILE_PREFIX}_$stamp.jpg")
                if (!temporary.renameTo(destination)) {
                    temporary.copyTo(destination, overwrite = true)
                    temporary.delete()
                }
                destination.absolutePath
            } catch (_: Exception) {
                temporary.delete()
                null
            }
        }

    /** Deletes cached artwork, ignoring paths outside the app's own files directory. */
    fun delete(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            val filesRoot = context.filesDir.canonicalPath + File.separator
            if (file.canonicalPath.startsWith(filesRoot)) {
                file.delete()
            }
        } catch (_: Exception) {
            // A stale or invalid path is safe to ignore; the preference is cleared by the caller.
        }
    }

    /** Creates a cache file the system camera can write, exposed through the app FileProvider. */
    fun createCameraCapture(context: Context): CallingCardCapture? {
        return try {
            val directory = File(context.cacheDir, CAPTURE_DIRECTORY).apply { mkdirs() }
            val file = File(directory, "capture_${System.currentTimeMillis()}.jpg")
            val authority = context.applicationContext.packageName + FILE_PROVIDER_SUFFIX
            val uri = FileProvider.getUriForFile(context, authority, file)
            CallingCardCapture(uri = uri, file = file)
        } catch (_: Exception) {
            null
        }
    }

    /** Removes a camera capture once it has been copied into internal storage. */
    fun deleteCapture(capture: CallingCardCapture?) {
        if (capture == null) return
        try {
            capture.file.delete()
        } catch (_: Exception) {
            // Cache cleanup is best effort.
        }
    }
}

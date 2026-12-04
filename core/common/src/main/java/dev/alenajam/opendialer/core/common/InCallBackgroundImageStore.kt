package dev.alenajam.opendialer.core.common

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Keeps custom in-call backgrounds in internal storage so a temporary `content://` URI from
 * the system photo picker can never expire and break the call screen.
 */
object InCallBackgroundImageStore {
    private const val FILE_NAME = "in_call_background.jpg"

    /** Copies [uri] into `filesDir` and returns the stable absolute path, or null on failure. */
    suspend fun copyToInternalStorage(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            val temporary = File(context.filesDir, "$FILE_NAME.tmp")
            try {
                val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
                input.use { source ->
                    temporary.outputStream().use { target ->
                        source.copyTo(target)
                    }
                }
                if (temporary.length() == 0L) return@withContext null

                val destination = File(context.filesDir, FILE_NAME)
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

    /** Deletes a cached background, ignoring paths outside the app's own files directory. */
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
}

package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object MediaStorageHelper {
    private fun mediaDir(context: Context): File {
        return File(context.filesDir, "media").apply { if (!exists()) mkdirs() }
    }

    suspend fun saveResizedAvatar(context: Context, sourceUri: Uri, maxDim: Int = 512): String =
        withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Could not open selected image.")
            val original = input.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalStateException("Invalid image format.")

            val width = original.width
            val height = original.height
            val scaled = if (width > maxDim || height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
                val targetW = (width * ratio).toInt().coerceAtLeast(1)
                val targetH = (height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else {
                original
            }

            val dest = File(mediaDir(context), "${generateUid("avatar")}.jpg")
            FileOutputStream(dest).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            if (scaled !== original) original.recycle()
            dest.toURI().toString()
        }

    data class CopiedFileMeta(
        val name: String,
        val mimeType: String,
        val size: Long,
        val kind: String,
        val localUri: String
    )

    suspend fun copyAttachmentToLocal(
        context: Context,
        sourceUri: Uri,
        onProgress: (Int) -> Unit = {}
    ): CopiedFileMeta = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "attachment"
        var reportedSize = -1L
        resolver.query(sourceUri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
            }
        }

        if (reportedSize > DearConstants.MAX_UPLOAD_BYTES) {
            throw IllegalArgumentException("Exceeds ${formatBytes(DearConstants.MAX_UPLOAD_BYTES)} limit.")
        }

        val mimeType = resolver.getType(sourceUri) ?: "application/octet-stream"
        val kind = when {
            mimeType.startsWith("image/") -> "image"
            mimeType.startsWith("video/") -> "video"
            else -> "file"
        }

        val safeExt = displayName.substringAfterLast('.', "").take(8).replace(Regex("[^a-zA-Z0-9]"), "")
        val destName = if (safeExt.isNotEmpty()) "${generateUid("att")}.$safeExt" else generateUid("att")
        val destFile = File(mediaDir(context), destName)

        var totalBytes = 0L
        val buffer = ByteArray(16 * 1024)
        resolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    totalBytes += read
                    if (totalBytes > DearConstants.MAX_UPLOAD_BYTES) {
                        destFile.delete()
                        throw IllegalArgumentException("Exceeds ${formatBytes(DearConstants.MAX_UPLOAD_BYTES)} limit.")
                    }
                    output.write(buffer, 0, read)
                    if (reportedSize > 0) {
                        onProgress(((totalBytes * 100) / reportedSize).toInt().coerceIn(5, 99))
                    }
                }
            }
        } ?: throw IllegalStateException("Could not read $displayName.")

        onProgress(100)
        CopiedFileMeta(
            name = displayName,
            mimeType = mimeType,
            size = totalBytes,
            kind = kind,
            localUri = destFile.toURI().toString()
        )
    }

    fun openLocalFileIntent(context: Context, localUriString: String, mimeType: String): Boolean {
        return try {
            val file = File(Uri.parse(localUriString).path ?: return false)
            if (!file.exists()) return false
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open attachment").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun clearAllMedia(context: Context) {
        mediaDir(context).listFiles()?.forEach { it.delete() }
    }
}

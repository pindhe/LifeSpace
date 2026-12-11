package com.example.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.local.DocumentEntity
import java.io.File
import java.util.UUID

sealed class DocumentImportResult {
    data class Success(val document: DocumentEntity) : DocumentImportResult()
    data class ValidationError(val reasonKey: String) : DocumentImportResult()
}

class DocumentStorageManager(private val context: Context) {
    private val maxSizeBytes = 25L * 1024L * 1024L // 25 MB limit
    private val allowedExtensions = setOf(
        "pdf", "docx", "doc", "xlsx", "xls", "txt", "csv",
        "png", "jpg", "jpeg", "webp", "mp3", "m4a", "wav", "aac"
    )

    private val docsDir: File by lazy {
        File(context.filesDir, "documents").apply { if (!exists()) mkdirs() }
    }

    fun importFromUri(uri: Uri, folderName: String = "Documents"): DocumentImportResult {
        val resolver = context.contentResolver
        var displayName = "document_${System.currentTimeMillis()}"
        var size = 0L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }

        val ext = displayName.substringAfterLast('.', "").lowercase()
        if (ext.isNotEmpty() && ext !in allowedExtensions) {
            return DocumentImportResult.ValidationError("unsupported_file_type")
        }
        if (size > maxSizeBytes) {
            return DocumentImportResult.ValidationError("file_too_large")
        }

        val mimeType = resolver.getType(uri) ?: guessMimeFromExt(ext)
        val destFile = File(docsDir, "${UUID.randomUUID()}_$displayName")

        return runCatching {
            resolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    val copied = input.copyTo(output)
                    if (copied > maxSizeBytes) {
                        destFile.delete()
                        return DocumentImportResult.ValidationError("file_too_large")
                    }
                    size = copied
                }
            } ?: return DocumentImportResult.ValidationError("file_read_failed")

            DocumentImportResult.Success(
                DocumentEntity(
                    name = displayName,
                    mimeType = mimeType,
                    sizeBytes = size,
                    localPath = destFile.absolutePath,
                    folderName = folderName
                )
            )
        }.getOrElse {
            destFile.delete()
            DocumentImportResult.ValidationError("file_read_failed")
        }
    }

    fun readTextPreview(document: DocumentEntity, maxChars: Int = 2500): String? {
        val file = File(document.localPath)
        if (!file.exists()) return null
        val isText = document.mimeType.startsWith("text/") ||
            document.name.endsWith(".txt", ignoreCase = true) ||
            document.name.endsWith(".csv", ignoreCase = true)
        if (!isText) return null
        return runCatching {
            file.readText().take(maxChars)
        }.getOrNull()
    }

    fun openExternally(document: DocumentEntity): Boolean {
        val file = File(document.localPath)
        if (!file.exists()) return false
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, document.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun deleteLocalFile(path: String) {
        runCatching { File(path).delete() }
    }

    private fun guessMimeFromExt(ext: String): String = when (ext) {
        "pdf" -> "application/pdf"
        "txt", "csv" -> "text/plain"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "wav" -> "audio/wav"
        else -> "application/octet-stream"
    }
}

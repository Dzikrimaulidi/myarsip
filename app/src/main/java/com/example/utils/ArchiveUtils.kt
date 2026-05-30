package com.example.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ArchiveUtils {
    
    fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(Date(timestamp))
    }

    fun formatOnlyDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
        return sdf.format(Date(timestamp))
    }

    fun getFileInfo(context: Context, uri: Uri): FileMetadata {
        var name = "dokumen_arsip"
        var size = "0 B"
        
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) {
                        name = cursor.getString(nameIndex)
                    }
                    if (sizeIndex != -1) {
                        val bytes = cursor.getRawBytesSize(sizeIndex, cursor)
                        size = formatFileSize(bytes)
                    }
                }
            }
        } catch (e: Exception) {
            // Fallback if cursor query fails
            name = uri.lastPathSegment ?: "dokumen_arsip"
        }
        
        val extension = name.substringAfterLast('.', "").lowercase()
        return FileMetadata(name, size, extension)
    }

    private fun android.database.Cursor.getRawBytesSize(index: Int, cursor: android.database.Cursor): Long {
        return try {
            cursor.getLong(index)
        } catch (e: Exception) {
            0L
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val index = if (digitGroups < units.size) digitGroups else units.size - 1
        return String.format(Locale.US, "%.1f %s", bytes / Math.pow(1024.0, index.toDouble()), units[index])
    }

    fun copyUriToInternalStorage(context: Context, uri: Uri, targetFileName: String): String {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return ""
            val outputDir = File(context.filesDir, "documents")
            if (!outputDir.exists()) {
                outputDir.mkdirs()
            }
            // Sanitize filename
            val sanitized = targetFileName.replace("[^a-zA-Z0-9._-]".toRegex(), "_")
            val targetFile = File(outputDir, "doc_" + System.currentTimeMillis() + "_" + sanitized)
            FileOutputStream(targetFile).use { output ->
                inputStream.use { input ->
                    input.copyTo(output)
                }
            }
            targetFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            // Return empty in case of exception
            ""
        }
    }
}

data class FileMetadata(
    val name: String,
    val size: String,
    val extension: String
)

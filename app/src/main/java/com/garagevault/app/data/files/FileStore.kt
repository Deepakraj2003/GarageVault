package com.garagevault.app.data.files

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import java.util.UUID

class FileStore(private val context: Context) {

    private fun vehicleDir(vehicleId: Long): File =
        File(context.filesDir, "vehicles/$vehicleId").apply { mkdirs() }

    private fun documentDir(vehicleId: Long, documentId: Long): File =
        File(vehicleDir(vehicleId), "documents/$documentId").apply { mkdirs() }

    fun copyVehiclePhoto(vehicleId: Long, uri: Uri): String {
        val dir = vehicleDir(vehicleId)
        val ext = extensionFor(uri) ?: "jpg"
        val file = File(dir, "photo_${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file.absolutePath
    }

    fun copyDocumentVersion(
        vehicleId: Long,
        documentId: Long,
        versionNumber: Int,
        uri: Uri,
        originalFileName: String
    ): Pair<String, Long> {
        val dir = documentDir(vehicleId, documentId)
        val safeName = originalFileName.ifBlank { "file" }
        val file = File(dir, "v${versionNumber}_$safeName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file.absolutePath to file.length()
    }

    fun deleteFile(path: String) {
        runCatching { File(path).delete() }
    }

    fun deleteVehicleFiles(vehicleId: Long) {
        runCatching { vehicleDir(vehicleId).deleteRecursively() }
    }

    fun deleteDocumentFiles(vehicleId: Long, documentId: Long) {
        runCatching { documentDir(vehicleId, documentId).deleteRecursively() }
    }

    fun mimeTypeFor(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "")
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase())
            ?: "application/octet-stream"
    }

    private fun extensionFor(uri: Uri): String? {
        val type = context.contentResolver.getType(uri)
        return type?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
    }

    fun rootDir(): File = context.filesDir

    fun totalSizeBytes(): Long {
        fun sizeOf(f: File): Long =
            if (f.isDirectory) f.listFiles()?.sumOf { sizeOf(it) } ?: 0L else f.length()
        return sizeOf(context.filesDir)
    }
}

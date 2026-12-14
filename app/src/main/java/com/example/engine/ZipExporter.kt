package com.example.engine

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ZipExporter {
    suspend fun exportFilesToZip(
        context: Context,
        destinationUri: Uri,
        files: List<GeneratedFileSpec>
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val out = context.contentResolver.openOutputStream(destinationUri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to open output stream"))
            ZipOutputStream(out.buffered()).use { zip ->
                val seenPaths = mutableSetOf<String>()
                files.forEach { file ->
                    val normalized = file.path.trimStart('/').ifBlank { "file.txt" }
                    if (seenPaths.add(normalized)) {
                        zip.putNextEntry(ZipEntry(normalized))
                        zip.write(file.content.toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                }
            }
            Result.success(files.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

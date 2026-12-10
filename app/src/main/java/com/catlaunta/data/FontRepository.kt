package com.catlaunta.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.DataInputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ImportedFont(
    val fileName: String,
    val displayName: String,
)

/**
 * Copies user supplied TTF files into filesDir/fonts. The copy is validated
 * before it becomes visible to the launcher so a bad file can never prevent the
 * home screen from rendering.
 */
class FontRepository(context: Context) {

    private val appContext: Context = context.applicationContext

    suspend fun import(uri: Uri): Result<ImportedFont> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = queryDisplayName(uri)
            val directory = File(appContext.filesDir, FONT_DIRECTORY).apply { mkdirs() }
            val staging = File(directory, "import_${System.currentTimeMillis()}.tmp")

            try {
                val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    staging.outputStream().use { output ->
                        copyLimited(input, output, MAX_FONT_BYTES)
                    }
                } ?: error("Font provider returned no data")

                require(copied > 0L) { "The selected font is empty" }
                require(isSupportedFont(staging)) { "The selected file is not a TTF/OTF font" }
                runCatching { Typeface.createFromFile(staging) }
                    .getOrNull()
                    ?: error("The font could not be loaded")

                val target = File(directory, "custom_${System.currentTimeMillis()}.ttf")
                if (!staging.renameTo(target)) {
                    staging.copyTo(target, overwrite = true)
                    staging.delete()
                }

                // Keep only the active custom font.
                directory.listFiles { file ->
                    file.isFile && file.name.startsWith("custom_") && file != target
                }?.forEach { it.delete() }

                ImportedFont(
                    fileName = target.name,
                    displayName = displayName.ifBlank { "Custom font" },
                )
            } catch (error: Throwable) {
                staging.delete()
                throw error
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        val projection = arrayOf(OpenableColumns.DISPLAY_NAME)
        return runCatching {
            appContext.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.substringAfterLast('/')?.take(120)
                } else {
                    null
                }
            }
        }.getOrNull().orEmpty().ifBlank { "custom.ttf" }
    }

    private fun copyLimited(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        maxBytes: Long,
    ): Long {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) { "Font file is too large" }
            output.write(buffer, 0, read)
        }
        return total
    }

    private fun isSupportedFont(file: File): Boolean {
        if (file.length() < 4L) return false
        return runCatching {
            DataInputStream(file.inputStream().buffered()).use { input ->
                val signature = input.readInt()
                signature == 0x00010000 || // TrueType
                    signature == 0x4F54544F || // "OTTO" CFF/OpenType
                    signature == 0x74727565 // "true"
            }
        }.getOrDefault(false)
    }

    private companion object {
        const val FONT_DIRECTORY = "fonts"
        const val MAX_FONT_BYTES = 8L * 1024L * 1024L
    }
}

package br.com.leorvergani.escalasoc.data.importer

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class FileImportRepository(
    private val context: Context
) {
    suspend fun importScale(uri: Uri): ImportResult = importLocalFile(uri)

    suspend fun importLocalFile(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val metadata = context.contentResolver.readMetadata(uri)
        val mimeType = context.contentResolver.getType(uri)
        val displayName = metadata.displayName?.takeIf { it.isNotBlank() }
        val displayNameExtension = displayName?.extensionOrNull()

        Log.d(
            LogTag,
            "Manual import uri=$uri displayName=$displayName size=${metadata.sizeBytes} mimeType=$mimeType"
        )

        metadata.sizeBytes?.let { size ->
            if (size > MaxFileSizeBytes) {
                return@withContext ImportResult.Failure("Arquivo maior que 20 MB.")
            }
        }

        val cacheDir = File(context.cacheDir, CacheDirectoryName).apply { mkdirs() }
        val tempFile = File(cacheDir, "escala_importada.tmp")

        val copiedSize = when (val copyResult = copyToCache(uri, tempFile)) {
            is CopyResult.Success -> copyResult.sizeBytes
            is CopyResult.Failure -> {
                Log.e(LogTag, "Falha ao copiar uri=$uri displayName=$displayName", copyResult.error)
                return@withContext ImportResult.Failure(failureMessage(displayName, metadata.sizeBytes))
            }
        }

        if (copiedSize > MaxFileSizeBytes) {
            tempFile.delete()
            return@withContext ImportResult.Failure("Arquivo maior que 20 MB.")
        }

        if (copiedSize <= 0L) {
            tempFile.delete()
            Log.e(LogTag, "Arquivo copiado com 0 bytes: uri=$uri displayName=$displayName")
            return@withContext ImportResult.Failure(failureMessage(displayName, metadata.sizeBytes))
        }

        val firstBytes = tempFile.firstBytesHex()
        Log.d(LogTag, "Arquivo copiado tempPath=${tempFile.absolutePath} savedSize=$copiedSize first8=$firstBytes")

        val contentExtension = detectWorkbookExtensionBySignature(tempFile)
        val extension = displayNameExtension
            ?.takeIf { it in allowedExtensions }
            ?: contentExtension
        if (extension == null) {
            tempFile.delete()
            Log.e(LogTag, "Assinatura inválida: uri=$uri displayName=$displayName first8=$firstBytes")
            return@withContext ImportResult.Failure(failureMessage(displayName, metadata.sizeBytes))
        }

        val finalFileName = displayName?.takeIf { it.extensionOrNull() != null } ?: "arquivo_sem_nome.$extension"
        val cacheFile = File(cacheDir, "escala_importada.$extension")
        if (cacheFile.exists()) cacheFile.delete()
        if (!tempFile.renameTo(cacheFile)) {
            tempFile.inputStream().use { input -> cacheFile.outputStream().use { output -> input.copyTo(output) } }
            tempFile.delete()
        }
        Log.d(
            LogTag,
            "Nome final=$finalFileName cachePath=${cacheFile.absolutePath} savedSize=${cacheFile.length()} first8=${cacheFile.firstBytesHex()}"
        )

        ImportResult.Success(
            file = ImportedFileInfo(
                fileName = finalFileName,
                sizeBytes = copiedSize,
                cachePath = cacheFile.absolutePath,
                extension = extension
            )
        )
    }

    private fun copyToCache(uri: Uri, target: File): CopyResult {
        return try {
            if (target.exists()) target.delete()
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var copiedBytes = 0L

                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break

                        copiedBytes += read
                        if (copiedBytes > MaxFileSizeBytes) {
                            target.delete()
                            return CopyResult.Failure("Arquivo maior que 20 MB.")
                        }

                        output.write(buffer, 0, read)
                    }

                    CopyResult.Success(copiedBytes)
                }
            } ?: CopyResult.Failure(InvalidWorkbookMessage)
        } catch (error: Throwable) {
            target.delete()
            CopyResult.Failure(InvalidWorkbookMessage, error)
        }
    }

    private fun detectWorkbookExtensionBySignature(file: File): String? {
        val header = file.inputStream().use { input ->
            ByteArray(8).also { buffer -> input.read(buffer) }
        }
        return when {
            header.contentEquals(byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte())) -> "xls"
            header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() -> "xlsx"
            else -> null
        }
    }

    private fun String.extensionOrNull(): String? {
        return substringAfterLast('.', missingDelimiterValue = "")
            .lowercase(Locale.ROOT)
            .takeIf { it.isNotBlank() }
    }

    private fun File.firstBytesHex(): String {
        return inputStream().use { input ->
            val buffer = ByteArray(8)
            val read = input.read(buffer)
            if (read <= 0) {
                ""
            } else {
                buffer.take(read).joinToString(" ") { byte -> "%02X".format(byte) }
            }
        }
    }

    private fun failureMessage(displayName: String?, sizeBytes: Long?): String {
        val name = displayName ?: "arquivo sem nome"
        val size = sizeBytes ?: 0L
        return "Falha ao ler arquivo selecionado: $name ($size bytes). Verifique o Logcat: $LogTag."
    }

    private companion object {
        const val LogTag = "EscalaSOCImport"
        const val MaxFileSizeBytes: Long = 20L * 1024L * 1024L
        const val CacheDirectoryName = "imported-scale"
        const val InvalidWorkbookMessage = "Não foi possível ler a planilha selecionada. Verifique se é o arquivo oficial da escala SOC em .xls ou .xlsx."
        val allowedExtensions = setOf("xls", "xlsx")
    }
}

sealed interface ImportResult {
    data class Success(val file: ImportedFileInfo) : ImportResult
    data class Failure(val message: String) : ImportResult
}

private data class FileMetadata(
    val displayName: String?,
    val sizeBytes: Long?
)

private sealed interface CopyResult {
    data class Success(val sizeBytes: Long) : CopyResult
    data class Failure(val message: String, val error: Throwable? = null) : CopyResult
}

private fun ContentResolver.readMetadata(uri: Uri): FileMetadata {
    query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)

            return FileMetadata(
                displayName = nameIndex.takeIf { it >= 0 }?.let(cursor::getString),
                sizeBytes = sizeIndex.takeIf { it >= 0 }?.let(cursor::getLong)?.takeIf { it >= 0L }
            )
        }
    }

    return FileMetadata(displayName = null, sizeBytes = null)
}

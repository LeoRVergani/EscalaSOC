package br.com.leorvergani.escalasoc.data.importer

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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
        val fileName = metadata.displayName ?: uri.lastPathSegment?.substringAfterLast('/') ?: "arquivo_sem_nome"
        val extension = fileName.extensionOrNull()
            ?: return@withContext ImportResult.Failure("Formato inválido. Selecione um arquivo .xls ou .xlsx.")

        if (extension !in allowedExtensions) {
            return@withContext ImportResult.Failure("Formato inválido. Selecione um arquivo .xls ou .xlsx.")
        }

        metadata.sizeBytes?.let { size ->
            if (size > MaxFileSizeBytes) {
                return@withContext ImportResult.Failure("Arquivo maior que 20 MB.")
            }
        }

        val cacheDir = File(context.cacheDir, CacheDirectoryName).apply { mkdirs() }
        val cacheFile = File(cacheDir, "escala_importada.$extension")

        val copiedSize = when (val copyResult = copyToCache(uri, cacheFile)) {
            is CopyResult.Success -> copyResult.sizeBytes
            is CopyResult.Failure -> return@withContext ImportResult.Failure(copyResult.message)
        }

        if (copiedSize > MaxFileSizeBytes) {
            cacheFile.delete()
            return@withContext ImportResult.Failure("Arquivo maior que 20 MB.")
        }

        ImportResult.Success(
            file = ImportedFileInfo(
                fileName = fileName,
                sizeBytes = copiedSize,
                cachePath = cacheFile.absolutePath,
                extension = extension
            )
        )
    }

    private fun copyToCache(uri: Uri, target: File): CopyResult {
        return try {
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
            } ?: CopyResult.Failure("Não foi possível copiar o arquivo.")
        } catch (_: Throwable) {
            target.delete()
            CopyResult.Failure("Não foi possível copiar o arquivo.")
        }
    }

    private fun String.extensionOrNull(): String? {
        return substringAfterLast('.', missingDelimiterValue = "")
            .lowercase(Locale.ROOT)
            .takeIf { it.isNotBlank() }
    }

    private companion object {
        const val MaxFileSizeBytes: Long = 20L * 1024L * 1024L
        const val CacheDirectoryName = "imported-scale"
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
    data class Failure(val message: String) : CopyResult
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

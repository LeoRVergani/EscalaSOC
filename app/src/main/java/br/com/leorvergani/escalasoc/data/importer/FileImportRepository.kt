package br.com.leorvergani.escalasoc.data.importer

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import br.com.leorvergani.escalasoc.data.parser.ExcelFileValidator
import br.com.leorvergani.escalasoc.data.parser.ScaleProbeResult
import br.com.leorvergani.escalasoc.data.parser.ValidationResult
import br.com.leorvergani.escalasoc.data.parser.XlsScaleProbeParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class FileImportRepository(
    private val context: Context,
    private val parser: XlsScaleProbeParser = XlsScaleProbeParser()
) {
    suspend fun importScale(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val metadata = context.contentResolver.readMetadata(uri)
        val fileName = metadata.displayName ?: "arquivo_sem_nome"

        val extension = when (val validation = ExcelFileValidator.validateFileName(fileName)) {
            is ValidationResult.Valid -> validation.extension.orEmpty()
            is ValidationResult.Invalid -> return@withContext ImportResult.Failure(validation.message)
        }

        metadata.sizeBytes?.let { size ->
            when (val validation = ExcelFileValidator.validateSize(size)) {
                is ValidationResult.Valid -> Unit
                is ValidationResult.Invalid -> return@withContext ImportResult.Failure(validation.message)
            }
        }

        val cacheFile = File(context.cacheDir, ExcelFileValidator.cacheFileNameFor(extension))
        val copyResult = copyToCache(uri, cacheFile)
        if (copyResult is CopyResult.Failure) {
            return@withContext ImportResult.Failure(copyResult.message)
        }

        val copiedSize = cacheFile.length()
        when (val validation = ExcelFileValidator.validateSize(copiedSize)) {
            is ValidationResult.Valid -> Unit
            is ValidationResult.Invalid -> {
                cacheFile.delete()
                return@withContext ImportResult.Failure(validation.message)
            }
        }

        when (val probeResult = parser.probe(cacheFile, extension)) {
            is ScaleProbeResult.Success -> ImportResult.Success(
                fileName = fileName,
                sizeBytes = copiedSize,
                cachePath = cacheFile.absolutePath,
                sheetNames = probeResult.sheetNames,
                hasEscalistasSheet = probeResult.hasEscalistasSheet,
                hasEscalaSheet = probeResult.hasEscalaSheet
            )
            is ScaleProbeResult.Failure -> ImportResult.Failure(probeResult.message)
        }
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
                        if (copiedBytes > ExcelFileValidator.MaxFileSizeBytes) {
                            target.delete()
                            return CopyResult.Failure("O arquivo é maior que 20 MB.")
                        }

                        output.write(buffer, 0, read)
                    }
                }
                CopyResult.Success
            } ?: CopyResult.Failure("Não foi possível abrir o arquivo selecionado.")
        } catch (_: Throwable) {
            target.delete()
            CopyResult.Failure("Falha ao copiar o arquivo para o cache interno do app.")
        }
    }
}

sealed interface ImportResult {
    data class Success(
        val fileName: String,
        val sizeBytes: Long,
        val cachePath: String,
        val sheetNames: List<String>,
        val hasEscalistasSheet: Boolean,
        val hasEscalaSheet: Boolean
    ) : ImportResult

    data class Failure(val message: String) : ImportResult
}

private data class FileMetadata(
    val displayName: String?,
    val sizeBytes: Long?
)

private sealed interface CopyResult {
    data object Success : CopyResult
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

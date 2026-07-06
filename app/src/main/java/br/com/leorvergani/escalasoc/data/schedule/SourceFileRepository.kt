package br.com.leorvergani.escalasoc.data.schedule

interface SourceFileRepository {
    fun newSourceFileId(): String

    suspend fun listSourceFiles(teamId: String): Result<List<SourceFileRecord>>

    suspend fun getSourceFileById(teamId: String, sourceFileId: String): Result<SourceFileRecord?>

    suspend fun upsertSourceFile(record: SourceFileRecord): Result<Unit>
}

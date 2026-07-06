package br.com.leorvergani.escalasoc.data.schedule

interface ImportJobRepository {
    fun newImportJobId(): String

    suspend fun listImportJobs(teamId: String): Result<List<ImportJob>>

    suspend fun getImportJobById(teamId: String, jobId: String): Result<ImportJob?>

    suspend fun upsertImportJob(job: ImportJob): Result<Unit>
}

package br.com.leorvergani.escalasoc.data.schedule.importer

import br.com.leorvergani.escalasoc.data.schedule.FirestoreImportJobRepository
import br.com.leorvergani.escalasoc.data.schedule.FirestoreMemberRepository
import br.com.leorvergani.escalasoc.data.schedule.FirestoreOnCallRepository
import br.com.leorvergani.escalasoc.data.schedule.FirestoreScheduleRepository
import br.com.leorvergani.escalasoc.data.schedule.FirestoreSourceFileRepository
import br.com.leorvergani.escalasoc.data.schedule.ImportJob
import br.com.leorvergani.escalasoc.data.schedule.ImportJobRepository
import br.com.leorvergani.escalasoc.data.schedule.ImportJobStatus
import br.com.leorvergani.escalasoc.data.schedule.MemberRepository
import br.com.leorvergani.escalasoc.data.schedule.OnCallRepository
import br.com.leorvergani.escalasoc.data.schedule.ScheduleRepository
import br.com.leorvergani.escalasoc.data.schedule.SourceFileRecord
import br.com.leorvergani.escalasoc.data.schedule.SourceFileRepository
import br.com.leorvergani.escalasoc.data.schedule.SourceFileType
import java.time.Instant

class ScheduleImportPreviewWriter(
    private val sourceFileRepository: SourceFileRepository = FirestoreSourceFileRepository(),
    private val importJobRepository: ImportJobRepository = FirestoreImportJobRepository(),
    private val memberRepository: MemberRepository = FirestoreMemberRepository(),
    private val scheduleRepository: ScheduleRepository = FirestoreScheduleRepository(),
    private val onCallRepository: OnCallRepository = FirestoreOnCallRepository()
) {
    suspend fun saveSchedulePreview(
        preview: ScheduleImportPreview,
        importedBy: String?
    ): Result<ImportJob> {
        val period = preview.period
            ?: return Result.failure(IllegalArgumentException("Preview de escala sem período, nada a gravar."))

        val existingPeriods = scheduleRepository.listSchedulePeriods(preview.teamId).getOrElse { error ->
            return Result.failure(error)
        }
        if (existingPeriods.any { it.periodId == period.periodId && it.active }) {
            return Result.failure(
                IllegalStateException(
                    "Já existe um período ativo com este id; importação abortada para não substituir a escala publicada."
                )
            )
        }

        val sourceFileId = sourceFileRepository.newSourceFileId()
        val sourceFile = buildSourceFileRecord(
            sourceFileId = sourceFileId,
            teamId = preview.teamId,
            fileName = preview.sourceFileName,
            fileType = SourceFileType.SCALE,
            importedBy = importedBy,
            errors = preview.errors,
            warnings = preview.warnings
        )
        sourceFileRepository.upsertSourceFile(sourceFile).getOrElse { error ->
            return Result.failure(error)
        }

        val job = buildImportJob(
            jobId = importJobRepository.newImportJobId(),
            teamId = preview.teamId,
            sourceFileId = sourceFileId,
            importType = SourceFileType.SCALE,
            createdAssignmentsCount = preview.assignments.size,
            createdBy = importedBy,
            warnings = preview.warnings,
            errors = preview.errors
        )
        importJobRepository.upsertImportJob(job).getOrElse { error ->
            return Result.failure(error)
        }

        return try {
            scheduleRepository.upsertSchedulePeriod(
                period.copy(
                    sourceFileId = sourceFileId,
                    active = false,
                    publishedAt = null,
                    publishedBy = null
                )
            ).getOrThrow()

            preview.members.forEach { member ->
                memberRepository.upsertMember(member).getOrThrow()
            }

            preview.assignments.forEach { assignment ->
                scheduleRepository.upsertScheduleAssignment(
                    assignment.copy(sourceFileId = sourceFileId)
                ).getOrThrow()
            }

            val finishedAt = Instant.now()
            val updatedJob = job.copy(
                status = ImportJobStatus.PREVIEW_READY,
                finishedAt = finishedAt,
                updatedAt = finishedAt
            )
            importJobRepository.upsertImportJob(updatedJob).getOrThrow()
            Result.success(updatedJob)
        } catch (error: Exception) {
            markJobFailed(job, error)
            Result.failure(error)
        }
    }

    suspend fun saveOnCallPreview(
        preview: OnCallImportPreview,
        importedBy: String?
    ): Result<ImportJob> {
        val period = preview.period
            ?: return Result.failure(IllegalArgumentException("Preview de plantão sem período, nada a gravar."))

        val existingPeriods = onCallRepository.listOnCallPeriods(preview.teamId).getOrElse { error ->
            return Result.failure(error)
        }
        if (existingPeriods.any { it.periodId == period.periodId && it.active }) {
            return Result.failure(
                IllegalStateException(
                    "Já existe um período ativo com este id; importação abortada para não substituir o plantão publicado."
                )
            )
        }

        val sourceFileId = sourceFileRepository.newSourceFileId()
        val sourceFile = buildSourceFileRecord(
            sourceFileId = sourceFileId,
            teamId = preview.teamId,
            fileName = preview.sourceFileName,
            fileType = SourceFileType.ON_CALL,
            importedBy = importedBy,
            errors = preview.errors,
            warnings = preview.warnings
        )
        sourceFileRepository.upsertSourceFile(sourceFile).getOrElse { error ->
            return Result.failure(error)
        }

        val job = buildImportJob(
            jobId = importJobRepository.newImportJobId(),
            teamId = preview.teamId,
            sourceFileId = sourceFileId,
            importType = SourceFileType.ON_CALL,
            createdAssignmentsCount = preview.assignments.size,
            createdBy = importedBy,
            warnings = preview.warnings,
            errors = preview.errors
        )
        importJobRepository.upsertImportJob(job).getOrElse { error ->
            return Result.failure(error)
        }

        return try {
            onCallRepository.upsertOnCallPeriod(
                period.copy(
                    sourceFileId = sourceFileId,
                    active = false,
                    publishedAt = null,
                    publishedBy = null
                )
            ).getOrThrow()

            preview.assignments.forEach { assignment ->
                onCallRepository.upsertOnCallAssignment(
                    assignment.copy(
                        sourceFileId = sourceFileId,
                        active = false
                    )
                ).getOrThrow()
            }

            val finishedAt = Instant.now()
            val updatedJob = job.copy(
                status = ImportJobStatus.PREVIEW_READY,
                finishedAt = finishedAt,
                updatedAt = finishedAt
            )
            importJobRepository.upsertImportJob(updatedJob).getOrThrow()
            Result.success(updatedJob)
        } catch (error: Exception) {
            markJobFailed(job, error)
            Result.failure(error)
        }
    }

    private fun buildSourceFileRecord(
        sourceFileId: String,
        teamId: String,
        fileName: String,
        fileType: SourceFileType,
        importedBy: String?,
        errors: List<String>,
        warnings: List<String>
    ): SourceFileRecord {
        val now = Instant.now()
        return SourceFileRecord(
            sourceFileId = sourceFileId,
            teamId = teamId,
            fileName = fileName,
            fileType = fileType,
            storagePath = null,
            importedAt = now,
            importedBy = importedBy,
            parserVersion = null,
            checksum = null,
            status = ImportJobStatus.PREVIEW_READY,
            errors = errors,
            warnings = warnings,
            createdAt = now,
            updatedAt = now
        )
    }

    private fun buildImportJob(
        jobId: String,
        teamId: String,
        sourceFileId: String,
        importType: SourceFileType,
        createdAssignmentsCount: Int,
        createdBy: String?,
        warnings: List<String>,
        errors: List<String>
    ): ImportJob {
        val now = Instant.now()
        return ImportJob(
            jobId = jobId,
            teamId = teamId,
            sourceFileId = sourceFileId,
            importType = importType,
            startedAt = now,
            finishedAt = null,
            status = ImportJobStatus.PENDING,
            warnings = warnings,
            errors = errors,
            createdAssignmentsCount = createdAssignmentsCount,
            createdBy = createdBy,
            createdAt = now,
            updatedAt = now
        )
    }

    private suspend fun markJobFailed(job: ImportJob, error: Exception) {
        val finishedAt = Instant.now()
        val failedJob = job.copy(
            status = ImportJobStatus.FAILED,
            finishedAt = finishedAt,
            errors = job.errors + (error.message ?: "Falha ao gravar preview no Firestore."),
            updatedAt = finishedAt
        )
        runCatching {
            importJobRepository.upsertImportJob(failedJob).getOrThrow()
        }
    }
}

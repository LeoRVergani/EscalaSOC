package br.com.leorvergani.escalasoc.data.schedule.importer

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.leorvergani.escalasoc.data.schedule.ImportJob
import br.com.leorvergani.escalasoc.data.schedule.ImportJobStatus
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SchedulePreviewWriterInstrumentedSmokeTest {
    @Test
    fun writesScaleAndOnCallPreviewsAsDrafts() = runBlocking {
        // /sdcard/Download/ é bloqueado por scoped storage; usar o diretório externo
        // específico do app (sem permissão extra) evita o EACCES em APIs recentes.
        val externalDir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)
        val scaleFile = File(externalDir, "Escala-SOC-Controle-Julho.xls")
        val plantaoFile = File(externalDir, "Relatorio-PlantaoCOSI.xls")
        assumeTrue("Fixture de escala não encontrado em ${scaleFile.absolutePath}", scaleFile.exists())
        assumeTrue("Fixture de plantão não encontrado em ${plantaoFile.absolutePath}", plantaoFile.exists())

        val preview = buildLocalFixturePreview(
            scaleFile = scaleFile,
            plantaoFile = plantaoFile,
            teamId = "soc",
            teamName = "SOC"
        )
        Log.i(
            Tag,
            "preview scheduleMembers=${preview.schedule.members.size} " +
                "scheduleAssignments=${preview.schedule.assignments.size} " +
                "onCallAssignments=${preview.onCall.assignments.size} " +
                "scheduleErrors=${preview.schedule.errors} onCallErrors=${preview.onCall.errors}"
        )

        val writer = ScheduleImportPreviewWriter()
        val scheduleJob = writer.saveSchedulePreview(preview.schedule, importedBy = "smoke-test@local")
        val onCallJob = writer.saveOnCallPreview(preview.onCall, importedBy = "smoke-test@local")

        assertPreviewReadyOrActivePeriodGuard(
            label = "schedule",
            result = scheduleJob,
            previewAssignmentsCount = preview.schedule.assignments.size
        )
        assertPreviewReadyOrActivePeriodGuard(
            label = "onCall",
            result = onCallJob,
            previewAssignmentsCount = preview.onCall.assignments.size
        )
    }

    private fun assertPreviewReadyOrActivePeriodGuard(
        label: String,
        result: Result<ImportJob>,
        previewAssignmentsCount: Int
    ) {
        result.fold(
            onSuccess = { job ->
                Log.i(
                    Tag,
                    "$label jobStatus=${job.status} " +
                        "jobAssignments=${job.createdAssignmentsCount} " +
                        "previewAssignments=$previewAssignmentsCount"
                )
                assertEquals(ImportJobStatus.PREVIEW_READY, job.status)
            },
            onFailure = { error ->
                Log.i(Tag, "$label failed: ${error.message}", error)
                if (error.message?.contains("período ativo", ignoreCase = true) == true) {
                    return
                }
                fail("$label falhou ao gravar preview: ${error.message}")
            }
        )
    }

    private companion object {
        const val Tag = "SchedulePreviewWriterSmoke"
    }
}

package br.com.leorvergani.escalasoc.data.schedule.importer

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalFixtureImportPreview(
    val schedule: ScheduleImportPreview,
    val onCall: OnCallImportPreview
)

suspend fun buildLocalFixturePreview(
    scaleFile: File,
    plantaoFile: File,
    teamId: String = "soc",
    teamName: String = "SOC"
): LocalFixtureImportPreview = withContext(Dispatchers.IO) {
    val schedule = ScheduleImportConverter().convert(
        file = scaleFile,
        fileName = scaleFile.name,
        extension = scaleFile.extension,
        teamId = teamId,
        teamName = teamName
    )
    val onCall = OnCallImportConverter().convert(
        file = plantaoFile,
        extension = plantaoFile.extension,
        sourceFileName = plantaoFile.name,
        teamId = teamId,
        teamName = teamName
    )
    LocalFixtureImportPreview(schedule, onCall)
}

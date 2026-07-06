package br.com.leorvergani.escalasoc.data.schedule.importer

import br.com.leorvergani.escalasoc.data.schedule.Member
import br.com.leorvergani.escalasoc.data.schedule.OnCallAssignment
import br.com.leorvergani.escalasoc.data.schedule.OnCallPeriod
import br.com.leorvergani.escalasoc.data.schedule.ScheduleAssignment
import br.com.leorvergani.escalasoc.data.schedule.SchedulePeriod

data class ScheduleImportPreview(
    val teamId: String,
    val teamName: String,
    val sourceFileName: String,
    val period: SchedulePeriod?,
    val members: List<Member>,
    val assignments: List<ScheduleAssignment>,
    val warnings: List<String>,
    val errors: List<String>
)

data class OnCallImportPreview(
    val teamId: String,
    val teamName: String,
    val sourceFileName: String,
    val period: OnCallPeriod?,
    val assignments: List<OnCallAssignment>,
    val warnings: List<String>,
    val errors: List<String>
)

package br.com.leorvergani.escalasoc.data.schedule

interface ScheduleRepository {
    suspend fun listWorkPatterns(teamId: String): Result<List<WorkPattern>>

    suspend fun getWorkPatternById(teamId: String, patternId: String): Result<WorkPattern?>

    suspend fun upsertWorkPattern(pattern: WorkPattern): Result<Unit>

    suspend fun listShiftDefinitions(teamId: String): Result<List<ShiftDefinition>>

    suspend fun upsertShiftDefinition(shift: ShiftDefinition): Result<Unit>

    suspend fun listSchedulePeriods(teamId: String): Result<List<SchedulePeriod>>

    suspend fun getActiveSchedulePeriod(teamId: String): Result<SchedulePeriod?>

    suspend fun upsertSchedulePeriod(period: SchedulePeriod): Result<Unit>

    suspend fun listScheduleAssignments(teamId: String, periodId: String): Result<List<ScheduleAssignment>>

    suspend fun listScheduleAssignmentsForMember(
        teamId: String,
        periodId: String,
        memberId: String
    ): Result<List<ScheduleAssignment>>

    suspend fun upsertScheduleAssignment(assignment: ScheduleAssignment): Result<Unit>
}

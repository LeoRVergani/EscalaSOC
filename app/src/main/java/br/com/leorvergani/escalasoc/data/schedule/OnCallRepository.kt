package br.com.leorvergani.escalasoc.data.schedule

interface OnCallRepository {
    suspend fun listOnCallPeriods(teamId: String): Result<List<OnCallPeriod>>

    suspend fun getActiveOnCallPeriod(teamId: String): Result<OnCallPeriod?>

    suspend fun upsertOnCallPeriod(period: OnCallPeriod): Result<Unit>

    suspend fun listOnCallAssignments(teamId: String, periodId: String): Result<List<OnCallAssignment>>

    suspend fun upsertOnCallAssignment(assignment: OnCallAssignment): Result<Unit>
}

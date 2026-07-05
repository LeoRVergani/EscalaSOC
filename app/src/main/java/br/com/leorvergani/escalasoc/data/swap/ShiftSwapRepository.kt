package br.com.leorvergani.escalasoc.data.swap

interface ShiftSwapRepository {
    suspend fun createRequest(request: ShiftSwapRequest): Result<ShiftSwapRequest>

    suspend fun acceptByTarget(id: String): Result<ShiftSwapRequest>

    suspend fun refuseByTarget(id: String): Result<ShiftSwapRequest>

    suspend fun approveByCoordinator(
        id: String,
        coordinatorEmail: String,
        coordinatorName: String?
    ): Result<ShiftSwapRequest>

    suspend fun rejectByCoordinator(
        id: String,
        coordinatorEmail: String,
        coordinatorName: String?,
        rejectReason: String?
    ): Result<ShiftSwapRequest>

    suspend fun cancelByRequester(id: String): Result<ShiftSwapRequest>

    suspend fun listSentByEmail(email: String): Result<List<ShiftSwapRequest>>

    suspend fun listReceivedByEmail(email: String): Result<List<ShiftSwapRequest>>

    suspend fun listAwaitingCoordinator(): Result<List<ShiftSwapRequest>>
}

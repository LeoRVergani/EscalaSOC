package br.com.leorvergani.escalasoc.data.swap

import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class ShiftSwapStatus {
    RASCUNHO_LOCAL,
    PENDENTE_TECNICO_DESTINO,
    RECUSADA_TECNICO_DESTINO,
    AGUARDANDO_COORDENADOR,
    APROVADA_COORDENADOR,
    RECUSADA_COORDENADOR,
    CANCELADA_SOLICITANTE,
    EXPIRADA
}

data class ShiftSwapShiftSummary(
    val date: LocalDate,
    val shiftType: ShiftType,
    val label: String,
    val startTime: LocalTime?,
    val endTime: LocalTime?
)

data class ShiftSwapParticipant(
    val email: String,
    val displayName: String?,
    val scaleName: String?
)

data class ShiftSwapRequest(
    val id: String,
    val requester: ShiftSwapParticipant,
    val target: ShiftSwapParticipant,
    val requesterShift: ShiftSwapShiftSummary,
    val targetShift: ShiftSwapShiftSummary,
    val status: ShiftSwapStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val targetRespondedAt: Instant?,
    val coordinatorRespondedAt: Instant?,
    val coordinatorEmail: String?,
    val coordinatorName: String?,
    val rejectReason: String?,
    val notes: String?,
    val sourceScalePeriod: String?,
    val sourceScaleVersionOrImportDate: String?,
    val teamId: String? = null,
    val teamName: String? = null
)

fun ShiftSwapStatus.validNextStatuses(): Set<ShiftSwapStatus> = when (this) {
    ShiftSwapStatus.RASCUNHO_LOCAL -> setOf(ShiftSwapStatus.PENDENTE_TECNICO_DESTINO)
    ShiftSwapStatus.PENDENTE_TECNICO_DESTINO -> setOf(
        ShiftSwapStatus.RECUSADA_TECNICO_DESTINO,
        ShiftSwapStatus.AGUARDANDO_COORDENADOR,
        ShiftSwapStatus.CANCELADA_SOLICITANTE
    )
    ShiftSwapStatus.AGUARDANDO_COORDENADOR -> setOf(
        ShiftSwapStatus.APROVADA_COORDENADOR,
        ShiftSwapStatus.RECUSADA_COORDENADOR
    )
    ShiftSwapStatus.RECUSADA_TECNICO_DESTINO,
    ShiftSwapStatus.APROVADA_COORDENADOR,
    ShiftSwapStatus.RECUSADA_COORDENADOR,
    ShiftSwapStatus.CANCELADA_SOLICITANTE,
    ShiftSwapStatus.EXPIRADA -> emptySet()
}

fun ShiftSwapStatus.canTransitionTo(nextStatus: ShiftSwapStatus): Boolean {
    return nextStatus in validNextStatuses()
}

val ShiftSwapStatus.isFinalStatus: Boolean
    get() = validNextStatuses().isEmpty()

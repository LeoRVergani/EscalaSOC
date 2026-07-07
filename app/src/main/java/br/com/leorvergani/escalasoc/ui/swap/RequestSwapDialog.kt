package br.com.leorvergani.escalasoc.ui.swap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.parser.DayShiftsReader
import br.com.leorvergani.escalasoc.data.demo.DemoTeam
import br.com.leorvergani.escalasoc.data.demo.DemoUser
import br.com.leorvergani.escalasoc.data.schedule.ActiveScheduleGateway
import br.com.leorvergani.escalasoc.data.schedule.AssignmentType
import br.com.leorvergani.escalasoc.data.session.LoggedScheduleState
import br.com.leorvergani.escalasoc.data.session.LoggedScheduleSyncCoordinator
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.session.validCollaborators
import br.com.leorvergani.escalasoc.data.swap.FirestoreShiftSwapRepository
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapParticipant
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapRepository
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapRequest
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapShiftSummary
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapStatus
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.CollaboratorAvatar
import br.com.leorvergani.escalasoc.ui.components.CollaboratorChip
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import java.io.File
import java.time.Instant
import java.time.LocalTime
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class RequestSwapStep {
    SELECT_COLLEAGUE,
    CONFIRM,
    SENT
}

@Composable
fun RequestSwapDialog(day: ShiftDay, onDismiss: () -> Unit) {
    val repository: ShiftSwapRepository = remember { FirestoreShiftSwapRepository() }
    val scope = rememberCoroutineScope()
    val syncState = LoggedScheduleSyncCoordinator.state
    val activeScale = syncState.scale ?: ScaleSession.lastParseResult
    val selectedCollaborator = (syncState.scaleName ?: activeScale?.selectedCollaborator ?: ScaleSession.selectedCollaborator)
        ?.trim()
        .orEmpty()
    val colleagues = remember(selectedCollaborator, activeScale) {
        activeScale
            ?.validCollaborators()
            .orEmpty()
            .filterNot { it.trim().equals(selectedCollaborator, ignoreCase = true) }
    }
    var selectedColleague by remember { mutableStateOf<String?>(null) }
    var step by remember { mutableStateOf(RequestSwapStep.SELECT_COLLEAGUE) }
    var sending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun sendRequest() {
        val colleague = selectedColleague?.trim().orEmpty()
        if (colleague.isBlank() || sending) return

        sending = true
        errorMessage = null
        scope.launch {
            val persistedPath = ScaleSession.persistedFilePath
            val extension = ScaleSession.fileExtension
            val firebaseTargetShiftType = syncState.shiftTypeFor(colleague = colleague, date = day.date)
            val targetShiftType = firebaseTargetShiftType ?: if (persistedPath == null || extension == null) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    DayShiftsReader()
                        .readShiftsForDate(File(persistedPath), extension, day.date)
                        .firstShiftTypeFor(colleague)
                }
            }

            if (targetShiftType == null) {
                errorMessage = "Não foi possível identificar o turno de $colleague nesse dia."
                sending = false
                return@launch
            }

            val now = Instant.now()
            val requesterEmail = UserSession.userEmail!!
            val (teamId, teamName) = resolveTeam(syncState, requesterEmail)
            val request = ShiftSwapRequest(
                id = "",
                requester = ShiftSwapParticipant(
                    email = requesterEmail,
                    displayName = UserSession.userDisplayName,
                    scaleName = selectedCollaborator
                ),
                target = ShiftSwapParticipant(
                    email = deriveColleagueEmail(colleague, requesterEmail),
                    displayName = null,
                    scaleName = colleague
                ),
                requesterShift = ShiftSwapShiftSummary(
                    date = day.date,
                    shiftType = day.type,
                    label = day.label,
                    startTime = day.startTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
                    endTime = day.endTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                ),
                targetShift = ShiftSwapShiftSummary(
                    date = day.date,
                    shiftType = targetShiftType,
                    label = targetShiftType.label,
                    startTime = null,
                    endTime = null
                ),
                status = ShiftSwapStatus.PENDENTE_TECNICO_DESTINO,
                createdAt = now,
                updatedAt = now,
                targetRespondedAt = null,
                coordinatorRespondedAt = null,
                coordinatorEmail = null,
                coordinatorName = null,
                rejectReason = null,
                notes = null,
                sourceScalePeriod = activeScale?.fileName,
                sourceScaleVersionOrImportDate = syncState.lastSyncAt?.toString(),
                teamId = teamId,
                teamName = teamName
            )

            val result = withContext(Dispatchers.IO) {
                repository.createRequest(request)
            }
            sending = false
            result.fold(
                onSuccess = { step = RequestSwapStep.SENT },
                onFailure = { errorMessage = "Não foi possível enviar a solicitação. Tente novamente." }
            )
        }
    }

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        containerColor = SocSurface,
        titleContentColor = SocOnSurface,
        textContentColor = SocOnSurfaceVariant,
        title = {
            Text("Solicitar troca", style = MaterialTheme.typography.titleLarge, color = SocOnSurface)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    !UserSession.isLoggedIn -> Text(
                        "Entre com sua conta corporativa para solicitar troca.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SocOnSurfaceVariant
                    )
                    selectedCollaborator.isBlank() -> Text(
                        "Selecione seu nome na escala antes de solicitar troca.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SocOnSurfaceVariant
                    )
                    colleagues.isEmpty() -> Text(
                        "Nenhum colega disponível para troca.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SocOnSurfaceVariant
                    )
                    step == RequestSwapStep.SENT -> Text(
                        "Solicitação enviada.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SocOnSurface
                    )
                    step == RequestSwapStep.CONFIRM -> {
                        val colleague = selectedColleague.orEmpty()
                        Text(
                            "Você quer solicitar troca deste turno com $colleague?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SocOnSurface
                        )
                        if (sending) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SocPrimary, strokeWidth = 2.dp)
                                Text("Enviando...", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    else -> {
                        CurrentCollaboratorCard(selectedCollaborator)
                        colleagues.chunked(2).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { colleague ->
                                    CollaboratorChip(
                                        text = colleague,
                                        selected = colleague == selectedColleague,
                                        onClick = {
                                            selectedColleague = colleague
                                            step = RequestSwapStep.CONFIRM
                                            errorMessage = null
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                errorMessage?.let { message ->
                    Text(
                        message,
                        color = AlertCritical,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            when {
                !UserSession.isLoggedIn || selectedCollaborator.isBlank() || colleagues.isEmpty() || step == RequestSwapStep.SENT -> {
                    TextButton(onClick = onDismiss, enabled = !sending) {
                        Text("Fechar", color = SocPrimary)
                    }
                }
                step == RequestSwapStep.CONFIRM -> {
                    Button(
                        onClick = { sendRequest() },
                        enabled = !sending,
                        colors = ButtonDefaults.buttonColors(containerColor = SocPrimary)
                    ) {
                        Text(if (sending) "Enviando..." else "Enviar solicitação")
                    }
                }
            }
        },
        dismissButton = {
            if (UserSession.isLoggedIn && selectedCollaborator.isNotBlank() && colleagues.isNotEmpty() && step == RequestSwapStep.CONFIRM) {
                TextButton(
                    onClick = {
                        step = RequestSwapStep.SELECT_COLLEAGUE
                        selectedColleague = null
                        errorMessage = null
                    },
                    enabled = !sending
                ) {
                    Text("Cancelar", color = SocPrimary)
                }
            }
        }
    )
}

private fun LoggedScheduleState.shiftTypeFor(colleague: String, date: java.time.LocalDate): ShiftType? {
    return scheduleAssignments
        .firstOrNull { assignment ->
            assignment.date == date &&
                assignment.assignmentType == AssignmentType.WORK_SHIFT &&
                assignment.scaleName.trim().equals(colleague.trim(), ignoreCase = true)
        }
        ?.let { assignment -> ActiveScheduleGateway.run { assignment.resolveShiftType() } }
}

@Composable
private fun CurrentCollaboratorCard(selectedCollaborator: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SocSurfaceElevated,
        border = BorderStroke(1.dp, SocOutline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CollaboratorAvatar(initials = selectedCollaborator.initials(), modifier = Modifier.size(44.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Atual", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
                Text(
                    selectedCollaborator,
                    style = MaterialTheme.typography.titleMedium,
                    color = SocOnSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    Spacer(Modifier.height(2.dp))
}

private fun Map<ShiftType, List<String>>.firstShiftTypeFor(colleague: String): ShiftType? {
    return entries.firstOrNull { (_, names) ->
        names.any { it.trim().equals(colleague.trim(), ignoreCase = true) }
    }?.key
}

private fun deriveColleagueEmail(colleague: String, requesterEmail: String): String {
    val domain = requesterEmail.substringAfter("@")
    val localPart = colleague.lowercase(Locale.ROOT).replace(Regex("""\s+"""), "")
    // Simplificacao desta fase: nomes da escala parecem seguir o padrao do e-mail corporativo.
    // Uma fase futura pode trocar isso por um diretorio real de usuarios.
    return "$localPart@$domain"
}

private fun resolveDemoOrFallbackTeam(email: String): Pair<String, String> {
    val isDemoUser = DemoUser.entries.any { demoUser ->
        demoUser.email.equals(email.trim(), ignoreCase = true)
    }
    return if (isDemoUser) {
        DemoTeam.teamId to DemoTeam.teamName
    } else {
        "soc" to "SOC"
    }
}

private fun resolveTeam(state: LoggedScheduleState, email: String): Pair<String, String> {
    val teamId = state.teamId?.takeIf { it.isNotBlank() }
    if (teamId != null) {
        return teamId to (state.team?.teamName?.takeIf { it.isNotBlank() } ?: teamId.uppercase(Locale.ROOT))
    }
    return resolveDemoOrFallbackTeam(email)
}

private fun String.initials(): String {
    val clean = trim()
    if (clean.isBlank()) return "AS"
    val parts = clean.split('.', '_', '-', ' ').filter { it.isNotBlank() }
    return if (parts.size >= 2) {
        parts.take(2).joinToString("") { it.first().uppercaseChar().toString() }
    } else {
        clean.take(2).uppercase()
    }
}

package br.com.leorvergani.escalasoc.ui.swap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.swap.FirestoreShiftSwapRepository
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapRepository
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapParticipant
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapRequest
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapShiftSummary
import br.com.leorvergani.escalasoc.data.swap.ShiftSwapStatus
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocTertiary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private data class ShiftSwapListState(
    val loading: Boolean = false,
    val items: List<ShiftSwapRequest> = emptyList(),
    val error: String? = null
)

private enum class ShiftSwapSection {
    RECEIVED,
    SENT
}

@Composable
fun ShiftSwapScreen(onBack: () -> Unit) {
    ScreenContainer {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = SocOnSurface)
            }
            Spacer(Modifier.width(4.dp))
            Text("Trocas de escala", style = MaterialTheme.typography.titleLarge, color = SocOnBackground, fontWeight = FontWeight.Bold)
        }

        if (!UserSession.isLoggedIn) {
            SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
                Text(
                    "Entre com sua conta corporativa para ver suas solicitações.",
                    color = SocOnSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            return@ScreenContainer
        }

        val email = UserSession.userEmail.orEmpty().trim().lowercase()
        val repository: ShiftSwapRepository = remember { FirestoreShiftSwapRepository() }
        val scope = rememberCoroutineScope()
        var receivedState by remember { mutableStateOf(ShiftSwapListState()) }
        var sentState by remember { mutableStateOf(ShiftSwapListState()) }
        var actionInProgressId by remember { mutableStateOf<String?>(null) }
        var actionError by remember { mutableStateOf<String?>(null) }

        fun loadReceivedRequests() {
            if (email.isBlank()) return
            receivedState = receivedState.copy(loading = true, error = null)
            scope.launch {
                val receivedResult = repository.listReceivedByEmail(email)
                receivedState = receivedResult.fold(
                    onSuccess = { ShiftSwapListState(items = it) },
                    onFailure = { receivedState.copy(loading = false, error = "Não foi possível carregar suas solicitações.") }
                )
            }
        }

        fun loadSentRequests() {
            if (email.isBlank()) return
            sentState = sentState.copy(loading = true, error = null)
            scope.launch {
                val sentResult = repository.listSentByEmail(email)
                sentState = sentResult.fold(
                    onSuccess = { ShiftSwapListState(items = it) },
                    onFailure = { sentState.copy(loading = false, error = "Não foi possível carregar suas solicitações.") }
                )
            }
        }

        fun reloadRequests() {
            loadReceivedRequests()
            loadSentRequests()
        }

        fun runAction(request: ShiftSwapRequest, action: suspend ShiftSwapRepository.(String) -> Result<ShiftSwapRequest>) {
            actionError = null
            actionInProgressId = request.id
            scope.launch {
                val result = repository.action(request.id)
                actionInProgressId = null
                result.fold(
                    onSuccess = { reloadRequests() },
                    onFailure = { actionError = "Não foi possível concluir a ação. Tente novamente." }
                )
            }
        }

        LaunchedEffect(email) {
            reloadRequests()
        }

        actionError?.let { message ->
            SocCard(borderColor = AlertCritical.copy(alpha = 0.35f), containerColor = SocSurface.copy(alpha = 0.88f)) {
                Text(message, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }

        ShiftSwapSectionCard(
            title = "Recebidos",
            state = receivedState,
            emptyMessage = "Nenhuma solicitação recebida.",
            onRetry = { loadReceivedRequests() }
        ) { request ->
            ShiftSwapRequestCard(
                request = request,
                section = ShiftSwapSection.RECEIVED,
                actionInProgress = actionInProgressId == request.id,
                onAccept = { runAction(request, ShiftSwapRepository::acceptByTarget) },
                onRefuse = { runAction(request, ShiftSwapRepository::refuseByTarget) },
                onCancel = {}
            )
        }

        ShiftSwapSectionCard(
            title = "Enviados",
            state = sentState,
            emptyMessage = "Nenhuma solicitação enviada.",
            onRetry = { loadSentRequests() }
        ) { request ->
            ShiftSwapRequestCard(
                request = request,
                section = ShiftSwapSection.SENT,
                actionInProgress = actionInProgressId == request.id,
                onAccept = {},
                onRefuse = {},
                onCancel = { runAction(request, ShiftSwapRepository::cancelByRequester) }
            )
        }
    }
}

@Composable
private fun ShiftSwapSectionCard(
    title: String,
    state: ShiftSwapListState,
    emptyMessage: String,
    onRetry: () -> Unit,
    itemContent: @Composable (ShiftSwapRequest) -> Unit
) {
    Text(title, color = SocOnSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

    when {
        state.loading -> {
            SocCard(borderColor = SocOutline.copy(alpha = 0.30f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SocPrimary, strokeWidth = 2.dp)
                    Text("Carregando solicitações...", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        state.error != null -> {
            SocCard(borderColor = AlertCritical.copy(alpha = 0.35f)) {
                Text(state.error, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onRetry) {
                    Text("Tentar de novo", color = SocPrimary)
                }
            }
        }
        state.items.isEmpty() -> {
            SocCard(borderColor = SocOutline.copy(alpha = 0.30f)) {
                Text(emptyMessage, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        else -> {
            state.items.forEach { request -> itemContent(request) }
        }
    }
}

@Composable
private fun ShiftSwapRequestCard(
    request: ShiftSwapRequest,
    section: ShiftSwapSection,
    actionInProgress: Boolean,
    onAccept: () -> Unit,
    onRefuse: () -> Unit,
    onCancel: () -> Unit
) {
    val otherName = when (section) {
        ShiftSwapSection.RECEIVED -> request.requester.displayNameOrEmail()
        ShiftSwapSection.SENT -> request.target.displayNameOrEmail()
    }
    val statusText = request.status.toDisplayText()
    val createdAtText = request.createdAt.toCreatedAtText()
    val firstShiftText = when (section) {
        ShiftSwapSection.RECEIVED -> "Seu turno: ${request.targetShift.toShortText()}"
        ShiftSwapSection.SENT -> "Seu turno: ${request.requesterShift.toShortText()}"
    }
    val secondShiftText = when (section) {
        ShiftSwapSection.RECEIVED -> "Turno de $otherName: ${request.requesterShift.toShortText()}"
        ShiftSwapSection.SENT -> "Turno de $otherName: ${request.targetShift.toShortText()}"
    }

    SocCard(borderColor = SocPrimary.copy(alpha = 0.24f), containerColor = SocSurface.copy(alpha = 0.88f)) {
        Text(otherName, color = SocOnSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(firstShiftText, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(secondShiftText, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("Time: ${request.teamName ?: "Não identificado"}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text("Status: $statusText", color = SocTertiary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        Text("Criada em: $createdAtText", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)

        if (request.status == ShiftSwapStatus.PENDENTE_TECNICO_DESTINO) {
            when (section) {
                ShiftSwapSection.RECEIVED -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onAccept,
                            enabled = !actionInProgress,
                            colors = ButtonDefaults.buttonColors(containerColor = SocPrimary)
                        ) {
                            Text(if (actionInProgress) "Enviando..." else "Aceitar")
                        }
                        TextButton(onClick = onRefuse, enabled = !actionInProgress) {
                            Text("Recusar", color = SocPrimary)
                        }
                    }
                }
                ShiftSwapSection.SENT -> {
                    TextButton(onClick = onCancel, enabled = !actionInProgress) {
                        Text(if (actionInProgress) "Cancelando..." else "Cancelar", color = SocPrimary)
                    }
                }
            }
        }
    }
}

private fun ShiftSwapStatus.toDisplayText(): String = when (this) {
    ShiftSwapStatus.PENDENTE_TECNICO_DESTINO -> "Aguardando colega"
    ShiftSwapStatus.AGUARDANDO_COORDENADOR -> "Aguardando coordenador"
    ShiftSwapStatus.APROVADA_COORDENADOR -> "Aprovada"
    ShiftSwapStatus.RECUSADA_TECNICO_DESTINO,
    ShiftSwapStatus.RECUSADA_COORDENADOR -> "Recusada"
    ShiftSwapStatus.CANCELADA_SOLICITANTE -> "Cancelada"
    ShiftSwapStatus.RASCUNHO_LOCAL,
    ShiftSwapStatus.EXPIRADA -> "Em andamento"
}

private fun ShiftSwapParticipant.displayNameOrEmail(): String {
    return displayName?.takeIf { it.isNotBlank() }
        ?: email.takeIf { it.isNotBlank() }
        ?: "Colega"
}

private fun ShiftSwapShiftSummary.toShortText(): String {
    return "${label.ifBlank { shiftType.label }}, ${date.format(ShortDateFormatter)}"
}

private fun Instant.toCreatedAtText(): String {
    return atZone(ZoneId.systemDefault()).toLocalDate().format(CreatedAtFormatter)
}

private val ShortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val CreatedAtFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

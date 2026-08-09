package br.com.leorvergani.escalasoc.ui.trocas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.trocas.AlertasHipoteticosTroca
import br.com.leorvergani.escalasoc.data.trocas.SolicitacaoTroca
import br.com.leorvergani.escalasoc.data.trocas.StatusTroca
import br.com.leorvergani.escalasoc.data.trocas.TrocasCoordinator
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.SocPremiumBackground
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocTertiary
import kotlinx.coroutines.launch

/**
 * Detalhe de uma troca — resposta do colega (seção 31), decisão do gestor
 * (seção 32) ou só consulta (histórico/solicitante aguardando). Uma única
 * tela cobre os três papéis porque a troca é o mesmo documento para todos —
 * só os botões disponíveis mudam conforme `meuLogin`/`souGestor`/`status`.
 */
@Composable
fun TrocaDetalheDialog(
    troca: SolicitacaoTroca,
    coordinator: TrocasCoordinator,
    meuLogin: String?,
    souGestor: Boolean,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var trocaAtual by remember(troca.trocaId) { mutableStateOf(troca) }
    var carregando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var motivoRecusa by remember { mutableStateOf("") }
    var mostrarRecusaGestor by remember { mutableStateOf(false) }
    var mostrarRecusaColega by remember { mutableStateOf(false) }
    var concluido by remember { mutableStateOf(false) }
    var mensagemConcluido by remember { mutableStateOf("") }
    var alertasHipoteticos by remember(troca.trocaId) { mutableStateOf<AlertasHipoteticosTroca?>(null) }

    LaunchedEffect(troca.trocaId) {
        coordinator.buscarTroca(troca.trocaId).onSuccess { atualizada ->
            if (atualizada != null) trocaAtual = atualizada
        }
    }

    LaunchedEffect(troca.trocaId, souGestor) {
        if (souGestor && troca.status == StatusTroca.PENDENTE_GESTOR) {
            alertasHipoteticos = coordinator.calcularAlertasHipoteticos(troca).getOrNull()
        }
    }

    val souSolicitante = trocaAtual.solicitanteLogin == meuLogin
    val souDestinatario = trocaAtual.destinatarioLogin == meuLogin

    fun executar(mensagemSucesso: String, acao: suspend () -> Result<Unit>) {
        if (carregando) return
        carregando = true
        erro = null
        scope.launch {
            val resultado = acao()
            carregando = false
            resultado.fold(
                onSuccess = { concluido = true; mensagemConcluido = mensagemSucesso },
                onFailure = { erro = it.message ?: "Não foi possível concluir a ação." }
            )
        }
    }

    SocPremiumBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = SocOnSurface)
                }
                Text("Detalhe da troca", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
            }

            if (concluido) {
                SocCard(borderColor = SocTertiary.copy(alpha = 0.4f)) {
                    Text(mensagemConcluido, color = SocOnSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onDismiss) { Text("Fechar", color = SocPrimary) }
                return@Column
            }

            SocCard(borderColor = SocPrimary.copy(alpha = 0.3f)) {
                Text(formatarDataCurta(trocaAtual.data), color = SocOnSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                ComparacaoTurnoLinha("Solicitante", trocaAtual.solicitanteNome, trocaAtual.turnoSolicitanteAntes, trocaAtual.horarioSolicitanteAntes)
                ComparacaoTurnoLinha("Destinatário", trocaAtual.destinatarioNome, trocaAtual.turnoDestinatarioAntes, trocaAtual.horarioDestinatarioAntes)
                trocaAtual.mensagemSolicitante?.takeIf { it.isNotBlank() }?.let {
                    Text("Mensagem: $it", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                trocaAtual.motivoRecusa?.takeIf { it.isNotBlank() }?.let {
                    Text("Motivo da recusa: $it", color = AlertCritical, style = MaterialTheme.typography.bodySmall)
                }
                Text("Status: ${trocaAtual.status.rotulo()}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }

            erro?.let {
                Text(it, color = AlertCritical, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }

            // Resposta do colega convidado (seção 31)
            if (souDestinatario && trocaAtual.status == StatusTroca.PENDENTE_USUARIO) {
                if (mostrarRecusaColega) {
                    OutlinedTextField(
                        value = motivoRecusa,
                        onValueChange = { motivoRecusa = it },
                        label = { Text("Motivo (opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = { mostrarRecusaColega = false }, enabled = !carregando) { Text("Voltar", color = SocPrimary) }
                        Button(
                            onClick = { executar("Solicitação recusada.") { coordinator.responder(trocaAtual.trocaId, aceitar = false, motivoRecusa = motivoRecusa) } },
                            enabled = !carregando,
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCritical, contentColor = SocOnPrimary)
                        ) { Text("Confirmar recusa") }
                    }
                } else {
                    Text(
                        "Ao aceitar, ainda falta a aprovação do gestor — a escala não muda ainda.",
                        color = SocOnSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = { mostrarRecusaColega = true }, enabled = !carregando) { Text("Recusar", color = AlertCritical) }
                        Button(
                            onClick = { executar("Solicitação aceita.") { coordinator.responder(trocaAtual.trocaId, aceitar = true) } },
                            enabled = !carregando,
                            colors = ButtonDefaults.buttonColors(containerColor = SocPrimary, contentColor = SocOnPrimary)
                        ) {
                            if (carregando) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SocOnPrimary, strokeWidth = 2.dp)
                            else Text("Aceitar")
                        }
                    }
                }
            }

            // Cancelamento pelo solicitante enquanto ainda for permitido
            if (souSolicitante && (trocaAtual.status == StatusTroca.PENDENTE_USUARIO || trocaAtual.status == StatusTroca.PENDENTE_GESTOR)) {
                TextButton(onClick = { executar("Solicitação cancelada.") { coordinator.cancelar(trocaAtual.trocaId) } }, enabled = !carregando) {
                    Text("Cancelar solicitação", color = AlertCritical)
                }
            }

            // Decisão do gestor (seção 32-33)
            if (souGestor && trocaAtual.status == StatusTroca.PENDENTE_GESTOR) {
                HorizontalDivider(color = SocOutline.copy(alpha = 0.2f))
                Text("Aprovação do gestor", style = MaterialTheme.typography.titleSmall, color = SocOnSurface, fontWeight = FontWeight.SemiBold)
                alertasHipoteticos?.takeIf { it.temAlertas }?.let { alertas ->
                    SocCard(borderColor = AlertCritical.copy(alpha = 0.4f), containerColor = AlertCritical.copy(alpha = 0.08f)) {
                        Text(
                            "Impacto hipotético se esta troca for aprovada (só informativo — não impede a aprovação):",
                            color = SocOnSurface,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        alertas.alertasSolicitante.forEach { alerta ->
                            Text("${trocaAtual.solicitanteNome}: ${alerta.title} — ${alerta.message}", color = AlertCritical, style = MaterialTheme.typography.labelSmall)
                        }
                        alertas.alertasDestinatario.forEach { alerta ->
                            Text("${trocaAtual.destinatarioNome}: ${alerta.title} — ${alerta.message}", color = AlertCritical, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (mostrarRecusaGestor) {
                    OutlinedTextField(
                        value = motivoRecusa,
                        onValueChange = { motivoRecusa = it },
                        label = { Text("Motivo da recusa") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = { mostrarRecusaGestor = false }, enabled = !carregando) { Text("Voltar", color = SocPrimary) }
                        Button(
                            onClick = { executar("Solicitação recusada.") { coordinator.gestorRecusar(trocaAtual.trocaId, motivoRecusa) } },
                            enabled = !carregando,
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCritical, contentColor = SocOnPrimary)
                        ) { Text("Confirmar recusa") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = { mostrarRecusaGestor = true }, enabled = !carregando) { Text("Recusar", color = AlertCritical) }
                        Button(
                            onClick = { executar("Troca aprovada e publicada.") { coordinator.gestorAprovar(trocaAtual.trocaId) } },
                            enabled = !carregando,
                            colors = ButtonDefaults.buttonColors(containerColor = SocTertiary, contentColor = SocOnPrimary)
                        ) {
                            if (carregando) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SocOnPrimary, strokeWidth = 2.dp)
                            else Text("Aprovar e publicar")
                        }
                    }
                }
            }

            HorizontalDivider(color = SocOutline.copy(alpha = 0.2f))
            Text("Histórico", style = MaterialTheme.typography.titleSmall, color = SocOnSurface, fontWeight = FontWeight.SemiBold)
            trocaAtual.historico.forEach { evento ->
                Column {
                    Text(evento.descricao, color = SocOnSurface, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(formatarInstanteTroca(evento.em), color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ComparacaoTurnoLinha(papel: String, nome: String, turno: String, horario: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("$papel: $nome", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text("$turno${if (horario.isNotBlank()) " · $horario" else ""}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

package br.com.leorvergani.escalasoc.ui.trocas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.trocas.SeveridadeStatusTroca
import br.com.leorvergani.escalasoc.data.trocas.SolicitacaoTroca
import br.com.leorvergani.escalasoc.data.trocas.StatusTroca
import br.com.leorvergani.escalasoc.data.trocas.TrocasCoordinator
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.AlertWarning
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import br.com.leorvergani.escalasoc.ui.theme.SocTertiary
import kotlinx.coroutines.launch

private enum class TrocasAba(val titulo: String) {
    MINHAS("Minhas"),
    PARA_RESPONDER("Para responder"),
    GESTOR("Gestor"),
    HISTORICO("Histórico")
}

@Composable
fun TrocasScreen(onOpenPlantao: () -> Unit = {}) {
    val coordinator = remember { TrocasCoordinator() }
    val state = coordinator.state
    val scope = rememberCoroutineScope()
    var abaSelecionada by remember { mutableStateOf(TrocasAba.MINHAS) }
    var showWizard by remember { mutableStateOf(false) }
    var trocaSelecionada by remember { mutableStateOf<SolicitacaoTroca?>(null) }

    LaunchedEffect(UserSession.userEmail) {
        coordinator.iniciar()
    }
    DisposableEffect(Unit) {
        onDispose { coordinator.pararListeners() }
    }

    if (showWizard && !state.carregando && state.erro == null) {
        NovaSolicitacaoTrocaWizard(
            coordinator = coordinator,
            onDismiss = { showWizard = false },
            onEnviado = { showWizard = false }
        )
        return
    }

    trocaSelecionada?.let { troca ->
        TrocaDetalheDialog(
            troca = troca,
            coordinator = coordinator,
            meuLogin = state.login,
            souGestor = state.ehGestor,
            onDismiss = { trocaSelecionada = null }
        )
        return
    }

    var mensagemNotificacao by remember { mutableStateOf<String?>(null) }

    fun abrirNotificacao(notificacao: br.com.leorvergani.escalasoc.data.trocas.NotificacaoTroca) {
        scope.launch { coordinator.marcarNotificacaoComoLida(notificacao.id) }
        val existente = (state.minhasTrocas + state.trocasGestor).firstOrNull { it.trocaId == notificacao.trocaId }
        if (existente != null) {
            trocaSelecionada = existente
            return
        }
        scope.launch {
            val troca = coordinator.buscarTroca(notificacao.trocaId).getOrNull()
            if (troca != null) {
                trocaSelecionada = troca
            } else {
                mensagemNotificacao = "Troca não encontrada ou ainda carregando."
            }
        }
    }

    ScreenContainer {
        PremiumHeader(onOpenPlantao = onOpenPlantao)
        Text("Trocas de escala", style = MaterialTheme.typography.titleLarge, color = SocOnSurface, fontWeight = FontWeight.Bold)
        Text(
            "Peça e responda trocas de turno — a aprovação final é sempre do gestor.",
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant
        )

        val naoLidas = state.notificacoes.filter { it.lidaEm == null }
        if (naoLidas.isNotEmpty()) {
            SocCard(borderColor = SocPrimary.copy(alpha = 0.3f)) {
                Text("Notificações", color = SocOnSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                naoLidas.forEach { notificacao ->
                    Surface(onClick = { abrirNotificacao(notificacao) }, color = androidx.compose.ui.graphics.Color.Transparent) {
                        Text(notificacao.mensagem, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        }
        mensagemNotificacao?.let {
            Text(it, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }

        when {
            state.carregando -> TrocasLoadingCard()
            state.erro != null -> TrocasErrorCard(state.erro)
            else -> {
                Button(
                    onClick = { showWizard = true },
                    shape = PremiumShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = SocPrimary, contentColor = SocOnPrimary)
                ) {
                    Text("Nova solicitação")
                }

                val abasVisiveis = TrocasAba.entries.filter { it != TrocasAba.GESTOR || state.ehGestor }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    abasVisiveis.forEach { aba ->
                        val contagem = when (aba) {
                            TrocasAba.MINHAS -> state.abaMinhas.size
                            TrocasAba.PARA_RESPONDER -> state.abaParaResponder.size
                            TrocasAba.GESTOR -> state.abaGestor.size
                            TrocasAba.HISTORICO -> state.abaHistorico.size
                        }
                        TrocasAbaChip(
                            texto = "${aba.titulo} ($contagem)",
                            selecionado = abaSelecionada == aba,
                            onClick = { abaSelecionada = aba }
                        )
                    }
                }

                val itens = when (abaSelecionada) {
                    TrocasAba.MINHAS -> state.abaMinhas
                    TrocasAba.PARA_RESPONDER -> state.abaParaResponder
                    TrocasAba.GESTOR -> state.abaGestor
                    TrocasAba.HISTORICO -> state.abaHistorico
                }

                if (itens.isEmpty()) {
                    TrocasEmptyCard(abaSelecionada)
                } else {
                    itens.forEach { troca ->
                        TrocaListItem(troca = troca, meuLogin = state.login, onClick = { trocaSelecionada = troca })
                    }
                }
            }
        }
    }
}

@Composable
private fun TrocasLoadingCard() {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.34f), containerColor = SocSurfaceElevated.copy(alpha = 0.88f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SocPrimary, strokeWidth = 2.dp)
            Text("Carregando trocas...", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TrocasErrorCard(mensagem: String) {
    SocCard(borderColor = AlertCritical.copy(alpha = 0.35f)) {
        Text(mensagem, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TrocasEmptyCard(aba: TrocasAba) {
    val mensagem = when (aba) {
        TrocasAba.MINHAS -> "Você ainda não solicitou nenhuma troca."
        TrocasAba.PARA_RESPONDER -> "Nenhuma solicitação aguardando sua resposta."
        TrocasAba.GESTOR -> "Nenhuma troca aguardando aprovação."
        TrocasAba.HISTORICO -> "Nenhuma troca concluída ou encerrada."
    }
    SocCard(borderColor = SocOutline.copy(alpha = 0.30f)) {
        Text(mensagem, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TrocasAbaChip(texto: String, selecionado: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PremiumShapes.chip,
        color = if (selecionado) SocPrimary.copy(alpha = 0.20f) else SocSurface.copy(alpha = 0.6f),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selecionado) SocPrimary.copy(alpha = 0.6f) else SocOutline.copy(alpha = 0.3f))
    ) {
        Text(
            texto,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            color = if (selecionado) SocPrimary else SocOnSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrocaListItem(troca: SolicitacaoTroca, meuLogin: String?, onClick: () -> Unit) {
    val souSolicitante = troca.solicitanteLogin == meuLogin
    val outroNome = if (souSolicitante) troca.destinatarioNome else troca.solicitanteNome
    val titulo = if (souSolicitante) "Você e $outroNome" else "$outroNome e você"
    val meuTurno = if (souSolicitante) troca.turnoSolicitanteAntes else troca.turnoDestinatarioAntes
    val turnoOutro = if (souSolicitante) troca.turnoDestinatarioAntes else troca.turnoSolicitanteAntes

    SocCard(
        borderColor = statusBorderColor(troca.status.severidade()).copy(alpha = 0.35f),
        containerColor = SocSurface.copy(alpha = 0.88f)
    ) {
        Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                        Text(titulo, color = SocOnSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${formatarDataCurta(troca.data)} · $meuTurno ⇄ $turnoOutro",
                            color = SocOnSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    StatusBadge(status = troca.status)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: StatusTroca) {
    val cor = statusBorderColor(status.severidade())
    Surface(shape = PremiumShapes.chip, color = cor.copy(alpha = 0.18f), border = androidx.compose.foundation.BorderStroke(1.dp, cor.copy(alpha = 0.5f))) {
        Text(
            status.rotulo(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = cor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun statusBorderColor(severidade: SeveridadeStatusTroca) = when (severidade) {
    SeveridadeStatusTroca.SUCCESS -> SocTertiary
    SeveridadeStatusTroca.WARNING -> AlertWarning
    SeveridadeStatusTroca.DANGER -> AlertCritical
    SeveridadeStatusTroca.NEUTRAL -> SocOnSurfaceVariant
}

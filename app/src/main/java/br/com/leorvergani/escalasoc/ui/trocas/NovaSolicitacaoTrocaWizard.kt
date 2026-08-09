package br.com.leorvergani.escalasoc.ui.trocas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.escalaici.ColegaTurnoDia
import br.com.leorvergani.escalasoc.data.escalaici.EscalaIciScheduleMapper
import br.com.leorvergani.escalasoc.data.trocas.LimiteMensagemTroca
import br.com.leorvergani.escalasoc.data.trocas.TrocasCoordinator
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.SocPremiumBackground
import br.com.leorvergani.escalasoc.ui.components.shiftColor
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import kotlinx.coroutines.launch

private enum class PassoWizard { DIA, COLEGA, CONFIRMACAO }

/**
 * Assistente de 3 passos (seção 27-29 da FASE 7K-3E) — mesma experiência
 * funcional do Escala-ICI: escolher o dia, escolher o colega elegível e
 * confirmar, com mensagem opcional limitada a [LimiteMensagemTroca]
 * caracteres. Toda a elegibilidade (dias com jornada, colegas ativos com
 * turno diferente no mesmo dia) vem de [TrocasCoordinator] — esta tela só
 * apresenta as opções já calculadas.
 *
 * [diaPreSelecionado] é usado pelo "Solicitar troca" do calendário
 * (`CalendarScreen`) — abre este MESMO assistente, já no Passo 2, em vez de
 * duplicar o algoritmo de elegibilidade numa tela separada (revisão
 * 7K-3E-R2, seção 8).
 */
@Composable
fun NovaSolicitacaoTrocaWizard(
    coordinator: TrocasCoordinator,
    onDismiss: () -> Unit,
    onEnviado: () -> Unit,
    diaPreSelecionado: String? = null
) {
    val state = coordinator.state
    val scope = rememberCoroutineScope()
    var passo by remember { mutableStateOf(if (diaPreSelecionado != null) PassoWizard.COLEGA else PassoWizard.DIA) }
    var diaEscolhido by remember { mutableStateOf(diaPreSelecionado) }
    var colegaEscolhido by remember { mutableStateOf<ColegaTurnoDia?>(null) }
    var mensagem by remember { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    val diasElegiveis = remember { coordinator.diasElegiveisParaTroca() }
    val colegasElegiveis = remember(diaEscolhido) { diaEscolhido?.let { coordinator.colegasElegiveis(it) }.orEmpty() }

    fun titulo() = when (passo) {
        PassoWizard.DIA -> "Passo 1 de 3"
        PassoWizard.COLEGA -> "Passo 2 de 3"
        PassoWizard.CONFIRMACAO -> "Passo 3 de 3"
    }

    fun enviar() {
        val dia = diaEscolhido ?: return
        val colega = colegaEscolhido ?: return
        if (enviando) return
        enviando = true
        erro = null
        scope.launch {
            val resultado = coordinator.criarSolicitacao(dia, colega.login, mensagem)
            enviando = false
            resultado.fold(
                onSuccess = { onEnviado() },
                onFailure = { erro = it.message ?: "Não foi possível enviar a solicitação." }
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
                IconButton(onClick = {
                    when (passo) {
                        PassoWizard.DIA -> onDismiss()
                        PassoWizard.COLEGA -> if (diaPreSelecionado != null) onDismiss() else passo = PassoWizard.DIA
                        PassoWizard.CONFIRMACAO -> passo = PassoWizard.COLEGA
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = SocOnSurface)
                }
                Column {
                    Text(titulo(), style = MaterialTheme.typography.labelMedium, color = SocOnSurfaceVariant)
                    Text("Nova solicitação de troca", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
                }
            }

            when (passo) {
                PassoWizard.DIA -> {
                    Text("Escolha o seu dia", style = MaterialTheme.typography.titleSmall, color = SocOnSurface, fontWeight = FontWeight.SemiBold)
                    if (diasElegiveis.isEmpty()) {
                        SocCard(borderColor = SocOutline.copy(alpha = 0.3f)) {
                            Text("Nenhum dia com turno de trabalho publicado foi encontrado para troca.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    diasElegiveis.forEach { dataIso ->
                        val dia = state.minhaEscala?.dias?.get(dataIso)
                        val codigo = dia?.codigo.orEmpty()
                        val tipo = dia?.let { state.catalogo[it.codigo] }
                        val inicio = dia?.horaInicio ?: tipo?.horaInicio
                        val fim = dia?.horaFim ?: tipo?.horaFim
                        OpcaoCard(
                            selecionado = diaEscolhido == dataIso,
                            onClick = { diaEscolhido = dataIso; passo = PassoWizard.COLEGA }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TurnoChip(codigo, tipo?.categoria)
                                Text(formatarDataCurta(dataIso), color = SocOnSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                tipo?.descricao ?: codigo,
                                color = SocOnSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (inicio != null && fim != null) {
                                Text("$inicio–$fim", color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                PassoWizard.COLEGA -> {
                    Text("Escolha o colega", style = MaterialTheme.typography.titleSmall, color = SocOnSurface, fontWeight = FontWeight.SemiBold)
                    if (colegasElegiveis.isEmpty()) {
                        SocCard(borderColor = SocOutline.copy(alpha = 0.3f)) {
                            Text("Nenhum colega da equipe tem turno diferente do seu nesse dia.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    colegasElegiveis.forEach { colega ->
                        val tipo = state.catalogo[colega.codigo]
                        OpcaoCard(
                            selecionado = colegaEscolhido?.login == colega.login,
                            onClick = { colegaEscolhido = colega; passo = PassoWizard.CONFIRMACAO }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TurnoChip(colega.codigo, tipo?.categoria)
                                Text(colega.nome, color = SocOnSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            val horario = if (tipo?.horaInicio != null && tipo.horaFim != null) " · ${tipo.horaInicio}–${tipo.horaFim}" else ""
                            Text(
                                "${tipo?.descricao ?: colega.codigo}$horario",
                                color = SocOnSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                PassoWizard.CONFIRMACAO -> {
                    val dia = diaEscolhido.orEmpty()
                    val colega = colegaEscolhido
                    val meuDia = state.minhaEscala?.dias?.get(dia)
                    val meuTipo = meuDia?.let { state.catalogo[it.codigo] }
                    val colegaTipo = colega?.let { state.catalogo[it.codigo] }
                    Text("Confirmar solicitação", style = MaterialTheme.typography.titleSmall, color = SocOnSurface, fontWeight = FontWeight.SemiBold)
                    SocCard(borderColor = SocPrimary.copy(alpha = 0.3f)) {
                        Text(
                            "Você troca ${meuTipo?.descricao ?: meuDia?.codigo.orEmpty()} (${formatarDataCurta(dia)}) com ${colega?.nome.orEmpty()}, que está em ${colegaTipo?.descricao ?: colega?.codigo.orEmpty()}.",
                            color = SocOnSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    OutlinedTextField(
                        value = mensagem,
                        onValueChange = { if (it.length <= LimiteMensagemTroca) mensagem = it },
                        label = { Text("Mensagem (opcional)") },
                        supportingText = { Text("${mensagem.length}/$LimiteMensagemTroca") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    erro?.let {
                        Text(it, color = AlertCritical, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(enabled = !enviando, onClick = { passo = PassoWizard.COLEGA }) {
                            Text("Voltar", color = SocPrimary)
                        }
                        Button(
                            onClick = ::enviar,
                            enabled = !enviando,
                            colors = ButtonDefaults.buttonColors(containerColor = SocPrimary, contentColor = SocOnPrimary)
                        ) {
                            if (enviando) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SocOnPrimary, strokeWidth = 2.dp)
                            } else {
                                Text("Enviar solicitação")
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Pastilha colorida com o código do turno — mesma paleta de `ShiftColors` usada em Hoje/Escala/"Quem trabalha nesse dia" (`EscalaIciScheduleMapper.shiftTypeFor`), nenhuma tabela de cor paralela. */
@Composable
private fun TurnoChip(codigo: String, categoria: String?) {
    val cor = shiftColor(EscalaIciScheduleMapper.shiftTypeFor(codigo, categoria))
    Surface(
        shape = CircleShape,
        color = cor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.4f))
    ) {
        Text(
            codigo,
            color = cor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun OpcaoCard(selecionado: Boolean, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selecionado) SocPrimary.copy(alpha = 0.14f) else SocSurface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (selecionado) SocPrimary.copy(alpha = 0.6f) else SocOutline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), content = content)
    }
}

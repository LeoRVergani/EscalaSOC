package br.com.leorvergani.escalasoc.data.trocas

import br.com.leorvergani.escalasoc.data.escalaici.ColegaTurnoDia
import br.com.leorvergani.escalasoc.data.escalaici.DiaEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.ResolucaoJornada
import br.com.leorvergani.escalasoc.data.escalaici.TipoTurnoEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TurnoMesEscalaIci

/**
 * Porte fiel de `lib/trocasEscala.ts` (Escala-ICI/main) — módulo puro (sem
 * Firestore), mesmo modelo de 7 status, mesmas transições, mesma validação.
 * Android e PWA leem/escrevem os MESMOS documentos em `trocasEscala`/
 * `notificacoesTroca` (FASE 7K-3E, seção 20) — por isso os nomes de campo
 * aqui usam a grafia exata do documento Firestore (`toMap()`/`fromMap()` nos
 * repositórios), não convenções Kotlin.
 */
enum class StatusTroca(val wireValue: String) {
    PENDENTE_USUARIO("PENDENTE_USUARIO"),
    RECUSADA_USUARIO("RECUSADA_USUARIO"),
    CANCELADA_SOLICITANTE("CANCELADA_SOLICITANTE"),
    PENDENTE_GESTOR("PENDENTE_GESTOR"),
    RECUSADA_GESTOR("RECUSADA_GESTOR"),
    APROVADA_PUBLICADA("APROVADA_PUBLICADA"),
    EXPIRADA("EXPIRADA");

    companion object {
        fun fromWire(valor: String?): StatusTroca? = entries.firstOrNull { it.wireValue == valor }
    }
}

enum class AtorTroca(val wireValue: String) {
    SOLICITANTE("SOLICITANTE"),
    DESTINATARIO("DESTINATARIO"),
    GESTOR("GESTOR"),
    SISTEMA("SISTEMA");

    companion object {
        fun fromWire(valor: String?): AtorTroca = entries.firstOrNull { it.wireValue == valor } ?: SISTEMA
    }
}

data class EventoHistoricoTroca(
    val tipo: String,
    val porLogin: String?,
    val porNome: String?,
    val porPerfil: AtorTroca,
    val em: String,
    val descricao: String
)

/** Fotografia dos turnos no momento da criação — usada para detectar escala mudada antes de aprovar. */
data class SnapshotValidacaoTroca(
    val solicitanteDocId: String,
    val destinatarioDocId: String,
    val turnoSolicitanteOriginal: String,
    val turnoDestinatarioOriginal: String
)

data class SolicitacaoTroca(
    val trocaId: String,
    val equipeId: String,
    val competencia: String,

    val solicitanteLogin: String,
    val solicitanteNome: String,
    val destinatarioLogin: String,
    val destinatarioNome: String,

    val data: String,
    val turnoSolicitanteAntes: String,
    val horarioSolicitanteAntes: String,
    val turnoDestinatarioAntes: String,
    val horarioDestinatarioAntes: String,

    val status: StatusTroca,

    val mensagemSolicitante: String?,
    val motivoRecusa: String?,

    val criadoEm: String,
    val atualizadoEm: String,
    val respondidoEm: String?,
    val aprovadoEm: String?,
    val publicadoEm: String?,

    val gestorLogin: String?,
    val gestorNome: String?,

    val historico: List<EventoHistoricoTroca>,

    val snapshotValidacao: SnapshotValidacaoTroca
)

enum class TipoNotificacaoTroca(val wireValue: String) {
    TROCA_SOLICITADA("TROCA_SOLICITADA"),
    TROCA_RECUSADA_USUARIO("TROCA_RECUSADA_USUARIO"),
    TROCA_ACEITA_AGUARDANDO_GESTOR("TROCA_ACEITA_AGUARDANDO_GESTOR"),
    TROCA_RECUSADA_GESTOR("TROCA_RECUSADA_GESTOR"),
    TROCA_APROVADA_PUBLICADA("TROCA_APROVADA_PUBLICADA"),
    TROCA_CANCELADA("TROCA_CANCELADA");

    companion object {
        fun fromWire(valor: String?): TipoNotificacaoTroca? = entries.firstOrNull { it.wireValue == valor }
    }
}

data class NotificacaoTroca(
    val id: String,
    val destinatarioLogin: String,
    val equipeId: String,
    val tipo: TipoNotificacaoTroca,
    val titulo: String,
    val mensagem: String,
    val trocaId: String,
    val criadoPorLogin: String,
    val criadoEm: String,
    val lidaEm: String?,
    val acao: String = "ABRIR_TROCA"
)

/** Espelha a tabela de transições das Firestore Rules (`trocasEscala`) — mudar aqui sem mudar lá quebra a fronteira UI/servidor. */
val TransicoesTrocaReal: Map<StatusTroca, List<StatusTroca>> = mapOf(
    StatusTroca.PENDENTE_USUARIO to listOf(StatusTroca.RECUSADA_USUARIO, StatusTroca.PENDENTE_GESTOR, StatusTroca.CANCELADA_SOLICITANTE),
    StatusTroca.PENDENTE_GESTOR to listOf(StatusTroca.RECUSADA_GESTOR, StatusTroca.APROVADA_PUBLICADA),
    StatusTroca.RECUSADA_USUARIO to emptyList(),
    StatusTroca.CANCELADA_SOLICITANTE to emptyList(),
    StatusTroca.RECUSADA_GESTOR to emptyList(),
    StatusTroca.APROVADA_PUBLICADA to emptyList(),
    StatusTroca.EXPIRADA to emptyList()
)

/** Status que ainda podem seguir adiante — usado tanto pelas abas da UI quanto pela checagem de solicitação duplicada. */
val StatusTrocaAtivos: List<StatusTroca> = listOf(StatusTroca.PENDENTE_USUARIO, StatusTroca.PENDENTE_GESTOR)

/** Rótulo em PT-BR por status — mesmo texto usado pelo App e pelo Dashboard (Escala-ICI/main). */
val RotuloStatusTroca: Map<StatusTroca, String> = mapOf(
    StatusTroca.PENDENTE_USUARIO to "Aguardando colega",
    StatusTroca.RECUSADA_USUARIO to "Recusada pelo colega",
    StatusTroca.CANCELADA_SOLICITANTE to "Cancelada",
    StatusTroca.PENDENTE_GESTOR to "Aguardando gestor",
    StatusTroca.RECUSADA_GESTOR to "Recusada pelo gestor",
    StatusTroca.APROVADA_PUBLICADA to "Concluída",
    StatusTroca.EXPIRADA to "Expirada"
)

enum class SeveridadeStatusTroca { SUCCESS, WARNING, DANGER, NEUTRAL }

val SeveridadeStatusTrocaMap: Map<StatusTroca, SeveridadeStatusTroca> = mapOf(
    StatusTroca.PENDENTE_USUARIO to SeveridadeStatusTroca.WARNING,
    StatusTroca.RECUSADA_USUARIO to SeveridadeStatusTroca.DANGER,
    StatusTroca.CANCELADA_SOLICITANTE to SeveridadeStatusTroca.NEUTRAL,
    StatusTroca.PENDENTE_GESTOR to SeveridadeStatusTroca.WARNING,
    StatusTroca.RECUSADA_GESTOR to SeveridadeStatusTroca.DANGER,
    StatusTroca.APROVADA_PUBLICADA to SeveridadeStatusTroca.SUCCESS,
    StatusTroca.EXPIRADA to SeveridadeStatusTroca.NEUTRAL
)

fun statusEhAtivo(status: StatusTroca): Boolean = status in StatusTrocaAtivos

fun transicaoPermitida(de: StatusTroca, para: StatusTroca): Boolean =
    TransicoesTrocaReal[de]?.contains(para) == true

const val LimiteMensagemTroca = 280

data class ContextoValidacaoNovaTroca(
    val solicitanteLogin: String,
    val destinatarioLogin: String,
    val solicitanteAtivo: Boolean,
    val destinatarioAtivo: Boolean,
    val diaSolicitante: DiaEscalaIci?,
    val diaDestinatario: DiaEscalaIci?
)

/**
 * Validação pura do que o App pode enviar ao criar uma solicitação — espelha
 * as restrições que as Firestore Rules também aplicam (`loginDoAuth()` como
 * `solicitanteLogin`, `destinatarioLogin` diferente, etc.); cobre as regras
 * que dependem de dados que a regra não consegue ler (o `Dia` de cada
 * colaborador).
 */
fun validarNovaSolicitacaoTroca(contexto: ContextoValidacaoNovaTroca): List<String> {
    val erros = mutableListOf<String>()

    if (contexto.destinatarioLogin.isBlank()) {
        erros += "Informe o colaborador que receberá a solicitação."
    } else if (contexto.destinatarioLogin == contexto.solicitanteLogin) {
        erros += "Escolha outro colaborador para a troca."
    }
    if (!contexto.solicitanteAtivo) erros += "O solicitante precisa estar ativo."
    if (!contexto.destinatarioAtivo) erros += "O destinatário precisa estar ativo."
    if (contexto.diaSolicitante == null) erros += "Você não tem turno nesse dia."
    if (contexto.diaDestinatario == null) erros += "O colega não tem turno nesse dia."
    if (contexto.diaSolicitante != null &&
        contexto.diaDestinatario != null &&
        contexto.diaSolicitante.codigo == contexto.diaDestinatario.codigo
    ) {
        erros += "Os dois já estão no mesmo turno nesse dia — não há o que trocar."
    }

    return erros
}

/**
 * Troca os dois dias entre os mapas `dias` dos dois colaboradores,
 * preservando todo o resto de cada documento — usada pela escrita real da
 * aprovação (gestor) para gerar os novos mapas de `turnosMes`.
 */
fun aplicarTrocaNosDias(
    diasSolicitante: Map<String, DiaEscalaIci>,
    diasDestinatario: Map<String, DiaEscalaIci>,
    data: String
): Pair<Map<String, DiaEscalaIci>, Map<String, DiaEscalaIci>> {
    val diaSolicitante = diasSolicitante[data] ?: throw IllegalStateException("O dia $data não existe em uma das duas escalas.")
    val diaDestinatario = diasDestinatario[data] ?: throw IllegalStateException("O dia $data não existe em uma das duas escalas.")
    return (diasSolicitante + (data to diaDestinatario)) to (diasDestinatario + (data to diaSolicitante))
}

/**
 * Verdadeiro quando a escala mudou desde que a solicitação foi criada — o
 * gestor não pode aprovar sobre um snapshot que não bate mais com a escala
 * publicada.
 */
fun trocaDesatualizada(
    snapshotValidacao: SnapshotValidacaoTroca,
    diaSolicitanteAtual: DiaEscalaIci?,
    diaDestinatarioAtual: DiaEscalaIci?
): Boolean {
    return diaSolicitanteAtual?.codigo != snapshotValidacao.turnoSolicitanteOriginal ||
        diaDestinatarioAtual?.codigo != snapshotValidacao.turnoDestinatarioOriginal
}

/** Categorias do catálogo que contam como jornada de trabalho — mesmo conjunto de `categoriaTrabalha()` (`packages/contrato/src/jornada.ts`, Escala-ICI/main). */
val CategoriasTrabalho: Set<String> = ResolucaoJornada.CategoriasTrabalho

data class ResultadoDiasElegiveis(
    val elegiveis: List<String>,
    val excluidos: Map<MotivoInelegibilidadeTroca, Int>
)

/**
 * Passo 1 do assistente de Trocas: dias com jornada de trabalho publicada,
 * prospectivos (nunca no passado, nunca com o turno de hoje já iniciado) e
 * sem solicitação ativa. Função pura — testável sem Firestore/estado de UI
 * (revisão 7K-3E-R2.1, seção 13/33/34).
 */
fun resolverDiasElegiveis(
    referencia: ReferenciaTemporal,
    turnosMes: TurnoMesEscalaIci,
    catalogo: Map<String, TipoTurnoEscalaIci>,
    datasComSolicitacaoAtiva: Set<String> = emptySet()
): ResultadoDiasElegiveis {
    val excluidos = mutableMapOf<MotivoInelegibilidadeTroca, Int>()
    val elegiveis = mutableListOf<String>()

    for (dataIso in turnosMes.dias.keys) {
        val motivos = mutableSetOf<MotivoInelegibilidadeTroca>()
        if (dataIso < referencia.dataIso) motivos += MotivoInelegibilidadeTroca.DATA_PASSADA

        val jornada = ResolucaoJornada.resolverJornadaDia(turnosMes.dias, catalogo, dataIso)
        val trabalha = jornada.trabalha && jornada.categoria in CategoriasTrabalho
        if (!trabalha) motivos += MotivoInelegibilidadeTroca.SOLICITANTE_NAO_TRABALHA

        if (dataIso == referencia.dataIso && trabalha) {
            val inicio = jornada.inicio
            if (inicio != null && ResolucaoJornada.minutosHora(inicio) <= ResolucaoJornada.minutosHora(referencia.hora)) {
                motivos += MotivoInelegibilidadeTroca.TURNO_JA_INICIADO
            }
        }

        if (dataIso in datasComSolicitacaoAtiva) motivos += MotivoInelegibilidadeTroca.SOLICITACAO_ATIVA

        if (motivos.isEmpty()) {
            elegiveis += dataIso
        } else {
            motivos.forEach { excluidos.merge(it, 1, Int::plus) }
        }
    }
    return ResultadoDiasElegiveis(elegiveis.sorted(), excluidos)
}

data class ResultadoColegasElegiveis(
    val finais: List<ColegaTurnoDia>,
    val mesmoUsuario: Int,
    val inativo: Int,
    val excluidosPorJornada: Map<MotivoInelegibilidadeTroca, Int>
)

/**
 * Passo 2 do assistente de Trocas: colegas da equipe cuja troca COM o
 * solicitante, simulada hipoteticamente, continua válida para os dois lados
 * (categoria TRABALHO, turno diferente, sem violar 6x1 nem descanso mínimo
 * de 11h). Reaproveita [avaliarElegibilidadeTroca] — nenhum segundo
 * algoritmo (revisão 7K-3E-R2.1, seção 12/15).
 */
fun resolverColegasElegiveis(
    referencia: ReferenciaTemporal,
    data: String,
    candidatosDoDia: List<ColegaTurnoDia>,
    loginAtual: String,
    ativos: Set<String>,
    turnosMesSolicitante: TurnoMesEscalaIci,
    turnosMesPorLogin: Map<String, TurnoMesEscalaIci>,
    catalogo: Map<String, TipoTurnoEscalaIci>,
    existeSolicitacaoAtiva: Boolean
): ResultadoColegasElegiveis {
    var mesmoUsuario = 0
    var inativo = 0
    val excluidosPorJornada = mutableMapOf<MotivoInelegibilidadeTroca, Int>()
    val finais = mutableListOf<ColegaTurnoDia>()

    for (colega in candidatosDoDia.distinctBy { it.login }) {
        when {
            colega.login == loginAtual -> mesmoUsuario++
            colega.login !in ativos -> inativo++
            else -> {
                val turnosMesDestinatario = turnosMesPorLogin[colega.login]
                if (turnosMesDestinatario == null) {
                    excluidosPorJornada.merge(MotivoInelegibilidadeTroca.DESTINATARIO_NAO_TRABALHA, 1, Int::plus)
                } else {
                    when (val resultado = avaliarElegibilidadeTroca(referencia, data, turnosMesSolicitante, turnosMesDestinatario, catalogo, existeSolicitacaoAtiva)) {
                        is ElegibilidadeTroca.Elegivel -> finais += colega
                        is ElegibilidadeTroca.Inelegivel -> resultado.motivos.forEach { excluidosPorJornada.merge(it, 1, Int::plus) }
                    }
                }
            }
        }
    }
    return ResultadoColegasElegiveis(finais, mesmoUsuario, inativo, excluidosPorJornada)
}

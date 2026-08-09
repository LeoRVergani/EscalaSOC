package br.com.leorvergani.escalasoc.data.trocas

import br.com.leorvergani.escalasoc.data.escalaici.DiaEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.Jornada
import br.com.leorvergani.escalasoc.data.escalaici.ResolucaoJornada
import br.com.leorvergani.escalasoc.data.escalaici.TipoTurnoEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TurnoMesEscalaIci

/**
 * TROCA_REGRAS_JORNADA_ANDROID (revisão 7K-3E-R2.1, seção 39) — divergência
 * de produto DELIBERADA e documentada entre Android e o Escala-ICI/PWA:
 *
 * No Escala-ICI/main, `bloqueiaPublicacaoPorAlerta()` sempre retorna `false`
 * — alertas de 6x1/descanso mínimo são só INFORMATIVOS em toda a aplicação
 * (Alertas do dashboard, publicação de escala pelo gestor). Esse
 * comportamento permanece intocado neste app fora do fluxo de Trocas (ver
 * `GenerateScaleAlertsUseCase`/`calcularAlertasHipoteticos`, que continuam
 * apenas informativos).
 *
 * Especificamente para TROCAS (`avaliarElegibilidadeTroca`, abaixo), o
 * Android passou a tornar 6x1/11h BLOQUEANTES: uma troca cujo resultado
 * simulado violaria `LimiteDiasConsecutivosTrabalho` ou `MinimoDescansoHoras`
 * não é oferecida no Passo 2, não pode ser criada, aceita ou aprovada. Essa
 * regra é mais estrita que a PWA hoje e NÃO foi portada de volta — a PWA
 * ainda permite criar/aprovar uma troca que resultaria numa violação
 * (só sinalizaria via alerta informativo). Isso é uma decisão de produto
 * nova, tomada nesta revisão, pendente de paridade futura com a PWA (ver
 * checkpoint, seção "Pendência de paridade PWA") — não é um bug nem uma
 * omissão a corrigir silenciosamente.
 */

/** `{dataIso, hora}` — mesma forma de `ReferenciaTemporal` (`packages/contrato/src/jornada.ts`, Escala-ICI/main); injetável para testes (seção 33 da revisão 7K-3E-R2.1). */
data class ReferenciaTemporal(val dataIso: String, val hora: String)

enum class MotivoInelegibilidadeTroca {
    DATA_PASSADA,
    TURNO_JA_INICIADO,
    SOLICITANTE_NAO_TRABALHA,
    DESTINATARIO_NAO_TRABALHA,
    MESMO_TURNO,
    SOLICITACAO_ATIVA,
    SEQUENCIA_7_DIAS_SOLICITANTE,
    SEQUENCIA_7_DIAS_DESTINATARIO,
    DESCANSO_11H_SOLICITANTE,
    DESCANSO_11H_DESTINATARIO
}

sealed class ElegibilidadeTroca {
    data object Elegivel : ElegibilidadeTroca()
    data class Inelegivel(val motivos: Set<MotivoInelegibilidadeTroca>) : ElegibilidadeTroca()

    val elegivel: Boolean get() = this is Elegivel
}

/**
 * Função central de elegibilidade de Trocas (revisão 7K-3E-R2.1, seção 12) —
 * único lugar que decide se uma troca pode ser OFERECIDA/CRIADA/ACEITA/APROVADA.
 * Usada em 4 pontos: Passo 2 do assistente (filtra candidatos), `criarSolicitacao`,
 * `responderSolicitacao` (aceite) e `gestorAprovarEPublicar` — sempre a MESMA
 * função, nunca uma segunda cópia da regra.
 *
 * Copia as duas escalas em memória, aplica a troca hipotética e valida:
 * - datas passadas e turno já iniciado hoje;
 * - os dois lados têm jornada de categoria TRABALHO no dia;
 * - turnos diferentes;
 * - nenhuma solicitação ativa (pré-calculada pelo chamador);
 * - 6x1 (nenhum dos dois passa a ter 7+ dias consecutivos de trabalho);
 * - descanso mínimo de 11h nos dois limites do dia trocado (D-1→D e D→D+1),
 *   para os dois colaboradores.
 *
 * NENHUMA escrita Firestore acontece aqui — é só leitura/simulação em memória.
 */
fun avaliarElegibilidadeTroca(
    referencia: ReferenciaTemporal,
    data: String,
    turnosMesSolicitante: TurnoMesEscalaIci,
    turnosMesDestinatario: TurnoMesEscalaIci,
    catalogo: Map<String, TipoTurnoEscalaIci>,
    existeSolicitacaoAtiva: Boolean = false
): ElegibilidadeTroca {
    val motivos = mutableSetOf<MotivoInelegibilidadeTroca>()

    if (data < referencia.dataIso) {
        // Data passada: nenhuma outra regra importa mais, mas ainda calculamos os
        // motivos de jornada abaixo por completude do diagnóstico (seção 17).
        motivos += MotivoInelegibilidadeTroca.DATA_PASSADA
    }

    val jornadaSolicitanteAntes = ResolucaoJornada.resolverJornadaDia(turnosMesSolicitante.dias, catalogo, data)
    val jornadaDestinatarioAntes = ResolucaoJornada.resolverJornadaDia(turnosMesDestinatario.dias, catalogo, data)

    val solicitanteTrabalha = jornadaSolicitanteAntes.trabalha && jornadaSolicitanteAntes.categoria in ResolucaoJornada.CategoriasTrabalho
    val destinatarioTrabalha = jornadaDestinatarioAntes.trabalha && jornadaDestinatarioAntes.categoria in ResolucaoJornada.CategoriasTrabalho
    if (!solicitanteTrabalha) motivos += MotivoInelegibilidadeTroca.SOLICITANTE_NAO_TRABALHA
    if (!destinatarioTrabalha) motivos += MotivoInelegibilidadeTroca.DESTINATARIO_NAO_TRABALHA

    if (jornadaSolicitanteAntes.codigo.isNotBlank() && jornadaSolicitanteAntes.codigo == jornadaDestinatarioAntes.codigo) {
        motivos += MotivoInelegibilidadeTroca.MESMO_TURNO
    }

    if (existeSolicitacaoAtiva) motivos += MotivoInelegibilidadeTroca.SOLICITACAO_ATIVA

    // Turno já em andamento hoje — conservador: só é possível avaliar com
    // segurança quando a pessoa realmente trabalha nesse dia (jornada.trabalha
    // garante inicio != null); do contrário SOLICITANTE_NAO_TRABALHA/
    // DESTINATARIO_NAO_TRABALHA já cobrem o caso.
    if (data == referencia.dataIso) {
        val agora = ResolucaoJornada.minutosHora(referencia.hora)
        if (solicitanteTrabalha && ResolucaoJornada.minutosHora(jornadaSolicitanteAntes.inicio!!) <= agora) {
            motivos += MotivoInelegibilidadeTroca.TURNO_JA_INICIADO
        }
        if (destinatarioTrabalha && ResolucaoJornada.minutosHora(jornadaDestinatarioAntes.inicio!!) <= agora) {
            motivos += MotivoInelegibilidadeTroca.TURNO_JA_INICIADO
        }
    }

    // 6x1 e 11h só fazem sentido simular quando os dois realmente trabalham e
    // têm turnos diferentes — do contrário a troca nem seria aplicável.
    if (solicitanteTrabalha && destinatarioTrabalha && jornadaSolicitanteAntes.codigo != jornadaDestinatarioAntes.codigo) {
        val (novosDiasSolicitante, novosDiasDestinatario) = aplicarTrocaNosDias(turnosMesSolicitante.dias, turnosMesDestinatario.dias, data)

        if (violaSequencia6x1(novosDiasSolicitante, catalogo, turnosMesSolicitante.periodoInicio, turnosMesSolicitante.periodoFim, data)) {
            motivos += MotivoInelegibilidadeTroca.SEQUENCIA_7_DIAS_SOLICITANTE
        }
        if (violaSequencia6x1(novosDiasDestinatario, catalogo, turnosMesDestinatario.periodoInicio, turnosMesDestinatario.periodoFim, data)) {
            motivos += MotivoInelegibilidadeTroca.SEQUENCIA_7_DIAS_DESTINATARIO
        }

        if (violaDescanso11h(novosDiasSolicitante, catalogo, data)) {
            motivos += MotivoInelegibilidadeTroca.DESCANSO_11H_SOLICITANTE
        }
        if (violaDescanso11h(novosDiasDestinatario, catalogo, data)) {
            motivos += MotivoInelegibilidadeTroca.DESCANSO_11H_DESTINATARIO
        }
    }

    return if (motivos.isEmpty()) ElegibilidadeTroca.Elegivel else ElegibilidadeTroca.Inelegivel(motivos)
}

/**
 * Só considera a sequência A PARTIR do dia trocado (inclusive) — dias
 * anteriores a [data] não são tocados por [aplicarTrocaNosDias], então uma
 * sequência crítica pré-existente e totalmente anterior a [data] é
 * genuinamente alheia a esta troca e não deve reprovar o candidato (seção 8
 * da revisão 7K-3E-R2.1: "não usar um alerta antigo totalmente desconectado
 * como motivo para esconder todos os colegas").
 */
private fun violaSequencia6x1(
    dias: Map<String, DiaEscalaIci>,
    catalogo: Map<String, TipoTurnoEscalaIci>,
    periodoInicio: String,
    periodoFim: String,
    data: String
): Boolean {
    val sequencia = ResolucaoJornada.calcularSequenciaTrabalho(dias, catalogo, periodoInicio, periodoFim)
    return sequencia.entries.any { (dataSequencia, contagem) -> dataSequencia >= data && contagem > ResolucaoJornada.LimiteDiasConsecutivosTrabalho }
}

/** Valida os dois limites do dia trocado: D-1→D (descanso antes de assumir o novo turno) e D→D+1 (descanso depois dele). */
private fun violaDescanso11h(dias: Map<String, DiaEscalaIci>, catalogo: Map<String, TipoTurnoEscalaIci>, data: String): Boolean {
    val diaAnterior = Jornada.adicionarDias(data, -1)
    val diaSeguinte = Jornada.adicionarDias(data, 1)

    val jornadaAnterior = ResolucaoJornada.resolverJornadaDia(dias, catalogo, diaAnterior)
    val jornadaAtual = ResolucaoJornada.resolverJornadaDia(dias, catalogo, data)
    val jornadaSeguinte = ResolucaoJornada.resolverJornadaDia(dias, catalogo, diaSeguinte)

    return ResolucaoJornada.temDescansoInsuficiente(jornadaAnterior, jornadaAtual) ||
        ResolucaoJornada.temDescansoInsuficiente(jornadaAtual, jornadaSeguinte)
}

/** `{hoje, agora}` a partir do relógio local do aparelho — único ponto de contato com "agora" real; todo o resto do domínio recebe [ReferenciaTemporal] como parâmetro explícito (testável). */
fun referenciaAgora(): ReferenciaTemporal {
    val agora = java.time.LocalDateTime.now()
    return ReferenciaTemporal(agora.toLocalDate().toString(), "%02d:%02d".format(agora.hour, agora.minute))
}

/**
 * Mensagem amigável para um resultado [ElegibilidadeTroca.Inelegivel] — usada
 * nas 3 defesas em profundidade (Create/Aceite/Aprovação, revisão
 * 7K-3E-R2.1 seções 18-20). Motivos claramente identificáveis pelo usuário
 * (duplicidade, mesmo turno, data/turno já passados) ganham mensagem
 * específica; os motivos de simulação de jornada (6x1/11h/categoria) caem no
 * [mensagemPadrao] de cada chamador, porque nesse ponto do fluxo eles sempre
 * significam "a escala mudou desde que isso foi oferecido/criado".
 */
fun mensagemInelegibilidade(motivos: Set<MotivoInelegibilidadeTroca>, mensagemPadrao: String): String = when {
    MotivoInelegibilidadeTroca.SOLICITACAO_ATIVA in motivos -> "Você já tem uma solicitação em andamento para esse dia."
    MotivoInelegibilidadeTroca.MESMO_TURNO in motivos -> "Os dois já estão no mesmo turno nesse dia — não há o que trocar."
    MotivoInelegibilidadeTroca.DATA_PASSADA in motivos -> "Esta troca não está mais disponível porque a data já passou."
    MotivoInelegibilidadeTroca.TURNO_JA_INICIADO in motivos -> "Esta troca não está mais disponível porque o turno já começou."
    else -> mensagemPadrao
}

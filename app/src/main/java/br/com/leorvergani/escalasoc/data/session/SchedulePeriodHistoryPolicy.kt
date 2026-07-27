package br.com.leorvergani.escalasoc.data.session

import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import java.time.LocalDate

/**
 * Política pura (sem Android) de histórico de períodos de escala, FASE 7k-3a.
 *
 * O período oficial 26->25 muda de duração (28 a 31 dias) conforme o mês, e o
 * dispositivo deve manter os dois períodos válidos mais recentes — o anterior e o
 * atual — em vez de substituir um pelo outro ou uni-los num único resultado de
 * ~60 dias. A escolha de qual período está "em vigor" depende só da data de
 * referência: até o dia 25 o período anterior está em vigor, a partir do dia 26 o
 * novo passa a valer. Isso é decidido aqui comparando `periodStart`/`periodEnd`
 * reais (nunca um corte fixo de dia), então funciona para qualquer duração.
 *
 * Cada [ScaleParseResult] já carrega `periodStart`/`periodEnd`; não é preciso um
 * tipo novo. Quem chama esta política é responsável por já ter escopado a lista
 * por colaborador/time/fonte (Modo Demo, Firebase, local) — a política em si só
 * decide "destes períodos, quais ficam e qual está em vigor agora", sem saber (nem
 * precisar saber) de quem são.
 */
object SchedulePeriodHistoryPolicy {
    private const val MAX_PERIODS = 2

    /**
     * Aplica [incoming] sobre [current] e devolve o novo histórico (no máximo
     * [MAX_PERIODS] entradas):
     * - período sem `periodStart`/`periodEnd` é ignorado (nada válido para guardar);
     * - uma entrada existente com o mesmo período (mesmo `periodStart`/`periodEnd`)
     *   é substituída pela versão recebida agora (a mais recente vence);
     * - ao ultrapassar [MAX_PERIODS], descarta só a entrada mais antiga por
     *   `periodStart` — nunca uma entrada mais nova por causa de uma mais velha
     *   chegando depois (ex.: um cache Firebase antigo não apaga uma importação
     *   local mais nova; ele só passa a conviver como período anterior).
     */
    fun withIncoming(current: List<ScaleParseResult>, incoming: ScaleParseResult): List<ScaleParseResult> {
        if (incoming.periodStart == null || incoming.periodEnd == null) return current
        val withoutSamePeriod = current.filterNot { samePeriod(it, incoming) }
        return (withoutSamePeriod + incoming)
            .sortedByDescending { it.periodStart }
            .take(MAX_PERIODS)
    }

    /**
     * Seleciona qual período está em vigor para [referenceDate]:
     * 1. o período que realmente contém a data, se houver;
     * 2. senão, o período futuro mais próximo;
     * 3. senão, o período mais recente disponível.
     *
     * [referenceDate] é sempre recebido de fora — nunca `LocalDate.now()` aqui —
     * para o teste poder fixar a data sem depender do relógio real do aparelho.
     */
    fun select(entries: List<ScaleParseResult>, referenceDate: LocalDate): ScaleParseResult? {
        entries.firstOrNull { it.containsDate(referenceDate) }?.let { return it }
        entries
            .filter { it.periodStart != null && it.periodStart.isAfter(referenceDate) }
            .minByOrNull { it.periodStart!! }
            ?.let { return it }
        return entries.maxByOrNull { it.periodStart ?: LocalDate.MIN }
    }

    /** Público porque quem funde escala Firebase/local (`LoggedScheduleSyncCoordinator`)
     * também precisa decidir se `scheduleAssignments` (só existe para períodos vindos
     * do Firebase) ainda corresponde ao período selecionado, ou se deve ser limpo. */
    fun samePeriod(a: ScaleParseResult?, b: ScaleParseResult?): Boolean {
        if (a == null || b == null) return false
        return a.periodStart == b.periodStart && a.periodEnd == b.periodEnd
    }

    private fun ScaleParseResult.containsDate(date: LocalDate): Boolean {
        val start = periodStart ?: return false
        val end = periodEnd ?: return false
        return !date.isBefore(start) && !date.isAfter(end)
    }
}

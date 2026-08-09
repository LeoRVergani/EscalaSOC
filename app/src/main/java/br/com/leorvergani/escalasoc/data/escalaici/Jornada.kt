package br.com.leorvergani.escalasoc.data.escalaici

/**
 * Porte literal de `packages/contrato/src/jornada.ts` (Escala-ICI, `origin/main`)
 * — o corte de competência no dia 26 e a seleção do período vigente não são
 * inventados aqui, são os mesmos usados pelo app real
 * (`apps/app/src/EmployeeApp.tsx`). Já portado e validado com testes em
 * Kotlin no EscalaICI-KMP-Lab (`firebase/Jornada.kt`, FASE 15) — reaproveitado
 * aqui sem alterações de comportamento (ver CHECKPOINT-PRE-MIGRACAO-ESCALASOC-FIREBASE-ATUAL.md,
 * seção 2.7).
 */
object Jornada {
    private val competenciaRegex = Regex("""^(\d{4})-(\d{2})$""")
    private val dataIsoRegex = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")

    fun adicionarMeses(competencia: String, quantidade: Int): String {
        val match = competenciaRegex.matchEntire(competencia)
            ?: throw IllegalArgumentException("Competência inválida: $competencia")
        val ano = match.groupValues[1].toInt()
        val mes = match.groupValues[2].toInt()
        val totalMeses = ano * 12 + (mes - 1) + quantidade
        val novoAno = totalMeses.floorDiv(12)
        val novoMes = totalMeses.mod(12) + 1
        return "$novoAno-${novoMes.toString().padStart(2, '0')}"
    }

    fun competenciaOperacional(dataIso: String, diaCorte: Int = 26): String {
        val partes = partesData(dataIso)
        val calendario = "${partes.ano}-${partes.mes.toString().padStart(2, '0')}"
        return if (partes.dia >= diaCorte) adicionarMeses(calendario, 1) else calendario
    }

    /**
     * Primeiro tenta achar a escala cujo período contém a data (cobre ciclos
     * que atravessam o mês, ex.: 26/07 a 25/08); senão cai para a competência
     * operacional; senão a competência mais recente disponível.
     */
    fun selecionarEscalaPorData(escalas: List<TurnoMesEscalaIci>, dataIso: String): TurnoMesEscalaIci? {
        escalas.firstOrNull { it.periodoInicio <= dataIso && dataIso <= it.periodoFim }?.let { return it }
        val competencia = competenciaOperacional(dataIso)
        return escalas.firstOrNull { it.competencia == competencia }
            ?: escalas.maxByOrNull { it.competencia }
    }

    /** Porte de `adicionarDias()` (`packages/contrato/src/jornada.ts`) — soma/subtrai dias de calendário sobre uma data ISO (`YYYY-MM-DD`). */
    fun adicionarDias(dataIso: String, quantidade: Int): String =
        java.time.LocalDate.parse(dataIso).plusDays(quantidade.toLong()).toString()

    private data class PartesData(val ano: Int, val mes: Int, val dia: Int)

    private fun partesData(dataIso: String): PartesData {
        val match = dataIsoRegex.matchEntire(dataIso)
            ?: throw IllegalArgumentException("Data ISO inválida: $dataIso")
        return PartesData(match.groupValues[1].toInt(), match.groupValues[2].toInt(), match.groupValues[3].toInt())
    }
}

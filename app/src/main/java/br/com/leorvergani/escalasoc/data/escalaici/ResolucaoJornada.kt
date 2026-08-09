package br.com.leorvergani.escalasoc.data.escalaici

import java.time.Instant

/** Porte de `JornadaDia` (`packages/contrato/src/jornada.ts`, Escala-ICI/main) — `categoria` usa `"SEM_ESCALA"` como sentinela quando não há `Dia` publicado. */
data class JornadaDia(
    val data: String,
    val codigo: String,
    val descricao: String,
    val categoria: String,
    val inicio: String?,
    val fim: String?,
    val duracaoMinutos: Int,
    val viraDia: Boolean,
    val trabalha: Boolean
)

/**
 * Porte fiel de `resolverJornadaDia()`/`calcularSequenciaTrabalho()`/
 * `calcularIntervaloDescansoHoras()`/`temDescansoInsuficiente()`
 * (`packages/contrato/src/jornada.ts` + `lib/alertasEscala.ts`,
 * Escala-ICI/main) — usado pela revisão 7K-3E-R2.1 para decidir
 * elegibilidade de Trocas (6x1 e descanso mínimo BLOQUEANTES, seção 21 da
 * revisão) sem inventar um segundo algoritmo.
 */
object ResolucaoJornada {
    val CategoriasTrabalho: Set<String> = setOf("TRABALHO", "PLANTAO", "EXTRA")
    const val LimiteDiasConsecutivosTrabalho = 6
    const val MinimoDescansoHoras = 11.0

    fun resolverJornadaDia(dias: Map<String, DiaEscalaIci>, catalogo: Map<String, TipoTurnoEscalaIci>, dataIso: String): JornadaDia {
        val dia = dias[dataIso]
            ?: return JornadaDia(dataIso, "", "Sem escala publicada", "SEM_ESCALA", null, null, 0, false, false)

        val tipo = catalogo[dia.codigo]
        val inicio = dia.horaInicio ?: tipo?.horaInicio
        val fim = dia.horaFim ?: tipo?.horaFim
        val duracaoMinutos = dia.minutos ?: tipo?.duracaoMinutos ?: 0
        val trabalha = (duracaoMinutos > 0 || tipo?.categoria in CategoriasTrabalho) && inicio != null && fim != null
        val viraDia = dia.viraDia ?: tipo?.viraDia ?: (inicio != null && fim != null && minutosHora(fim) <= minutosHora(inicio))

        return JornadaDia(
            data = dataIso,
            codigo = dia.codigo,
            descricao = tipo?.descricao ?: dia.codigo,
            categoria = tipo?.categoria ?: (if (trabalha) "TRABALHO" else "SEM_ESCALA"),
            inicio = inicio,
            fim = fim,
            duracaoMinutos = duracaoMinutos,
            viraDia = viraDia,
            trabalha = trabalha
        )
    }

    /** `dataIso` -> nº de dias consecutivos trabalhados terminando (inclusive) naquele dia; zera a cada dia de descanso/ausência/sem escala. */
    fun calcularSequenciaTrabalho(
        dias: Map<String, DiaEscalaIci>,
        catalogo: Map<String, TipoTurnoEscalaIci>,
        periodoInicio: String,
        periodoFim: String
    ): Map<String, Int> {
        val sequencia = LinkedHashMap<String, Int>()
        var contagem = 0
        var atual = periodoInicio
        while (atual <= periodoFim) {
            val jornada = resolverJornadaDia(dias, catalogo, atual)
            if (jornada.trabalha) {
                contagem += 1
                sequencia[atual] = contagem
            } else {
                contagem = 0
            }
            atual = Jornada.adicionarDias(atual, 1)
        }
        return sequencia
    }

    /** Horas entre o fim do turno anterior e o início do próximo, considerando `viraDia` (o fim real acontece no dia seguinte à data do turno quando ele vira a noite). */
    fun calcularIntervaloDescansoHoras(anterior: JornadaDia, atual: JornadaDia): Double {
        val fim = anterior.fim ?: return Double.POSITIVE_INFINITY
        val inicio = atual.inicio ?: return Double.POSITIVE_INFINITY
        val dataFimReal = if (anterior.viraDia) Jornada.adicionarDias(anterior.data, 1) else anterior.data
        val fimInstant = instanteUtc(dataFimReal, fim)
        val inicioInstant = instanteUtc(atual.data, inicio)
        return (inicioInstant - fimInstant) / (1000.0 * 60.0 * 60.0)
    }

    /** Só compara quando os dois dias são de trabalho de fato — dia de descanso adjacente não conta como "descanso insuficiente", ele já É o descanso. */
    fun temDescansoInsuficiente(anterior: JornadaDia, atual: JornadaDia, minimoHoras: Double = MinimoDescansoHoras): Boolean {
        if (!anterior.trabalha || !atual.trabalha) return false
        return calcularIntervaloDescansoHoras(anterior, atual) < minimoHoras
    }

    /** Mesma construção de `new Date(`${dataIso}T${hora}:00Z`)` no original — instante absoluto em UTC, independente do fuso do aparelho. */
    private fun instanteUtc(dataIso: String, hora: String): Long =
        Instant.parse("${dataIso}T$hora:00Z").toEpochMilli()

    /** Minutos desde 00:00 — exposta (não `private`) para comparar "turno já iniciado" fora deste objeto (elegibilidade de Trocas). */
    fun minutosHora(hora: String): Int {
        val partes = hora.split(":")
        return partes[0].toInt() * 60 + partes[1].toInt()
    }
}

package br.com.leorvergani.escalasoc.data.escalaici

/** Espelha `Totais` (`packages/contrato/src/tipos.ts`, Escala-ICI/main) — mesmos 10 campos, mesmos nomes de campo no Firestore. */
data class Totais(
    val min: Int = 0,
    val diasTrabalhados: Int = 0,
    val df: Int = 0,
    val du: Int = 0,
    val x: Int = 0,
    val he: Int = 0,
    val bh: Int = 0,
    val an: Int = 0,
    val folga: Int = 0,
    val afa: Int = 0
)

private val ContadorPorCodigo: Map<String, (Totais) -> Totais> = mapOf(
    "DF" to { t: Totais -> t.copy(df = t.df + 1) },
    "DU" to { t: Totais -> t.copy(du = t.du + 1) },
    "X" to { t: Totais -> t.copy(x = t.x + 1) },
    "HE" to { t: Totais -> t.copy(he = t.he + 1) },
    "BH" to { t: Totais -> t.copy(bh = t.bh + 1) },
    "AN" to { t: Totais -> t.copy(an = t.an + 1) },
    "FOLGA" to { t: Totais -> t.copy(folga = t.folga + 1) },
    "AFA" to { t: Totais -> t.copy(afa = t.afa + 1) },
    "#" to { t: Totais -> t.copy(afa = t.afa + 1) }
)

/**
 * Porte fiel de `calcularTotais()` (`packages/contrato/src/totais.ts`,
 * Escala-ICI/main) — mesmos contadores, mesma regra (`categoria == TRABALHO`
 * conta como dia trabalhado; `dia.m`, quando presente, soma em minutos).
 * Chamada pela aprovação de Trocas ([br.com.leorvergani.escalasoc.data.trocas.TrocasEscalaRepository])
 * para manter `turnosMes.totais` consistente com `dias` após uma troca —
 * nunca um cálculo paralelo diferente do original.
 */
fun calcularTotais(dias: Map<String, DiaEscalaIci>, catalogo: Map<String, TipoTurnoEscalaIci>): Totais {
    var totais = Totais()
    for (dia in dias.values) {
        val codigo = dia.codigo.uppercase()
        val tipo = catalogo[codigo]
        if (tipo?.categoria == "TRABALHO") {
            totais = totais.copy(diasTrabalhados = totais.diasTrabalhados + 1)
        }
        dia.minutos?.let { totais = totais.copy(min = totais.min + it) }
        ContadorPorCodigo[codigo]?.let { aplicar -> totais = aplicar(totais) }
    }
    return totais
}

fun Totais.toWireMap(): Map<String, Any?> = mapOf(
    "min" to min,
    "diasTrabalhados" to diasTrabalhados,
    "df" to df,
    "du" to du,
    "x" to x,
    "he" to he,
    "bh" to bh,
    "an" to an,
    "folga" to folga,
    "afa" to afa
)

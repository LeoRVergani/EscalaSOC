package br.com.leorvergani.escalasoc.data.escalaici

import org.junit.Assert.assertEquals
import org.junit.Test

class TotaisTest {
    private val catalogo = mapOf(
        "MD" to TipoTurnoEscalaIci("MD", "Madrugada", "TRABALHO", "01:00", "07:00", 360, false, false),
        "DF" to TipoTurnoEscalaIci("DF", "DSR - Final de Semana", "DESCANSO", null, null, 0, false, false),
        "AFA" to TipoTurnoEscalaIci("AFA", "Afastamento Atestado", "AUSENCIA", null, null, 0, false, false)
    )

    /** Mesmo caso de `packages/contrato/test/totais.test.ts` ("recalcula os totais do zero de forma idempotente"), Escala-ICI/main. */
    @Test
    fun `calcularTotais bate com o caso de teste do Escala-ICI`() {
        val dias = mapOf(
            "2026-07-26" to DiaEscalaIci("DF", null, null, null, null),
            "2026-07-27" to DiaEscalaIci("MD", "01:00", "07:00", 360, false),
            "2026-07-28" to DiaEscalaIci("MD", "01:00", "07:00", 360, false),
            "2026-07-29" to DiaEscalaIci("AFA", null, null, null, null)
        )

        val totais = calcularTotais(dias, catalogo)

        assertEquals(Totais(min = 720, diasTrabalhados = 2, df = 1, afa = 1), totais)
    }

    @Test
    fun `calcularTotais e idempotente`() {
        val dias = mapOf("2026-07-26" to DiaEscalaIci("DF", null, null, null, null))
        assertEquals(calcularTotais(dias, catalogo), calcularTotais(dias, catalogo))
    }

    @Test
    fun `calcularTotais de mapa vazio e todo zero`() {
        assertEquals(Totais(), calcularTotais(emptyMap(), catalogo))
    }
}

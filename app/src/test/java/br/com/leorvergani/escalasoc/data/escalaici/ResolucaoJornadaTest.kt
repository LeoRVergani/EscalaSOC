package br.com.leorvergani.escalasoc.data.escalaici

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cobre o porte de `resolverJornadaDia`/`calcularSequenciaTrabalho`/
 * `calcularIntervaloDescansoHoras`/`temDescansoInsuficiente`
 * (revisão 7K-3E-R2.1) — 6x1 e descanso mínimo de 11h usados como regra
 * BLOQUEANTE de Trocas (ver [br.com.leorvergani.escalasoc.data.trocas.ElegibilidadeTroca]).
 */
class ResolucaoJornadaTest {
    private val catalogo = mapOf(
        "M" to TipoTurnoEscalaIci("M", "Manhã", "TRABALHO", "07:00", "13:00", 360, false, false),
        "T" to TipoTurnoEscalaIci("T", "Tarde", "TRABALHO", "13:00", "19:00", 360, false, false),
        "N" to TipoTurnoEscalaIci("N", "Noite", "TRABALHO", "19:00", "01:00", 360, true, false),
        "DF" to TipoTurnoEscalaIci("DF", "Descanso", "DESCANSO", null, null, 0, false, false)
    )

    private fun dia(codigo: String) = DiaEscalaIci(codigo, null, null, null, null)

    @Test
    fun `resolverJornadaDia sem Dia publicado retorna categoria SEM_ESCALA e trabalha=false`() {
        val jornada = ResolucaoJornada.resolverJornadaDia(emptyMap(), catalogo, "2026-08-10")
        assertEquals("SEM_ESCALA", jornada.categoria)
        assertFalse(jornada.trabalha)
    }

    @Test
    fun `resolverJornadaDia com codigo desconhecido no catalogo nao trabalha`() {
        val dias = mapOf("2026-08-10" to dia("ZZ"))
        val jornada = ResolucaoJornada.resolverJornadaDia(dias, catalogo, "2026-08-10")
        assertFalse(jornada.trabalha)
    }

    @Test
    fun `calcularSequenciaTrabalho conta dias consecutivos e zera em descanso`() {
        val dias = mapOf(
            "2026-08-01" to dia("M"),
            "2026-08-02" to dia("M"),
            "2026-08-03" to dia("DF"),
            "2026-08-04" to dia("M")
        )
        val sequencia = ResolucaoJornada.calcularSequenciaTrabalho(dias, catalogo, "2026-08-01", "2026-08-04")
        assertEquals(2, sequencia["2026-08-02"])
        assertFalse(sequencia.containsKey("2026-08-03"))
        assertEquals(1, sequencia["2026-08-04"])
    }

    // "D-1 ends 01:00 -> D starts 07:00 = 6h invalid" (turno N vira a noite terminando às 01:00 do dia seguinte).
    @Test
    fun `temDescansoInsuficiente detecta 6h de descanso apos turno N que vira a noite`() {
        val dias = mapOf(
            "2026-08-10" to dia("N"),
            "2026-08-11" to dia("M")
        )
        val anterior = ResolucaoJornada.resolverJornadaDia(dias, catalogo, "2026-08-10")
        val atual = ResolucaoJornada.resolverJornadaDia(dias, catalogo, "2026-08-11")
        assertEquals(6.0, ResolucaoJornada.calcularIntervaloDescansoHoras(anterior, atual), 0.001)
        assertTrue(ResolucaoJornada.temDescansoInsuficiente(anterior, atual))
    }

    // "D-1 ends 19:00 -> D starts 07:00 no dia seguinte = 12h valid" (turno T normal, sem virar a noite).
    @Test
    fun `temDescansoInsuficiente aceita 12h de descanso apos turno T`() {
        val dias = mapOf(
            "2026-08-10" to dia("T"),
            "2026-08-11" to dia("M")
        )
        val anterior = ResolucaoJornada.resolverJornadaDia(dias, catalogo, "2026-08-10")
        val atual = ResolucaoJornada.resolverJornadaDia(dias, catalogo, "2026-08-11")
        assertEquals(12.0, ResolucaoJornada.calcularIntervaloDescansoHoras(anterior, atual), 0.001)
        assertFalse(ResolucaoJornada.temDescansoInsuficiente(anterior, atual))
    }

    @Test
    fun `temDescansoInsuficiente ignora dias de descanso adjacentes`() {
        val dias = mapOf(
            "2026-08-10" to dia("N"),
            "2026-08-11" to dia("DF")
        )
        val anterior = ResolucaoJornada.resolverJornadaDia(dias, catalogo, "2026-08-10")
        val atual = ResolucaoJornada.resolverJornadaDia(dias, catalogo, "2026-08-11")
        assertFalse(ResolucaoJornada.temDescansoInsuficiente(anterior, atual))
    }
}

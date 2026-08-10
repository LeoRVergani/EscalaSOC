package br.com.leorvergani.escalasoc.data.notifications

import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cobre [isPauseTimeAllowed]/[getPauseWindow] — desde que a escolha de um
 * horário fora da janela deixou de ser bloqueada (só avisa na UI,
 * `SettingsScreen.PauseSavedTimeCard`), esta função pura passou a decidir um
 * aviso visível ao usuário em vez de só uma validação de formulário, então
 * merece cobertura própria.
 */
class PauseWindowTest {

    // Turno Manhã começa às 07:00 -> janela 09:00 (07:00+120min) a 11:45 (07:00+285min).
    @Test
    fun `janela da manha comeca as 09h00 e termina as 11h45`() {
        val window = getPauseWindow(ShiftType.MANHA)
        assertEquals(LocalTime.of(9, 0), window?.start)
        assertEquals(LocalTime.of(11, 45), window?.end)
    }

    @Test
    fun `horario no inicio e no fim da janela e permitido`() {
        assertTrue(isPauseTimeAllowed(ShiftType.MANHA, LocalTime.of(9, 0)))
        assertTrue(isPauseTimeAllowed(ShiftType.MANHA, LocalTime.of(11, 45)))
    }

    @Test
    fun `horario dentro da janela e permitido`() {
        assertTrue(isPauseTimeAllowed(ShiftType.MANHA, LocalTime.of(10, 30)))
    }

    @Test
    fun `horario antes do inicio da janela nao e permitido`() {
        assertFalse(isPauseTimeAllowed(ShiftType.MANHA, LocalTime.of(8, 59)))
    }

    @Test
    fun `horario depois do fim da janela nao e permitido`() {
        assertFalse(isPauseTimeAllowed(ShiftType.MANHA, LocalTime.of(11, 46)))
    }

    @Test
    fun `tipo de turno sem janela conhecida nunca permite pausa`() {
        assertFalse(isPauseTimeAllowed(ShiftType.FOLGA, LocalTime.of(10, 0)))
        assertEquals(null, getPauseWindow(ShiftType.FOLGA))
    }
}

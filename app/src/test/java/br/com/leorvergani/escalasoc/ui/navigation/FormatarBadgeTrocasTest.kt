package br.com.leorvergani.escalasoc.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

/** Seção 20/31 da revisão 7K-3E-R2: 1-9 mostra o número exato; 10+ satura em "9+". */
class FormatarBadgeTrocasTest {
    @Test
    fun `1 a 9 mostra o numero exato`() {
        assertEquals("1", formatarBadgeTrocas(1))
        assertEquals("4", formatarBadgeTrocas(4))
        assertEquals("9", formatarBadgeTrocas(9))
    }

    @Test
    fun `acima de 9 satura em 9 mais`() {
        assertEquals("9+", formatarBadgeTrocas(10))
        assertEquals("9+", formatarBadgeTrocas(42))
    }

    @Test
    fun `zero ainda formata como texto (a UI decide nao renderizar o badge nesse caso)`() {
        assertEquals("0", formatarBadgeTrocas(0))
    }
}

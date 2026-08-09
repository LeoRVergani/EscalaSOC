package br.com.leorvergani.escalasoc.data.escalaici

import org.junit.Assert.assertEquals
import org.junit.Test

class EscalaIciLoginTest {
    @Test
    fun `normaliza email minusculo`() {
        assertEquals("analista01", EscalaIciLogin.normalize("analista01@ici.tec.br"))
    }

    @Test
    fun `normaliza email maiusculo para o mesmo login`() {
        assertEquals("analista01", EscalaIciLogin.normalize("ANALISTA01@ici.tec.br"))
    }

    @Test
    fun `remove espacos nas bordas`() {
        assertEquals("analista01", EscalaIciLogin.normalize("  analista01@ici.tec.br  "))
    }

    @Test
    fun `nao altera caracteres internos do prefixo`() {
        assertEquals("ana.silva", EscalaIciLogin.normalize("ana.silva@empresa.com"))
    }
}

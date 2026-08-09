package br.com.leorvergani.escalasoc.data.escalaici

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Cobre a causa raiz real da revisão 7K-3E-R2: documentos `tiposTurno` sem o
 * campo `codigo` (formato antigo, código só no ID) eram descartados por
 * inteiro, zerando o catálogo em staging real. Mesmo fallback de
 * `listarCatalogo()` (`lib/firebase/readRepository.ts`, Escala-ICI/main).
 */
class TiposTurnoEscalaIciRepositoryTest {
    @Test
    fun `usa o campo codigo quando presente`() {
        assertEquals("M", resolverCodigoTipoTurno("M", "soc_M"))
    }

    @Test
    fun `cai para o sufixo do ID do documento quando o campo codigo esta ausente`() {
        assertEquals("M", resolverCodigoTipoTurno(null, "soc_M"))
        assertEquals("DF", resolverCodigoTipoTurno(null, "soc_DF"))
    }

    @Test
    fun `retorna nulo quando nao ha campo codigo nem sufixo aproveitavel no ID`() {
        assertNull(resolverCodigoTipoTurno(null, ""))
    }

    @Test
    fun `id sem underline mas nao vazio ainda resolve via sufixo`() {
        assertEquals("M", resolverCodigoTipoTurno(null, "M"))
    }
}

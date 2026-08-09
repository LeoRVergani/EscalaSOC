package br.com.leorvergani.escalasoc.data.escalaici

import org.junit.Assert.assertNull
import org.junit.Test

class MicrosoftEntraConfigTest {
    @Test
    fun `sem entra properties o tenant fica nulo (MICROSOFT_TENANT_PENDENTE)`() {
        // Nenhum entra.properties existe neste checkout (arquitetura pronta,
        // configuração pendente) — BuildConfig.MICROSOFT_ENTRA_TENANT_ID vem
        // vazio, e o app nunca deve tratar isso como tenant "common".
        assertNull(MicrosoftEntraConfig.tenantId)
    }
}

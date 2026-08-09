package br.com.leorvergani.escalasoc.data.escalaici

import br.com.leorvergani.escalasoc.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MicrosoftEntraConfigTest {
    @Test
    fun `tenantId reflete BuildConfig, nulo apenas quando vazio (nunca common)`() {
        // Depende de entra.properties, que é local/gitignored e legitimamente
        // varia por máquina (MICROSOFT_TENANT_PENDENTE sem o arquivo, tenant
        // real quando configurado) — por isso o teste verifica a lógica de
        // mapeamento em si, não um valor fixo, para não ficar acoplado ao
        // estado ambiente do checkout local/CI.
        val expected = BuildConfig.MICROSOFT_ENTRA_TENANT_ID.takeIf { it.isNotBlank() }
        assertEquals(expected, MicrosoftEntraConfig.tenantId)
    }

    @Test
    fun `tenantId nunca e a string common`() {
        assertNotEquals("common", MicrosoftEntraConfig.tenantId)
    }
}

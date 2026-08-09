package br.com.leorvergani.escalasoc.data.escalaici

import br.com.leorvergani.escalasoc.BuildConfig

/**
 * Tenant do Microsoft Entra ID usado pelo provedor `microsoft.com` do
 * Firebase Auth. NUNCA usar `"common"` em produção (seção 7/8 da FASE
 * 7K-3C) — sem tenant configurado, o login Microsoft via Firebase fica
 * indisponível (`MICROSOFT_TENANT_PENDENTE`) em vez de aceitar qualquer
 * conta Microsoft. Ver `entra.properties.example` e
 * `docs/FIREBASE-MICROSOFT-AUTH.md` para a configuração manual necessária.
 */
object MicrosoftEntraConfig {
    val tenantId: String? = BuildConfig.MICROSOFT_ENTRA_TENANT_ID.takeIf { it.isNotBlank() }
}

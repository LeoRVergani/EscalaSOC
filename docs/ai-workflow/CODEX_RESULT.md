Fase 6d.1 — Reduzir escopo do login "Conta corporativa" para identidade mínima.

Alterações feitas:

- `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt`
  - Adicionada constante `IdentityScopes = arrayOf("User.Read")` no `companion object`, ao lado de `DefaultScopes`/`AdminScopes`.
  - Adicionada função `identitySignIn(): MicrosoftAccountInfo = signIn(IdentityScopes)`, ao lado de `signIn()`/`adminSignIn()`.
  - `DefaultScopes`, `AdminScopes` e todas as demais funções (`signIn()`, `adminSignIn()`, `accessToken()`, `adminAccessToken()`, `getGraphAccessTokenForCurrentAccount`, `acquireTokenSilent`, `acquireTokenInteractiveForCurrentAccount`, `acquireTokenInteractive`) permanecem inalteradas.

- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt`
  - Em `UserMicrosoftAccountCard()`, no botão "Entrar com conta corporativa": `auth.signIn()` trocado por `auth.identitySignIn()`, e `auth.accessToken()` trocado por `auth.getGraphAccessTokenForCurrentAccount(MicrosoftAuthManager.IdentityScopes)`.
  - Chamada a `MicrosoftGraphClient().me(token)` e o restante do card (mensagens, "Sair da conta", associação automática de analista, Modo Demo) permanecem exatamente como estavam.

- `app/build.gradle.kts`
  - `versionCode` atualizado de `20` para `21`.
  - `versionName` atualizado de `1.13.0` para `1.13.1`.

## Confirmações

- `DefaultScopes`/`AdminScopes` e todos os fluxos que os usam (ADM/OneDrive, busca de escala via `MicrosoftGraphClient`) continuam exatamente iguais — nenhum foi tocado.
- O botão "Entrar com conta corporativa" agora usa apenas `IdentityScopes = ["User.Read"]`.
- `versionCode = 21`, `versionName = "1.13.1"`.

## Build

Comando executado: `./gradlew clean assembleDebug`.

Resultado: **BUILD SUCCESSFUL**. APK gerado em `app/build/outputs/apk/debug/app-debug.apk`.

Observação: o computador travou durante a execução original desta fase antes que este relatório fosse escrito; o código já estava completo e o build já havia sido gerado com sucesso (confirmado pelo timestamp do APK, posterior ao das edições de código). Este relatório foi reconstruído por Claude a partir do diff, do prompt da fase (`NEXT_CODEX_PROMPT.md`) e do APK já gerado — nenhum código foi alterado nesta reconstrução.

## Teste manual sugerido

1. Tocar em "Entrar com conta corporativa" com uma conta Microsoft real.
2. Confirmar que a tela de consentimento da Microsoft pede só "Sign in and read user profile", sem mencionar arquivos/sites.
3. Confirmar que o card "Administração da escala" ("Entrar como ADM") continua pedindo os escopos de arquivo normalmente (sem alteração de comportamento).

## Dúvidas ou bloqueios

Nenhum.

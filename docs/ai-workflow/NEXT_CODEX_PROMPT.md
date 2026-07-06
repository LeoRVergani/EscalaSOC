# Próximo prompt para o Codex

- Fase: FASE 6d.1 — Reduzir escopo do login "Conta corporativa" para identidade mínima
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: o usuário identificou que o login "Conta corporativa" (usado só para identificar o técnico) hoje pede `DefaultScopes = ["User.Read", "Files.Read.All", "Sites.Read.All"]` — permissão de leitura de todo o SharePoint/arquivos da empresa, que assusta o usuário na tela de consentimento da Microsoft e pode exigir aprovação do administrador do Azure AD do tenant (Sites.Read.All costuma exigir admin consent). Esse login só chama `GET /v1.0/me` (função `MicrosoftGraphClient.me()`), que exige apenas `User.Read`. É necessário um escopo mínimo, separado, só para esse fluxo de identidade.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo:
- leia `docs/spec/01-REGRAS-DO-PROJETO.md`, `docs/spec/09-RELEASE-E-VERSIONAMENTO.md`;
- leia por completo `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt`;
- leia `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftGraphClient.kt`, função `me()` (confirme que ela só chama `GET https://graph.microsoft.com/v1.0/me`, ou seja, só precisa do escopo `User.Read`);
- leia `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt`, função `UserMicrosoftAccountCard()` (card "Conta corporativa", por volta da linha 313-399), especificamente o botão "Entrar com conta corporativa".

Objetivo: o card "Conta corporativa" existe só para identificar qual técnico está usando o app (nome/e-mail), não para ler arquivos/SharePoint. Hoje ele reaproveita `MicrosoftAuthManager.signIn()`/`accessToken()`, que usam `DefaultScopes = ["User.Read", "Files.Read.All", "Sites.Read.All"]` — escopo excessivo para esse fluxo. O fluxo ADM (`adminSignIn()`/`adminAccessToken()`, usado no card "Administração da escala" para ler a planilha no OneDrive) e o fluxo de leitura de arquivos (`DefaultScopes`, usado internamente pelo `MicrosoftGraphClient` para buscar a escala) **não devem ser alterados** — continuam precisando de `Files.Read`/`Files.Read.All`/`Sites.Read.All`.

## 1. Adicionar escopo mínimo de identidade

Em `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt`:

- no `companion object`, adicionar uma nova constante, ao lado de `DefaultScopes`/`AdminScopes`:
```kotlin
val IdentityScopes = arrayOf("User.Read")
```
- adicionar uma nova função pública, ao lado de `signIn()`/`adminSignIn()`:
```kotlin
suspend fun identitySignIn(): MicrosoftAccountInfo = signIn(IdentityScopes)
```
- **não altere** `DefaultScopes`, `AdminScopes`, `signIn()` (sem argumento), `adminSignIn()`, `accessToken()`, `adminAccessToken()`, nem o valor padrão (`= DefaultScopes`) de nenhuma outra função existente (`getGraphAccessTokenForCurrentAccount`, `acquireTokenSilent`, `acquireTokenInteractiveForCurrentAccount`, `acquireTokenInteractive`) — essas continuam servindo o fluxo de leitura de arquivo/ADM exatamente como hoje.

## 2. Usar o escopo mínimo no login "Conta corporativa"

Em `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt`, dentro de `UserMicrosoftAccountCard()`, no bloco do botão "Entrar com conta corporativa" (dentro do `runCatching` que hoje faz `val auth = MicrosoftAuthManager(activity)`, `val account = auth.signIn()`, `val token = auth.accessToken()`):

- trocar `auth.signIn()` por `auth.identitySignIn()`;
- trocar `auth.accessToken()` por `auth.getGraphAccessTokenForCurrentAccount(MicrosoftAuthManager.IdentityScopes)` (função já pública, só passando o escopo mínimo em vez do padrão);
- não altere mais nada nesse bloco (a chamada a `MicrosoftGraphClient().me(token)` continua igual, ela só precisa de `User.Read`).

Não altere o card "Administração da escala" (`adminSignIn()`/`adminAccessToken()`) nem qualquer outro trecho do arquivo.

Regras obrigatórias:
- mudança cirúrgica: só os 2 arquivos citados;
- não alterar `DefaultScopes`/`AdminScopes` nem qualquer fluxo que dependa deles (ADM OneDrive, busca de planilha via `MicrosoftGraphClient`, parser, Dropbox ADM, `version.json`);
- não criar novas telas de consentimento, não mexer em `AndroidManifest.xml`, `auth_config_single_account`, `gradle/libs.versions.toml`;
- não logar token/authorization code/refresh token/access token;
- preservar o Modo Demo e o restante do card "Conta corporativa" (mensagens, "Sair da conta", associação automática de analista) exatamente como está;
- não fazer commit — quem commita é Claude, depois de revisar.

Arquivos que você PODE editar (só nos trechos descritos acima):
- `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt`

Arquivos que você NÃO PODE alterar nesta fase:
- `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftGraphClient.kt`, `MicrosoftGraphModels.kt`
- qualquer arquivo em `data/swap/`, `data/team/`, `data/session/`, `data/parser/`, `data/admin/`, `data/cloud/`, `data/update/`, `data/demo/`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/calendar/CalendarScreen.kt`, `ui/swap/*`, `ui/navigation/EscalaSocApp.kt`
- `AndroidManifest.xml`, `app/src/main/res/raw/auth_config_single_account.xml`
- `gradle/libs.versions.toml`, `build.gradle.kts` (raiz)
- `app/google-services.json`, `.gitignore`
- qualquer arquivo de `docs/spec/`

Versionamento: esta fase é uma correção de segurança/escopo em um fluxo já existente (reduz permissão pedida, não adiciona função nova nem muda comportamento visível). Conforme `docs/spec/09-RELEASE-E-VERSIONAMENTO.md`, trate como PATCH:
- atualizar `app/build.gradle.kts`: `versionCode` +1 (confirme o valor atual antes, deve estar em 20), `versionName` PATCH (ex.: 1.13.0 -> 1.13.1 — confirme o valor atual antes de incrementar);
- rodar `./gradlew clean assembleDebug`;
- não copiar APK, não atualizar `version.json` — isso só acontece quando o usuário pedir explicitamente.

Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`):
- listar os 2 arquivos alterados e o que mudou em cada um;
- confirmar que `DefaultScopes`/`AdminScopes` e todos os fluxos que os usam (ADM, busca de escala) continuam exatamente iguais;
- confirmar que o botão "Entrar com conta corporativa" agora usa só `IdentityScopes = ["User.Read"]`;
- confirmar `versionCode`/`versionName` novos;
- informar se `./gradlew clean assembleDebug` passou, colando a saída final (sucesso ou erro completo);
- resumir como testar manualmente (tocar em "Entrar com conta corporativa" com uma conta Microsoft real e confirmar que a tela de consentimento da Microsoft pede só "Sign in and read user profile", sem mencionar arquivos/sites; confirmar que o card ADM/"Entrar como ADM" continua pedindo os escopos de arquivo normalmente);
- informar qualquer dúvida/bloqueio.
```

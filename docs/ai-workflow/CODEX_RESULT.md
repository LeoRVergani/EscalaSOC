Concluído. FASE 7j-2 — Login Gate MSAL obrigatório com tela inicial corporativa.

Nota: o `docs/ai-workflow/scripts/run_codex_once.sh` grava a saída do `codex exec` com `tee` por cima do próprio `CODEX_RESULT.md` que o Codex escreve como parte da entrega, e as duas coisas ficaram embaralhadas no arquivo bruto. Reescrevi este relatório à mão a partir do diff real e da saída de build, sem alterar nenhum código.

## Arquivos criados/alterados

- **Criado**: `app/src/main/java/br/com/leorvergani/escalasoc/ui/auth/AuthGate.kt`
- **Criado**: `app/src/main/java/br/com/leorvergani/escalasoc/ui/auth/LoginScreen.kt`
- **Alterado**: `app/src/main/java/br/com/leorvergani/escalasoc/MainActivity.kt`
- **Alterado**: `app/build.gradle.kts` (versionCode/versionName)

`SettingsScreen.kt` **não foi alterado** (confirmado pelo diff) — o fluxo de login/logout de dentro do Perfil continua existindo e funcionando exatamente como antes.

## Como funciona o `AuthGate`

`AuthGate()` (chamado a partir de `MainActivity.setContent { EscalaSocTheme { AuthGate() } }`) é o único ponto de decisão de entrada do app:

1. Estado local `sessionRestored` começa `false`. Em `LaunchedEffect(Unit)`, roda exatamente a mesma inicialização que antes vivia solta em `MainActivity` — `UserSession.restore(UserSessionStorage(context.applicationContext))` + `ScaleSessionCoordinator(context).loadPersistedScale()` — e ao final marca `sessionRestored = true`.
2. Enquanto `!sessionRestored`, mostra `AuthLoadingScreen()` (spinner simples sobre o mesmo gradiente escuro da LoginScreen) — evita o "flash" de tela de login para quem já está logado, resolvendo o timing assíncrono que existia antes.
3. Depois de restaurado: se `UserSession.isLoggedIn` mostra `EscalaSocApp()` (sem alterar a assinatura dela); senão mostra `LoginScreen()`.
4. Reação ao logout é automática, de graça: como `UserSession` é um `object` com `mutableStateOf` e `AuthGate` lê `UserSession.isLoggedIn` diretamente no corpo do `when`, qualquer `UserSession.clear()` (chamado hoje em `SettingsScreen.kt`) recompõe `AuthGate` e troca de volta para `LoginScreen` sozinho — não foi necessário nenhum callback/navegação manual.

## Como a `LoginScreen` reaproveita o MSAL

Reproduz o mesmo fluxo que já existia em `SettingsScreen.kt` (`UserMicrosoftAccountCard`, botão "Entrar com conta corporativa"), sem alterar `MicrosoftAuthManager`/`MicrosoftGraphClient`:

```kotlin
val auth = MicrosoftAuthManager(activity)
val account = auth.identitySignIn()
val token = auth.getGraphAccessTokenForCurrentAccount(MicrosoftAuthManager.IdentityScopes)
val graphAccount = runCatching { MicrosoftGraphClient().me(token) }.getOrNull()
val email = (graphAccount?.username ?: account.username).orEmpty().trim().lowercase()
val displayName = (graphAccount?.displayName ?: account.displayName).orEmpty().trim()
```

Em caso de sucesso, grava em `UserSessionStorage` e chama `UserSession.update(email, displayName)` — isso sozinho já faz o `AuthGate` recompor para `EscalaSocApp()`, sem navegação manual. Em caso de falha, mostra `errorMessage` amigável e reabilita o botão (nunca fica em loading infinito). Não salva senha, não loga token, não recria MSAL do zero. `findActivity()` foi duplicada como extensão privada dentro de `LoginScreen.kt` (idêntica à de `SettingsScreen.kt`), sem tornar pública a original nem tocar em `SettingsScreen.kt`.

Tela visual: fundo com gradiente escuro azul/teal (`Brush.verticalGradient` sobre `SocBackground`/`SocPrimaryContainer`), `SocLogo` no topo, título "Acesso corporativo", subtítulo, card central (`SocCard`) com campos "Usuário corporativo"/"Senha" **desabilitados** (só visuais, `PasswordVisualTransformation`), texto "A autenticação será realizada pela Microsoft", botão "Entrar com Microsoft corporativo", rodapé "Acesso restrito a colaboradores autorizados" + `v${BuildConfig.VERSION_NAME}`.

## Modo Demo

Botão "Modo Demo" só existe na árvore de composição quando `BuildConfig.DEBUG == true` (mesmo padrão já usado em `SettingsScreen.kt`). Abre um `AlertDialog` com os 3 perfis (`Teste SOC A` → `DemoUser.REQUESTER`, `Teste SOC B` → `DemoUser.TARGET`, `Aprovador SOC` → `DemoUser.APPROVER`), cada opção chamando `loginAsDemoUser(context.applicationContext, user)` diretamente — sem reimplementar a lógica demo. Em release, o botão inteiro não é composto.

## Validação manual no emulador (EscalaSOC_API_37)

- **Cenário 1 (sem sessão)**: `adb shell pm clear` + abrir o app → `LoginScreen` aparece corretamente (logo, título, campos desabilitados, botão Microsoft, rodapé com versão `v1.18.0`, botão "Modo Demo"); não há como acessar Hoje/Escala/Plantão/Alertas/Perfil sem antes logar.
- **Cenário 3 (logout)**: a partir de uma sessão demo ativa, logout em Perfil → `AuthGate` reage sozinho e volta para `LoginScreen` (sem nenhuma navegação manual, confirmando a reatividade descrita acima).
- **Cenário 4 (Modo Demo debug)**: botão "Modo Demo" visível (build debug); dialog com as 3 opções; login como "Teste SOC A" funcionou (app entrou direto em Hoje com dados demo); logout e novo login como "Teste SOC B" funcionaram sem quebrar nada.
- **Persistência de sessão**: com sessão demo ativa, matei o processo (`am force-stop`) e reabri o app — **não** voltou a pedir login (foi direto para `EscalaSocApp()`), confirmando que `UserSession`/`UserSessionStorage` persistem corretamente entre reinícios do processo, que era o objetivo central desta fase.
- **Cenário 2 (login Microsoft)**: não completei um login MSAL real neste ciclo (exigiria uma conta interativa no fluxo de browser); o mesmo trecho de código (`identitySignIn()` → Graph → `UserSession.update`) já foi validado end-to-end com a conta real `lvergani@ici.tec.br` durante a fase 7j-1 anterior nesta mesma sessão, então a integração com o MSAL em si é considerada válida.

### Achado não bloqueante (fora do escopo desta fase)

Ao testar a persistência de sessão em Modo Demo, percebi que o **badge de identidade e os dados de escala/plantão demo não sobrevivem a um reinício de processo**, mesmo a sessão (login) persistindo corretamente: `loginAsDemoUser`/`loadDemoScale` só escrevem em `ScaleSession` (em memória), sem gravar nada que `ScaleSessionCoordinator.loadPersistedScale()` saiba ler de volta (isso só lê metadata de `preferences`, escrita apenas pelo fluxo de importação real de XLS). Resultado: depois de matar e reabrir o app em Modo Demo, o usuário continua logado (não pede login de novo — comportamento correto desta fase), mas vê a tela genérica "Importe uma escala" em vez dos dados do perfil demo escolhido, até reabrir o Modo Demo ou reimportar. Isso já existia antes da fase 7j-1/7j-2 (não é regressão introduzida aqui) e está fora do escopo definido para esta fase (`DemoLogin.kt`/`DemoScaleLoader.kt` foram explicitamente marcados como não alterar). Fica registrado como candidato a uma fase futura, se o Modo Demo precisar sobreviver a reinícios de processo.

## Build

`JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache`: **BUILD SUCCESSFUL** (40 actionable tasks: 40 executed). Reexecutei a build depois da entrega do Codex para confirmar, com o mesmo resultado.

`git diff --check`: limpo. `git status`: sem nenhum `.xls`.

## versionCode / versionName

`versionCode = 26` / `versionName = "1.18.0"` — confirmado também visualmente em Perfil → Aplicativo → "Versão atual: 1.18.0 (26)".

## Dúvidas/bloqueios

Nenhum bloqueio.

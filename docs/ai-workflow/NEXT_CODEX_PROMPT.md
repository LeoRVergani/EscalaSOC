# Próximo prompt para o Codex

- Fase: FASE 7j-2 — Login Gate MSAL obrigatório com tela inicial corporativa
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: hoje o app abre direto na tela principal mesmo sem login — o login Microsoft (MSAL) só existe dentro do Perfil, é opcional, e o usuário pode navegar tudo sem se autenticar. Esta fase cria um "portão" obrigatório: sem sessão (Microsoft ou Demo em debug), o app só mostra a tela de login.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo, leia por completo:
- `docs/spec/01-REGRAS-DO-PROJETO.md`
- `app/src/main/java/br/com/leorvergani/escalasoc/MainActivity.kt` **inteiro**
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/navigation/EscalaSocApp.kt` **inteiro** (composable raiz, sem parâmetros, sem NavHost — navegação por `remember { mutableIntStateOf }` e flags de overlay)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt` **inteiro** (não alterar — só consumir `identitySignIn()`, `getGraphAccessTokenForCurrentAccount(scopes)`, `signOut()`, `companion object.IdentityScopes`)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftGraphClient.kt` (não alterar — só consumir `MicrosoftGraphClient().me(token)`)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/UserSession.kt`, `UserSessionStorage.kt` (não alterar a API pública, só consumir)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/demo/DemoLogin.kt`, `DemoAccounts.kt` (não alterar — só consumir `loginAsDemoUser(context, DemoUser)` e o enum `DemoUser`)
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt` **inteiro**, em especial `UserMicrosoftAccountCard()` (por volta da linha 334) — é o fluxo de login/logout Microsoft já existente, hoje só acessível de dentro do Perfil; e `DemoModeCard()` (por volta da linha 252) — mostra os 3 botões de login demo hoje, só em `BuildConfig.DEBUG`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/components/PremiumComponents.kt`, em especial `SocLogo(modifier, color)` (por volta da linha 58) — logo/escudo do app já pronto para reaproveitar
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/theme/Color.kt` (não alterar — só consumir `SocBackground`, `SocPrimary`, `SocPrimaryContainer`, `SocCyan`, `SocSurface`, `SocSurfaceElevated`, `SocOnSurface`, `SocOnSurfaceVariant`, `SocOutline`)
- `app/build.gradle.kts` (versionCode/versionName atuais)

## Contexto importante (decisões já tomadas, não redescobrir)

- **`UserSession` é o único sinal de sessão hoje** (`object` com `mutableStateOf`, portanto observável em qualquer `@Composable`). `UserSession.isLoggedIn` é `true` tanto para login Microsoft quanto para login Demo — não existe (e não precisa existir nesta fase) um campo separando a origem da sessão.
- **Timing crítico do boot**: hoje `MainActivity.onCreate` faz `setContent { EscalaSocTheme { ... LaunchedEffect(Unit) { UserSession.restore(...); ScaleSessionCoordinator(context).loadPersistedScale() }; EscalaSocApp() } }` — o `restore()` roda **assíncrono** (dentro de `LaunchedEffect`), então `EscalaSocApp()` hoje já compõe antes da sessão terminar de ser restaurada. O novo Login Gate **precisa** tratar esse timing explicitamise (um estado "ainda carregando sessão salva") para não piscar a tela de login por um instante para quem já está logado.
- **`MicrosoftAuthManager` não é singleton**, é `class MicrosoftAuthManager(private val activity: Activity)` — exige uma `Activity` real (não `Context` genérico) para os fluxos interativos MSAL. Hoje `SettingsScreen.kt` obtém a activity via uma extensão privada `private tailrec fun Context.findActivity(): Activity?` (por volta da linha 624 de `SettingsScreen.kt`) — **duplicar essa mesma extensão** (privada, idêntica) no novo arquivo de tela de login, em vez de tornar pública ou mover — mudança cirúrgica, não mexer em `SettingsScreen.kt` para isso.
- **Fluxo de login Microsoft já existente** (dentro de `UserMicrosoftAccountCard()` em `SettingsScreen.kt`, bloco `TextButton("Entrar com conta corporativa")`, por volta da linha 377): chama `MicrosoftAuthManager(activity).identitySignIn()` → `auth.getGraphAccessTokenForCurrentAccount(MicrosoftAuthManager.IdentityScopes)` → `MicrosoftGraphClient().me(token)` (com fallback pro resultado do MSAL se o Graph falhar) → grava `storage.userEmail`/`storage.userDisplayName` → fora da coroutine de IO, chama `UserSession.update(email, displayName)`. **Reproduzir esse mesmo fluxo na tela de login nova** (pode duplicar a lógica; é pequena e já testada — não precisa extrair para um arquivo compartilhado nesta fase). Não é necessário chamar `associateMicrosoftUserWithScale(...)` na tela de login (isso é específico de `SettingsScreen.kt`, ligado à planilha local antiga; a resolução de identidade via Firebase já acontece sozinha dentro de `CalendarScreen` quando o app abre, fase 7j-1).
- **Login demo já existente**: `suspend fun loginAsDemoUser(context: Context, user: DemoUser)` em `DemoLogin.kt` já faz tudo (grava `UserSessionStorage`, `UserSession.update(...)`, carrega escala/plantão demo fake). Só chamar essa função a partir da nova tela — não reimplementar.
- **Gate por build type**: modo demo já é escondido em release via `if (BuildConfig.DEBUG) { ... }` (usado em `SettingsScreen.kt`, linha 178 e 254) — replicar exatamente o mesmo padrão (`BuildConfig.DEBUG`) na tela de login para decidir se mostra o botão "Modo Demo".
- **`EscalaSocApp()` não recebe parâmetros hoje** — não mudar a assinatura dela. O gate decide *antes* de chamá-la (ou a chama, ou mostra a tela de login/splash no lugar dela).
- **Logout já limpa a sessão corretamente** (`SettingsScreen.kt`, bloco `TextButton("Sair da conta")`, por volta da linha 357): `MicrosoftAuthManager(activity).signOut()` → `storage.clear()` → `UserSession.clear()`. Como `UserSession.isLoggedIn` é `mutableStateOf`, o Login Gate observando esse valor **já vai reagir sozinho** ao logout (recompõe e mostra a LoginScreen) — não precisa adicionar nenhum callback/navegação manual para isso. Não é necessário alterar `SettingsScreen.kt` nesta fase.

## Escopo desta fase

### 1. Novo arquivo: `ui/auth/AuthGate.kt`

Composable único responsável por decidir o que mostrar. Estrutura:

```kotlin
package br.com.leorvergani.escalasoc.ui.auth

@Composable
fun AuthGate() {
    val context = LocalContext.current
    var sessionRestored by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        UserSession.restore(UserSessionStorage(context.applicationContext))
        ScaleSessionCoordinator(context).loadPersistedScale()
        sessionRestored = true
    }

    when {
        !sessionRestored -> AuthLoadingScreen() // tela simples, mesmo fundo/estilo da LoginScreen, sem os campos/botões — só um indicador de carregamento discreto
        UserSession.isLoggedIn -> EscalaSocApp()
        else -> LoginScreen()
    }
}
```

- Mover para dentro de `AuthGate` exatamente a mesma lógica que hoje está no `LaunchedEffect(Unit)` de `MainActivity.kt` (`UserSession.restore(...)` + `ScaleSessionCoordinator(context).loadPersistedScale()`), só adicionando o `sessionRestored = true` ao final.
- `AuthLoadingScreen()` pode ser uma função privada simples no mesmo arquivo (fundo `SocBackground`, um `CircularProgressIndicator` centralizado, cor `SocPrimary`) — não precisa ser elaborada.

### 2. `MainActivity.kt`

Trocar o bloco de `setContent` para delegar ao gate:

```kotlin
setContent {
    EscalaSocTheme {
        AuthGate()
    }
}
```

Remover o `LaunchedEffect(Unit)` que fazia `UserSession.restore(...)` + `loadPersistedScale()` daqui (foi movido para dentro de `AuthGate`). Remover o import de `EscalaSocApp` se ficar sem uso direto neste arquivo; adicionar o import de `AuthGate`. **Não tocar** em `onNewIntent`, `handleDropboxRedirect`, nem no fluxo de permissão de notificação — só o corpo do `setContent`.

### 3. Novo arquivo: `ui/auth/LoginScreen.kt`

Tela cheia, sem Scaffold/bottom bar. Estrutura visual (uso de `Box` com `Modifier.fillMaxSize().background(brush)` + `Column` centralizada):

- **Fundo**: gradiente sutil escuro azul/teal sobre a paleta já existente, ex.: `Brush.verticalGradient(listOf(SocBackground, SocPrimaryContainer.copy(alpha = 0.25f), SocBackground))` (ajuste livre de alpha/paradas, mantendo escuro e sóbrio — não usar cores fora da paleta `Soc*` já existente).
- **Topo**: `SocLogo(modifier = Modifier.size(56.dp))` centralizado.
- **Título**: `"Acesso corporativo"` (`MaterialTheme.typography.headlineSmall`, `FontWeight.Bold`, `SocOnSurface`).
- **Subtítulo**: `"Use sua conta Microsoft para acessar sua escala"` (`bodyMedium`, `SocOnSurfaceVariant`).
- **Card central** (`SocCard` ou `Card` com `containerColor = SocSurfaceElevated`, cantos arredondados — reaproveitar o padrão visual já usado em outros cards do app, ex. `SocCard` de `ui/components/Common.kt` se existir; senão um `Card` simples com `CardDefaults.cardColors(containerColor = SocSurfaceElevated)`):
  - `OutlinedTextField` **desabilitado** (`enabled = false`) com label `"Usuário corporativo"`, valor vazio, apenas decorativo.
  - `OutlinedTextField` **desabilitado** (`enabled = false`) com label `"Senha"`, `visualTransformation = PasswordVisualTransformation()`, valor vazio, apenas decorativo.
  - Texto pequeno abaixo dos campos: `"A autenticação será realizada pela Microsoft"` (`bodySmall`, `SocOnSurfaceVariant`).
  - Botão principal (`Button`, `colors = ButtonDefaults.buttonColors(containerColor = SocPrimary)`, `fillMaxWidth`): texto `"Entrar com Microsoft corporativo"`. `enabled = !isLoggingIn`.
  - Se `errorMessage != null`, mostrar abaixo do botão em `AlertCritical` (import de `ui.theme.AlertCritical`), texto amigável (ex.: usar a mensagem de erro tratada, nunca o stacktrace bruto).
  - Enquanto `isLoggingIn == true`, mostrar um `CircularProgressIndicator` pequeno (ex. ao lado/dentro do botão, ou logo abaixo) e desabilitar o botão — nunca travar a tela num loading permanente (qualquer falha do MSAL tem que cair em `errorMessage` e reabilitar o botão).
- **Rodapé**: `"Acesso restrito a colaboradores autorizados"` (`bodySmall`, `SocOnSurfaceVariant`, centralizado) + versão do app abaixo, ex. `"v${BuildConfig.VERSION_NAME}"` (`labelSmall`, `SocOutline`).
- **Modo Demo** (só quando `BuildConfig.DEBUG == true`): um `TextButton` discreto abaixo do rodapé, texto `"Modo Demo"`. Ao clicar, abre um `AlertDialog` (ou um `Column` de opções revelado por `var showDemoOptions by remember { mutableStateOf(false) }`) com 3 opções: `"Teste SOC A"`, `"Teste SOC B"`, `"Aprovador SOC"`, cada uma chamando `scope.launch { runCatching { loginAsDemoUser(context.applicationContext, DemoUser.REQUESTER/TARGET/APPROVER) } }`. Em build release, esse botão inteiro não deve existir na árvore de composição (envolver em `if (BuildConfig.DEBUG) { ... }`, não só esconder visualmente).

Lógica de login Microsoft (dentro do `LoginScreen`, reproduzindo o fluxo de `SettingsScreen.kt` descrito acima):

```kotlin
val context = LocalContext.current
val activity = context.findActivity() // extensão privada duplicada neste arquivo
val scope = rememberCoroutineScope()
val storage = remember(context) { UserSessionStorage(context.applicationContext) }
var isLoggingIn by remember { mutableStateOf(false) }
var errorMessage by remember { mutableStateOf<String?>(null) }

fun onLoginClick() {
    if (activity == null) {
        errorMessage = "Não foi possível abrir o login Microsoft."
        return
    }
    errorMessage = null
    isLoggingIn = true
    scope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val auth = MicrosoftAuthManager(activity)
                val account = auth.identitySignIn()
                val token = auth.getGraphAccessTokenForCurrentAccount(MicrosoftAuthManager.IdentityScopes)
                val graphAccount = runCatching { MicrosoftGraphClient().me(token) }.getOrNull()
                val email = (graphAccount?.username ?: account.username).orEmpty().trim().lowercase()
                val displayName = (graphAccount?.displayName ?: account.displayName).orEmpty().trim()
                email to displayName
            }
        }
        isLoggingIn = false
        result.onSuccess { (email, displayName) ->
            if (email.isBlank()) {
                errorMessage = "Não foi possível identificar a conta."
            } else {
                storage.userEmail = email
                storage.userDisplayName = displayName.takeIf { it.isNotBlank() }
                UserSession.update(email, displayName)
                // UserSession.isLoggedIn passa a ser true -> AuthGate troca para EscalaSocApp() sozinho
            }
        }.onFailure {
            errorMessage = "Não foi possível conectar com a conta Microsoft. Tente novamente."
        }
    }
}
```

- Não logar token/senha em nenhum `Log.*` — só mensagens de status genéricas, iguais ao padrão já usado em `SettingsScreen.kt`.
- Não é necessário navegar manualmente para o app depois do sucesso — `UserSession.update(...)` já muda `UserSession.isLoggedIn`, e `AuthGate` (que está observando isso) recompõe sozinho para `EscalaSocApp()`.

## Regras obrigatórias

- não criar login local real, não validar usuário/senha próprios, não salvar senha em lugar nenhum — os campos de usuário/senha da tela são só visuais/desabilitados;
- não logar token nem credencial em `Log.*`;
- não recriar MSAL do zero — só consumir `MicrosoftAuthManager` como já existe;
- não alterar `MicrosoftAuthManager.kt`, `MicrosoftGraphClient.kt`, `UserSession.kt`, `UserSessionStorage.kt`, `DemoLogin.kt`, `DemoAccounts.kt`, `ScaleSessionCoordinator.kt`;
- não alterar `SettingsScreen.kt` (o fluxo de login/logout de lá continua existindo e funcionando igual, sem mudanças — a tela de Perfil não precisa saber que o Login Gate existe);
- não alterar `ScaleWorkbookParser.kt`, `PlantaoWorkbookParser.kt`, importador Firebase, `SchedulePublishService.kt`, `ActiveScheduleGateway.kt`, `LoggedMemberResolver.kt`;
- não alterar Dropbox, OneDrive, `AppUpdateManager`, Firestore rules, Cloud Functions;
- não usar Hilt, Room, Retrofit ou WorkManager;
- não quebrar a tela de Importação Firebase (`FirebaseImportScreen`), que continua um overlay dentro de `EscalaSocApp()`, só acessível depois do login;
- não quebrar o Modo Demo: os 3 perfis demo continuam funcionando, `loginAsDemoUser(...)` é só chamado a partir da `LoginScreen` sem reimplementar sua lógica, e o botão "Modo Demo" só existe em `BuildConfig.DEBUG`;
- `EscalaSocApp()` mantém a assinatura sem parâmetros;
- o app nunca deve ficar num estado sem tela nenhuma (nem branco infinito, nem loading infinito) — qualquer falha de login mostra `errorMessage` e reabilita o botão.

## Versionamento

- em `app/build.gradle.kts`: `versionCode` de `25` para `26`; `versionName` de `"1.17.0"` para `"1.18.0"` (MINOR — muda o fluxo de entrada do app de forma visível, sem quebrar dados existentes);
- rodar `./gradlew clean assembleDebug`;
- **não** copiar APK, não atualizar `version.json`, não publicar no Dropbox.

## Validação obrigatória

- rodar `./gradlew clean assembleDebug` — precisa passar. Se a build falhar por causa do JDK do ambiente (erro tipo `jlink executable ... does not exist` / `androidJdkImage`), isso é um problema de ambiente do host, não do código — nesse caso rode com `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache` antes de reportar qualquer bloqueio;
- `git diff --check` limpo;
- `git status` sem nenhum `.xls`;
- não é necessário (nem esperado) que você rode o app num emulador nesta execução — a validação manual completa (sem sessão, login Microsoft, logout, Modo Demo) será feita por Claude depois desta entrega.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar todos os arquivos criados/alterados;
- explicar como funciona o `AuthGate` (estado de sessão restaurada, decisão LoginScreen vs EscalaSocApp, como reage ao logout);
- explicar como a `LoginScreen` reutiliza o `MicrosoftAuthManager` (mesmo fluxo de `identitySignIn()`/Graph que já existia em `SettingsScreen.kt`, sem duplicar cadastro de token);
- confirmar que `SettingsScreen.kt` não foi alterado;
- confirmar como ficou o Modo Demo (botão só em debug, 3 perfis, `loginAsDemoUser` reaproveitado sem reimplementação);
- confirmar `versionCode = 26` / `versionName = "1.18.0"`;
- colar a saída final do `./gradlew clean assembleDebug`;
- informar qualquer dúvida/bloqueio.
```

# Próximo prompt para o Codex

- Fase: FASE 7j-1 — Identidade travada do técnico + botão "Atualizar" (Escala/Plantão)
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: hoje o usuário comum ainda pode trocar manualmente "quem eu sou" (colaborador/analista) por um seletor global no cabeçalho do app. Isso não é aceitável para uso real — a identidade deve vir só da conta logada. Esta fase trava isso e adiciona um botão de atualização manual (só leitura) nas telas Escala/Plantão.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo, leia por completo:
- `docs/spec/01-REGRAS-DO-PROJETO.md`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/components/CollaboratorComponents.kt` **inteiro** (`CollaboratorSelectorCard`, `CollaboratorPickerDialog`, `SelectedCollaboratorBadge`)
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/components/PremiumComponents.kt` **inteiro**, em especial `PremiumHeader` (usa `SelectedCollaboratorBadge`/`CollaboratorPickerDialog` — é o seletor global, aparece em várias telas)
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/calendar/CalendarScreen.kt` **inteiro**
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/plantao/PlantaoScreen.kt` **inteiro**
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt` **inteiro** — em especial `CollaboratorSelectorCard(...)` (por volta da linha 166) e `associateMicrosoftUserWithScale(...)`/`normalizedIdentity()` (por volta da linha 420) — é um mecanismo já existente de casar e-mail com nome da escala, só que hoje só contra a planilha local
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/ImportScaleScreen.kt` **inteiro** — em especial o uso de `CollaboratorSelectorCard(...)` (por volta da linha 218)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/ScaleSession.kt`, `ScaleSessionCoordinator.kt` (não alterar a re-leitura de `selectCollaborator`, só reaproveitar)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/UserSession.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/demo/DemoAccounts.kt`, `DemoLogin.kt`, `DemoScaleWorkbookGenerator.kt` (não alterar — só entender)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ActiveScheduleGateway.kt` (não alterar a assinatura pública, só como as telas chamam)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt`, `MemberRepository.kt`, `FirestoreMemberRepository.kt` (não alterar, só consumir `listActiveMembers`)

## Contexto importante (decisões já tomadas, não redescobrir)

- **O seletor de colaborador é global**: `SelectedCollaboratorBadge`/`CollaboratorPickerDialog` vivem dentro de `PremiumHeader`, que é renderizado em `TodayScreen`, `AlertsScreen`, `CalendarScreen`, `ImportScaleScreen` e `SettingsScreen`. Travar isso num só lugar (dentro de `PremiumHeader`) resolve a maior parte do problema de uma vez.
- **`CollaboratorSelectorCard` aparece em mais dois lugares** (`SettingsScreen.kt`, `ImportScaleScreen.kt`), fora do `PremiumHeader` — precisa tratar os três pontos.
- **Hoje o seletor funciona até no Modo Demo** (confirmado: a planilha fake do demo contém os três nomes demo — `testesoc.a`, `testesoc.b`, `aprovador.soc` — na lista de colaboradores, então o picker mostra os três e deixa trocar entre eles). Isso precisa ser travado também — a troca de persona demo só deve acontecer saindo da conta e entrando como outro usuário demo (fluxo já existente em `DemoLogin`), nunca pelo seletor.
- **`ScaleSession.selectedCollaborator` é um `var` público, sem `private set`** — pode continuar assim (não precisa virar somente-leitura na classe), mas a partir desta fase nenhuma interação de toque do usuário deve chamar `coordinator.selectCollaborator(...)` — só código automático (resolução de identidade) pode chamar isso.
- **`ActiveScheduleGateway` não faz lookup de `Member`** — hoje `CalendarScreen`/`PlantaoScreen` passam `userEmail?.substringBefore("@")` como palpite de `scaleName`, sem checar a coleção `members`. Não alterar a assinatura pública do gateway; a resolução de `Member` é uma camada nova, chamada **antes** do gateway.
- **Não existe `getMemberByEmail`/`getMemberByScaleName`** no `MemberRepository` — buscar com `listActiveMembers(teamId)` e filtrar em Kotlin, mesmo padrão já usado no resto do projeto (não criar método novo no repositório).
- **Escopo do botão "Atualizar"**: só em `CalendarScreen` e `PlantaoScreen`. `TodayScreen` fica de fora nesta fase — ela só reflete `ScaleSession.lastParseResult` e não tem nenhuma chamada própria ao `ActiveScheduleGateway` hoje; adicionar isso lá duplicaria lógica sem necessidade clara (o usuário já tem a aba Escala a um toque de distância, com seu próprio botão). Não é obrigatório mexer em `TodayScreen` nesta fase.

## Escopo desta fase

### 1. Novo arquivo: `data/session/LoggedMemberResolver.kt`

```kotlin
package br.com.leorvergani.escalasoc.data.session

object LoggedMemberResolver {
    data class Resolution(
        val scaleName: String?,
        val member: Member?,
        val found: Boolean
    )

    suspend fun resolve(
        teamId: String,
        userEmail: String?,
        localCollaborators: List<String> = emptyList(),
        memberRepository: MemberRepository = FirestoreMemberRepository()
    ): Resolution {
        // ver regras abaixo
    }
}
```

Regras de `resolve(...)`, dentro de `runCatching { withContext(Dispatchers.IO) { ... } }.getOrElse { Resolution(null, null, false) }` (qualquer falha de rede/Firestore não pode propagar exceção):

1. Se `userEmail` for nulo/vazio, retornar `Resolution(null, null, false)` direto, sem chamar o repositório.
2. Normalizar: `val normalizedEmail = userEmail.trim().lowercase()`, `val emailPrefix = normalizedEmail.substringBefore("@")`.
3. Buscar `memberRepository.listActiveMembers(teamId).getOrNull().orEmpty()`.
4. Prioridade de match:
   - primeiro `members.firstOrNull { it.email?.trim()?.lowercase() == normalizedEmail }`;
   - se não achar, `members.firstOrNull { it.scaleName.normalizedKey() == emailPrefix.normalizedKey() }` (função de normalização abaixo);
   - se achar em qualquer um dos dois, retornar `Resolution(scaleName = member.scaleName, member = member, found = true)`.
5. Se não achou nenhum `Member`, tentar o fallback local: `localCollaborators.firstOrNull { it.normalizedKey() == emailPrefix.normalizedKey() }`; se achar, retornar `Resolution(scaleName = nomeEncontrado, member = null, found = true)`.
6. Se nada bateu, retornar `Resolution(null, null, false)` — **não é exceção, é um estado normal e esperado** (usuário não cadastrado ainda).

Função de normalização privada, **copiar exatamente** o mesmo comportamento já usado em `ScaleWorkbookParser.normalizedKey()` (remover acentos, minúsculo, remover espaços):

```kotlin
private fun String.normalizedKey(): String {
    val withoutAccents = java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
        .replace(Regex("""\p{Mn}+"""), "")
    return withoutAccents.lowercase(java.util.Locale.ROOT).trim().replace(Regex("""\s+"""), "")
}
```

### 2. Travar o seletor global (`PremiumHeader`, em `PremiumComponents.kt`)

- remover a interatividade: `SelectedCollaboratorBadge` continua mostrando o nome (não remover a exibição), mas o `onClick` passado para ela deve ser sempre `null` — nunca abrir `showPicker`/`CollaboratorPickerDialog`;
- remover o bloco `if (showPicker) { CollaboratorPickerDialog(...) }` e o estado `showPicker` associado, já que não há mais como abri-lo;
- isso vale para **todas** as telas que usam `PremiumHeader` (não é preciso mudar cada tela individualmente, só o `PremiumHeader` em si).

### 3. Travar `CollaboratorSelectorCard` em `SettingsScreen.kt` e `ImportScaleScreen.kt`

Em ambos os arquivos, o `CollaboratorSelectorCard(...)` com `onSelect = { ... coordinator.selectCollaborator(...) ... }` deixa de ser interativo:

- substituir por uma exibição somente leitura do colaborador atual (ex.: reaproveitar `SummaryLine`-like `Text` já usado em outros lugares do projeto, ou um `Text` simples: `"Colaborador identificado: ${ScaleSession.selectedCollaborator ?: "não identificado"}"`);
- **não chamar `coordinator.selectCollaborator(...)` a partir de nenhum toque do usuário** nesses dois arquivos;
- se `ScaleSession.selectedCollaborator` for nulo (nenhuma identidade resolvida ainda), mostrar a mensagem de aviso: `"Não encontramos sua escala para esta conta. Verifique se seu usuário está cadastrado no time SOC."`;
- em `SettingsScreen.kt`, `associateMicrosoftUserWithScale(...)` pode continuar existindo como está (é chamada automaticamente, não por toque do usuário) — não precisa remover, só garantir que não existe mais nenhum caminho de toque manual que chame `coordinator.selectCollaborator(...)` diretamente.

### 4. `CalendarScreen.kt` — resolução de identidade + botão "Atualizar"

Adaptar o `LaunchedEffect(Unit)` que já existe (fase 7f) para uma função reaproveitável, chamada tanto na composição inicial quanto pelo botão novo:

```kotlin
var firebaseParseResult by remember { mutableStateOf<ScaleParseResult?>(null) }
var memberNotFound by remember { mutableStateOf(false) }
var isRefreshing by remember { mutableStateOf(false) }
var refreshMessage by remember { mutableStateOf<String?>(null) }
val scope = rememberCoroutineScope() // se ainda não existir na tela

suspend fun refreshFromFirebase(showMessage: Boolean) {
    val userEmail = UserSession.userEmail
    val isDemoUser = DemoUser.entries.any { it.email.equals(userEmail, ignoreCase = true) }
    if (isDemoUser) {
        if (showMessage) refreshMessage = "Modo Demo não usa o Firebase."
        return
    }
    isRefreshing = true
    val resolution = LoggedMemberResolver.resolve(
        teamId = "soc",
        userEmail = userEmail,
        localCollaborators = ScaleSession.lastParseResult?.collaborators.orEmpty()
    )
    memberNotFound = userEmail != null && !resolution.found
    if (resolution.scaleName != null && resolution.scaleName != ScaleSession.selectedCollaborator) {
        ScaleSessionCoordinator(context).selectCollaborator(resolution.scaleName)
    }
    val result = ActiveScheduleGateway.loadActiveSchedule(
        teamId = "soc",
        expectedScaleName = resolution.scaleName,
        fallbackCollaborator = ScaleSession.selectedCollaborator
    )
    firebaseParseResult = result
    isRefreshing = false
    if (showMessage) {
        refreshMessage = if (result != null) "Escala atualizada" else "Não foi possível atualizar. Mantendo dados locais."
    }
}

LaunchedEffect(Unit) { refreshFromFirebase(showMessage = false) }
```

- `context` vem de `LocalContext.current`, já deve existir ou precisar ser obtido na tela (ver como `ImportScaleScreen.kt` já faz `val context = LocalContext.current`).
- adicionar um `IconButton` (ícone `Icons.Default.Refresh` ou equivalente já usado no projeto) próximo ao cabeçalho da tela (ex.: dentro do `Row` de `CalendarMonthHeader`, ou numa posição nova ao lado — decida com bom senso, sem quebrar o layout existente), com `onClick = { scope.launch { refreshFromFirebase(showMessage = true) } }`, desabilitado (`enabled = !isRefreshing`) enquanto `isRefreshing`;
- mostrar `refreshMessage` (quando não nulo) como um `Text` discreto próximo ao botão, e limpar depois de alguns segundos **não é obrigatório** — pode ficar até a próxima ação, mantendo simples;
- mostrar o aviso de `"Não encontramos sua escala para esta conta..."` quando `memberNotFound == true` (e não for usuário demo), num `Text`/card discreto, sem travar o resto da tela;
- `val parseResult = firebaseParseResult ?: ScaleSession.lastParseResult` (já existe da fase 7f, não muda).

### 5. `PlantaoScreen.kt` — mesma lógica, adaptada para plantão

Mesma estrutura de `refreshFromFirebase`, mas:
- não precisa de `LoggedMemberResolver` (plantão mostra o quadro do time inteiro, não "meu" plantão — já é assim desde a fase 7f, não muda);
- só recarrega via `ActiveScheduleGateway.loadActiveOnCall(teamId = "soc")`;
- botão "Atualizar" no `Row` do cabeçalho que já existe (`IconButton(onClick = onBack)` + `Text("Plantão COSI")`) — adicionar um `Spacer(Modifier.weight(1f))` antes do novo `IconButton` para empurrá-lo para a direita;
- mesma mensagem de feedback (`"Plantão atualizado"` / `"Não foi possível atualizar. Mantendo dados locais."`).

## Regras obrigatórias

- não alterar `ScaleWorkbookParser.kt`, `PlantaoWorkbookParser.kt`, nem qualquer parser;
- não alterar o importador Firebase (`data/schedule/importer/`) nem `SchedulePublishService.kt`;
- não alterar Dropbox, OneDrive, `AppUpdateManager`;
- não alterar Firestore rules, não criar Cloud Functions;
- não alterar a assinatura pública de `ActiveScheduleGateway` (`loadActiveSchedule`/`loadActiveOnCall`);
- não usar Hilt, Room, Retrofit ou WorkManager;
- não permitir, em nenhum ponto da UI, que o usuário comum escolha manualmente outro colaborador — isso inclui o seletor global (`PremiumHeader`) e os dois `CollaboratorSelectorCard` (`SettingsScreen`, `ImportScaleScreen`);
- não quebrar o Modo Demo: login demo continua funcionando exatamente como hoje (`testesoc.a`, `testesoc.b`, `aprovador.soc`), e o `LoggedMemberResolver`/refresh do Firebase **nunca** deve rodar para um e-mail de `DemoUser` — a troca de persona demo continua exigindo logout e novo login;
- não quebrar o fallback local/offline já validado nas fases 7f/7e-2 — qualquer falha do `LoggedMemberResolver` ou do `ActiveScheduleGateway` deve resultar em `null`/estado seguro, nunca crash;
- ADM (enquanto logado como usuário comum via `UserSession`) fica travado na própria identidade da mesma forma — não criar nenhum recurso de "visualizar como outro técnico" nesta fase.

## Versionamento

- em `app/build.gradle.kts`: `versionCode` de `24` para `25`; `versionName` de `"1.16.0"` para `"1.17.0"` (MINOR — muda comportamento visível de identidade e adiciona funcionalidade nova, sem quebrar fluxo existente);
- rodar `./gradlew clean assembleDebug`;
- **não** copiar APK nem atualizar `version.json` — isso fica para depois da validação manual de Claude no emulador.

## Validação obrigatória

- rodar `./gradlew clean assembleDebug` — precisa passar;
- `git diff --check` limpo;
- `git status` sem nenhum `.xls`;
- não é necessário (nem esperado) que você rode o app num emulador nesta execução — a validação manual completa (usuário real, usuário inexistente, botão Atualizar, Modo Demo) será feita por Claude depois desta entrega.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar todos os arquivos criados/alterados;
- explicar como o app resolve a identidade do usuário logado (ordem de prioridade: `Member.email` → `Member.scaleName` → nome local da planilha → não encontrado);
- confirmar onde o seletor de colaborador foi travado (os três pontos: `PremiumHeader`, `SettingsScreen`, `ImportScaleScreen`) e que não há mais nenhum caminho de toque que troque colaborador manualmente;
- confirmar que o botão "Atualizar" foi criado em `CalendarScreen` e `PlantaoScreen`, e que ele não importa nem publica nada — só leitura;
- confirmar que o Modo Demo não foi alterado e continua funcionando (`testesoc.a`/`testesoc.b`/`aprovador.soc`);
- confirmar `versionCode = 25` / `versionName = "1.17.0"`;
- colar a saída final do `./gradlew clean assembleDebug`;
- informar qualquer dúvida/bloqueio.
```

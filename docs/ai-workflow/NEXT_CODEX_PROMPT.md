# Próximo prompt para o Codex

- Fase: FASE 7f — App lendo escala/plantão ativos do Firebase, com fallback local seguro
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: as fases 7b–7e-1 já criaram modelos, repositórios, importador e uma tela ADM que grava preview no Firestore como rascunho (`active = false`). Esta fase faz o app **ler** um período `active = true`, quando existir, na aba Escala e na área de Plantão — sempre com fallback seguro para o comportamento local/atual quando não houver período ativo válido.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo, leia por completo:
- `docs/spec/01-REGRAS-DO-PROJETO.md`
- `docs/spec/PROMPT_BASE_CODEX.md`
- `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md`
- `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/calendar/CalendarScreen.kt` **inteiro**
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/plantao/PlantaoScreen.kt` **inteiro**
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/ScaleSession.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/UserSession.kt` e `UserSessionStorage.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/storage/PlantaoLocalStorage.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/domain/model/ShiftDay.kt`, `ShiftType.kt`, `PlantaoShift.kt` (não alterar nenhum dos três, só ler)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/parser/ScaleParseResult.kt` (não alterar)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt`, `ScheduleEnums.kt`, `ScheduleRepository.kt`, `FirestoreScheduleRepository.kt`, `OnCallRepository.kt`, `FirestoreOnCallRepository.kt` (não alterar nenhum, só consumir)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/demo/DemoAccounts.kt` (ou onde estiver `DemoUser`/`DemoTeam`) — para saber como identificar um usuário demo
- `app/src/main/java/br/com/leorvergani/escalasoc/MainActivity.kt` — onde hoje roda `ScaleSessionCoordinator(context).loadPersistedScale()` num `LaunchedEffect(Unit)`

## Contexto importante (decisões já tomadas, não redescobrir)

- **Não existe hoje nenhuma coleção/documento "ativo" separado do que a FASE 7d-2 já grava** — `SchedulePeriod`/`OnCallPeriod` já têm o campo `active: Boolean`. "Período ativo" = documento com `active == true`. `ScheduleRepository.getActiveSchedulePeriod(teamId)` e `OnCallRepository.getActiveOnCallPeriod(teamId)` já filtram por isso — **não criar lógica nova de "o que é ativo"**, só consumir esses métodos.
- **`CalendarScreen` não tem ViewModel** — é uma Composable pura que lê `ScaleSession.lastParseResult` (`ScaleParseResult?`) direto. Se `null`/`days` vazio, mostra `DemoCalendarContent()` (mock visual fixo); senão mostra `RealCalendarContent(parseResult)`. **A forma mais segura e cirúrgica de integrar o Firebase é NÃO mexer em `ScaleSession` (o singleton global usado por outras telas), e sim manter um estado local extra dentro do próprio `CalendarScreen`** que, se preenchido, tem prioridade sobre `ScaleSession.lastParseResult` só para efeito de renderização desta tela.
- **`PlantaoScreen` também não tem ViewModel** — lê `PlantaoLocalStorage(context).load()` uma vez na composição. Mesma estratégia: estado local extra dentro do `PlantaoScreen`, sem mexer em `PlantaoLocalStorage`.
- **Identidade do usuário nas planilhas é por nome (`scaleName`), não por e-mail** — a FASE 7d-1 gravou `memberEmail = null` em todos os `ScheduleAssignment`, porque a planilha não tem e-mail. A convenção já usada em outras partes do projeto (`ScaleWorkbookParser.DefaultCollaborator = "lvergani"`) é que o "nome de escala" de alguém é a parte local do e-mail corporativo (antes do `@`). Use essa mesma convenção aqui: `val expectedScaleName = UserSession.userEmail?.substringBefore("@")`. Se não bater com nenhum `scaleName` nos assignments E `ScaleSession.selectedCollaborator` também não bater, trate como "não deu para identificar o usuário" e caia no fallback local (não é erro, é comportamento esperado).
- **Modo Demo nunca deve tentar ler o Firebase nesta fase** — para evitar qualquer corrida entre o login demo (que já popula `ScaleSession`/`PlantaoLocalStorage` com dados falsos síncronos) e uma leitura Firebase real. Antes de tentar qualquer chamada Firebase, verifique se o e-mail logado é um dos `DemoUser.entries` — se for, **pule completamente a leitura Firebase** (nem tenta), mantendo o comportamento demo exatamente como já é hoje.
- **Plantão não é "meu turno", é o quadro inteiro do time** — ao contrário da escala (pessoal), a tela de Plantão mostra todos os plantonistas. Não filtrar `OnCallAssignment` por usuário — converter todos os assignments do período ativo em `PlantaoShift`.
- **`teamId` continua hardcoded `"soc"`** para usuário real (mesmo padrão já usado em `RequestSwapDialog.resolveDemoOrFallbackTeam` e em `FirebaseImportScreen`) — não inventar resolução de time nova nesta fase.
- **`UserSession.userEmail` pode estar `null` no momento em que `CalendarScreen`/`PlantaoScreen` compõem pela primeira vez**, porque `UserSession.restore(...)` hoje só é chamado dentro de `SettingsScreen`. Adicione uma chamada a `UserSession.restore(UserSessionStorage(context.applicationContext))` no `LaunchedEffect(Unit)` que já existe em `MainActivity.kt` (o mesmo que chama `ScaleSessionCoordinator(context).loadPersistedScale()`), **antes** dessa linha ou logo depois — é uma chamada idempotente e barata (leitura de SharedPreferences), só garante que o e-mail já esteja disponível quando as telas compuserem.

## Escopo desta fase

### 1. Novo arquivo: `data/schedule/ActiveScheduleGateway.kt`

Objeto/classe isolada, sem estado, sem duplicar os repositórios existentes:

```kotlin
package br.com.leorvergani.escalasoc.data.schedule

// imports conforme necessário

object ActiveScheduleGateway {

    suspend fun loadActiveSchedule(
        teamId: String,
        expectedScaleName: String?,
        fallbackCollaborator: String?,
        scheduleRepository: ScheduleRepository = FirestoreScheduleRepository()
    ): br.com.leorvergani.escalasoc.data.parser.ScaleParseResult? {
        // ver regras abaixo
    }

    suspend fun loadActiveOnCall(
        teamId: String,
        onCallRepository: OnCallRepository = FirestoreOnCallRepository()
    ): br.com.leorvergani.escalasoc.domain.model.PlantaoData? {
        // ver regras abaixo
    }
}
```

**`loadActiveSchedule`**, dentro de `runCatching { withContext(Dispatchers.IO) { ... } }.getOrNull()` (qualquer exceção → `null`, nunca propagar):

1. `val period = scheduleRepository.getActiveSchedulePeriod(teamId).getOrNull() ?: return@withContext null`. Se `!period.active`, retornar `null` (defensivo, mesmo já sendo filtrado pelo repositório).
2. `val assignments = scheduleRepository.listScheduleAssignments(teamId, period.periodId).getOrNull().orEmpty()`. Se vazio, retornar `null` (nada útil para mostrar).
3. Determinar o nome a filtrar: `val targetName = expectedScaleName?.takeIf { name -> assignments.any { it.scaleName.equals(name, ignoreCase = true) } } ?: fallbackCollaborator?.takeIf { name -> assignments.any { it.scaleName.equals(name, ignoreCase = true) } }`. Se `targetName == null`, retornar `null` (não foi possível identificar o usuário nos dados do Firebase — cai no fallback local, não é erro).
4. Filtrar assignments do `targetName` (case-insensitive), converter cada um para `ShiftDay` (função auxiliar privada `ScheduleAssignment.toShiftDay(otherAssignmentsSameDate: List<ScheduleAssignment>)`):
   - `date = date`; `dayOfWeek = date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("pt-BR"))`;
   - resolver `ShiftType`: se `assignmentType == AssignmentType.WORK_SHIFT` e `shiftId` não nulo, `ShiftType.entries.firstOrNull { it.code == shiftId } ?: ShiftType.INDEFINIDO`; caso contrário mapear `assignmentType` para `ShiftType` assim: `OFF → FOLGA`, `VACATION → FERIAS`, `ABSENCE → AFASTAMENTO`, `HOLIDAY → FOLGA`, `NOTE_ONLY → INDEFINIDO`, `BUSINESS_DAY`/`ON_CALL` (não devem ocorrer nesta fase de escala 6x1, mas se ocorrerem) `→ INDEFINIDO`;
   - `label = type.label` (mais simples e seguro que tentar reconstruir o texto original);
   - `startTime`/`endTime`: `assignment.startDateTime?.toLocalTime()?.toString()` / `assignment.endDateTime?.toLocalTime()?.toString()` (podem ser `null`, ex. `HORA_EXTRA`);
   - `crossesMidnight = assignment.startDateTime != null && assignment.endDateTime != null && assignment.endDateTime.toLocalDate() != assignment.startDateTime.toLocalDate()`;
   - `sourceStatus = assignment.reason`; `notes = assignment.note`;
   - `teamMembers`: nomes de outros assignments do mesmo `date` com `assignmentType == WORK_SHIFT` e mesmo `shiftId`, excluindo o próprio `targetName` (case-insensitive), sem duplicar;
   - `isRealData = true`.
5. Montar e retornar:
   ```kotlin
   ScaleParseResult(
       fileName = "firebase:$teamId:${period.periodId}",
       periodStart = period.startDate,
       periodEnd = period.endDate,
       sheetNames = emptyList(),
       collaborators = assignments.map { it.scaleName }.distinct(),
       selectedCollaborator = targetName,
       days = mappedDays.sortedBy { it.date },
       warnings = emptyList(),
       errors = emptyList(),
       hasEscalaSheet = true,
       hasEscalistasSheet = true
   )
   ```

**`loadActiveOnCall`**, mesma estrutura defensiva:

1. `val period = onCallRepository.getActiveOnCallPeriod(teamId).getOrNull() ?: return@withContext null`; se `!period.active`, `null`.
2. `val assignments = onCallRepository.listOnCallAssignments(teamId, period.periodId).getOrNull().orEmpty()`; se vazio, `null`.
3. Converter cada `OnCallAssignment` em `PlantaoShift(id = onCallId, plantonista = scaleName, startDateTime = startDateTime, endDateTime = endDateTime, durationHours = Duration.between(startDateTime, endDateTime).toMinutes() / 60.0, source = label)`.
4. Retornar `PlantaoData(shifts = convertidos.sortedBy { it.startDateTime }, startDateTime = convertidos.minOf { it.startDateTime }, endDateTime = convertidos.maxOf { it.endDateTime }, importDateTime = java.time.LocalDateTime.now(), source = "Firebase (${period.name})", warnings = emptyList())`.

### 2. `ui/calendar/CalendarScreen.kt` — mudança mínima

- adicionar `var firebaseParseResult by remember { mutableStateOf<br.com.leorvergani.escalasoc.data.parser.ScaleParseResult?>(null) }`;
- adicionar `LaunchedEffect(Unit)` que: lê `UserSession.userEmail`; se for e-mail de `DemoUser`, não faz nada; senão chama `ActiveScheduleGateway.loadActiveSchedule(teamId = "soc", expectedScaleName = UserSession.userEmail?.substringBefore("@"), fallbackCollaborator = ScaleSession.selectedCollaborator)` e atribui o resultado a `firebaseParseResult` (pode ser `null`, tudo bem);
- trocar a leitura `val parseResult = ScaleSession.lastParseResult` por `val parseResult = firebaseParseResult ?: ScaleSession.lastParseResult` — **o resto da tela (`RealCalendarContent`, `DemoCalendarContent`, `TeamOnDutyCard`, etc.) não muda**, porque continua recebendo o mesmo tipo `ScaleParseResult?` de sempre;
- **não remover, não modificar `TeamOnDutyCard`** — ela continua lendo do arquivo persistido local via `DayShiftsReader`; se não houver arquivo local (usuário só tem dados via Firebase), ela já deve lidar com a ausência do arquivo do jeito que já lida hoje (path de arquivo ausente/erro) — não é escopo desta fase consertar isso, só não pode crashar (confirme lendo o código atual; se já for seguro, ótimo, não mexa).

### 3. `ui/plantao/PlantaoScreen.kt` — mudança mínima

- adicionar `var firebasePlantaoData by remember { mutableStateOf<br.com.leorvergani.escalasoc.domain.model.PlantaoData?>(null) }`;
- `LaunchedEffect(Unit)`: mesma checagem de usuário demo (pular se demo); senão chamar `ActiveScheduleGateway.loadActiveOnCall(teamId = "soc")` e atribuir a `firebasePlantaoData`;
- onde a tela hoje usa `plantaoData` (vindo de `storage.load()`) para decidir entre `PlantaoEmptyStateCard` e o conteúdo real, trocar para `val effectivePlantaoData = firebasePlantaoData ?: plantaoData` e usar essa variável daí em diante — **não alterar `PlantaoLocalStorage`, não persistir o resultado do Firebase em disco**, é só uma prioridade de exibição em memória.

### 4. `MainActivity.kt` — uma linha

No `LaunchedEffect(Unit)` que já existe (onde roda `ScaleSessionCoordinator(context).loadPersistedScale()`), adicionar `UserSession.restore(UserSessionStorage(context.applicationContext))` (import necessário). Não criar um novo `LaunchedEffect`, só adicionar a chamada dentro do que já existe.

## Regras obrigatórias

- não alterar `ScaleWorkbookParser.kt`, `PlantaoWorkbookParser.kt`, nem qualquer parser;
- não alterar Dropbox, OneDrive ou o fluxo de atualização do app;
- não alterar `ScaleSession.kt`, `PlantaoLocalStorage.kt`, `ScaleSessionCoordinator.kt` (a integração fica isolada nas telas + no novo gateway, não nesses arquivos centrais);
- não alterar `data/schedule/ScheduleModels.kt`, `ScheduleEnums.kt`, nem qualquer repositório/mapper/importador das fases 7b–7e — só consumir;
- não alterar `FirebaseImportScreen.kt` a não ser que seja estritamente necessário (não deveria ser);
- não mexer em bottom navigation, não mover telas, não criar navegação nova;
- não publicar/ativar nada automaticamente — esta fase só **lê** `active = true`, nunca escreve;
- não deixar a tela em loading infinito nem em branco: o conteúdo local/demo deve aparecer imediatamente (como já acontece hoje), e só é substituído pelo conteúdo Firebase se e quando a busca resolver com dados válidos; qualquer falha de rede/permissão/parsing deve resultar em `null` (silencioso, com só um `Log.w`/`Log.e` de aviso), nunca crash, nunca troca para um estado vazio;
- não usar Hilt, Room, Retrofit ou WorkManager;
- não commitar arquivos `.xls`.

## Versionamento

- em `app/build.gradle.kts`: `versionCode` de `22` para `23`; `versionName` de `"1.14.0"` para `"1.15.0"`;
- rodar `./gradlew clean assembleDebug`;
- **não** copiar APK nem atualizar `version.json` — isso é feito por Claude depois da validação manual no emulador (inclusive testando o caminho "com período ativo", que exige ativar e depois desativar um período de teste no Firestore — não é algo para o Codex fazer nesta execução).

## Validação obrigatória

- rodar `./gradlew clean assembleDebug` — precisa passar;
- `git diff --check` limpo;
- `git status` sem nenhum `.xls`;
- não é necessário (nem esperado) que você rode o app num emulador nesta execução — a validação manual completa (fallback local hoje, leitura Firebase com período ativo simulado, reversão) será feita por Claude depois desta entrega.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar todos os arquivos criados/alterados;
- confirmar que nenhum parser, Dropbox, OneDrive, update, `ScheduleModels`/`ScheduleEnums`/repositórios/mapper das fases 7b-7e-1 foi alterado;
- explicar a decisão de identidade (e-mail → nome de escala pela parte local do e-mail, com fallback para `ScaleSession.selectedCollaborator`) e onde ela está implementada;
- explicar como o modo Demo é protegido de qualquer leitura Firebase;
- confirmar `versionCode = 23` / `versionName = "1.15.0"`;
- colar a saída final do `./gradlew clean assembleDebug`;
- informar qualquer dúvida/bloqueio, inclusive qualquer limitação conhecida (ex.: mapeamento de `AssignmentType` para `ShiftType` é aproximado para status que não são turno de trabalho).
```

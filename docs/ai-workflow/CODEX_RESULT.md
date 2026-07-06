Implementado e registrado em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Principais pontos:
- Criado `ActiveScheduleGateway` para ler escala e plantão ativos do Firebase com fallback `null`.
- `CalendarScreen` e `PlantaoScreen` agora priorizam dados Firebase em estado local, sem mexer em `ScaleSession` nem `PlantaoLocalStorage`.
- Modo Demo pula completamente a leitura Firebase.
- `MainActivity` restaura `UserSession` no `LaunchedEffect` existente.
- Versão atualizada para `versionCode = 23` e `versionName = "1.15.0"`.

Validações:
- `./gradlew clean assembleDebug` passou.
- `git diff --check` limpo.
- `git status` não mostra `.xls`/`.xlsx` criado ou alterado.

Observação: já havia alterações não relacionadas antes da execução em `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/`; não mexi nelas.
epository.kt`, `OnCallRepository.kt`, `FirestoreOnCallRepository.kt` e mappers/importadores das fases 7b-7e-1 não foram alterados.
- `ScaleSession.kt`, `PlantaoLocalStorage.kt` e `ScaleSessionCoordinator.kt` não foram alterados.
- Nenhum fluxo publica, ativa ou escreve períodos no Firebase; esta fase só lê documentos com `active = true`.

## Implementação

- `ActiveScheduleGateway.loadActiveSchedule(...)` consome `ScheduleRepository.getActiveSchedulePeriod(teamId)` e `listScheduleAssignments(...)`, converte o colaborador identificado para `ScaleParseResult` e retorna `null` em qualquer falha/ausência de dados.
- `ActiveScheduleGateway.loadActiveOnCall(...)` consome `OnCallRepository.getActiveOnCallPeriod(teamId)` e `listOnCallAssignments(...)`, converte todos os plantões do período ativo para `PlantaoData` e retorna `null` em qualquer falha/ausência de dados.
- `CalendarScreen` mantém estado local `firebaseParseResult`; quando preenchido, ele tem prioridade sobre `ScaleSession.lastParseResult` apenas para renderização da aba Escala.
- `PlantaoScreen` mantém estado local `firebasePlantaoData`; quando preenchido, ele tem prioridade sobre `PlantaoLocalStorage.load()` apenas em memória, sem persistir Firebase em disco.
- `MainActivity` agora chama `UserSession.restore(UserSessionStorage(context.applicationContext))` no `LaunchedEffect(Unit)` existente, antes de `ScaleSessionCoordinator(context).loadPersistedScale()`.

## Identidade do usuário

- A identidade da escala é resolvida em `CalendarScreen` e aplicada em `ActiveScheduleGateway.loadActiveSchedule(...)`.
- O app usa `UserSession.userEmail?.substringBefore("@")` como `expectedScaleName`.
- Se esse nome não existir nos `ScheduleAssignment.scaleName`, o gateway tenta `ScaleSession.selectedCollaborator` como fallback.
- Se nenhum dos dois bater com os nomes do período ativo, o gateway retorna `null` e a tela mantém o fallback local/demo.

## Proteção do modo Demo

- `CalendarScreen` e `PlantaoScreen` verificam `DemoUser.entries.any { it.email.equals(UserSession.userEmail, ignoreCase = true) }`.
- Se o usuário logado for demo, a tela pula completamente a leitura Firebase; não chama `ActiveScheduleGateway`.
- Isso preserva o comportamento síncrono atual em que o login demo popula `ScaleSession` e `PlantaoLocalStorage`.

## Versionamento

- `versionCode = 23`
- `versionName = "1.15.0"`

## Validação

- `./gradlew clean assembleDebug`: passou.
- `git diff --check`: limpo.
- `git status --short`: não há `.xls`/`.xlsx` criado ou alterado nesta execução.

Saída final do build:

```text
> Task :app:compileDebugKotlin
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:83:17 'fun acquireTokenSilentAsync(p0: Array<(out) String!>, p1: String, p2: SilentAuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:104:17 'fun acquireToken(p0: Activity, p1: Array<(out) String!>, p2: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:139:17 'fun signIn(p0: Activity, p1: String?, p2: Array<(out) String!>, p3: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/components/Common.kt:146:43 'val Icons.Filled.Help: ImageVector' is deprecated. Use the AutoMirrored version at Icons.AutoMirrored.Filled.Help.

> Task :app:processDebugJavaRes
> Task :app:compileDebugJavaWithJavac
> Task :app:mergeDebugJavaResource
> Task :app:dexBuilderDebug
> Task :app:mergeProjectDexDebug
> Task :app:packageDebug
> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 1m 33s
40 actionable tasks: 40 executed
Configuration cache entry stored.
```

## Dúvidas, bloqueios e limitações conhecidas

- Sem bloqueios.
- O mapeamento de `AssignmentType` para `ShiftType` é aproximado para status que não são turno de trabalho: `OFF/HOLIDAY -> FOLGA`, `VACATION -> FERIAS`, `ABSENCE -> AFASTAMENTO`; `BUSINESS_DAY`, `ON_CALL`, `NOTE_ONLY` e `WORK_SHIFT` sem `shiftId` viram `INDEFINIDO`.
- `TeamOnDutyCard` continua lendo o arquivo local persistido via `DayShiftsReader`, como solicitado. Se o usuário tiver apenas dados Firebase e nenhum arquivo local, o card permanece seguro e mostra equipe vazia.

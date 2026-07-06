# Próximo prompt para o Codex

- Fase: FASE 7c — Repositórios Firestore da escala (Member, Schedule, OnCall)
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: FASE 7b (+ microfases 7b.1 e 7b.2) já criou os modelos Kotlin puros em `data/schedule/` (`Member`, `WorkPattern`, `ShiftDefinition`, `SchedulePeriod`, `ScheduleAssignment`, `OnCallPeriod`, `OnCallAssignment`, `SourceFileRecord`, `ImportJob`). Esta fase cria os repositórios Firestore (interface + implementação + mapper) para esses modelos, seguindo exatamente o mesmo padrão já usado em `data/team/` e `data/swap/`. Ainda sem UI, sem importador, sem dashboard.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo:
- leia `docs/spec/01-REGRAS-DO-PROJETO.md`;
- leia `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md` e `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`;
- leia por completo `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt` e `ScheduleEnums.kt` (modelos já existentes, criados nas fases 7b/7b.1/7b.2 — não alterar estes dois arquivos);
- leia o padrão de repositório/mapper Firestore já usado no projeto, para copiar o mesmo estilo exatamente:
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/team/TeamRepository.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/team/FirestoreTeamRepository.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/team/TeamFirestoreMapper.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapRepository.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/FirestoreShiftSwapRepository.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapFirestoreMapper.kt`

Objetivo: criar 3 repositórios Firestore para os modelos de `data/schedule/`, sem UI, sem importador, sem dashboard. Isso é a FASE 7c de um plano maior (specs 20/21). Nenhuma fase depois desta está autorizada agora.

## Escopo desta fase

Criar, dentro de `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/`:

1. `MemberRepository.kt` (interface) + `FirestoreMemberRepository.kt` (implementação) + `MemberFirestoreMapper.kt`
2. `ScheduleRepository.kt` (interface) + `FirestoreScheduleRepository.kt` (implementação) + `ScheduleFirestoreMapper.kt`
3. `OnCallRepository.kt` (interface) + `FirestoreOnCallRepository.kt` (implementação) + `OnCallFirestoreMapper.kt`

Padrão obrigatório (copiar exatamente do `TeamRepository`/`FirestoreTeamRepository`/`TeamFirestoreMapper`):
- interface com `suspend fun ...: Result<T>`, implementação `class Firestore...Repository(private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance())`;
- cada método envolve o corpo em `runCatching { withContext(Dispatchers.IO) { ... } }`;
- `Task<T>` do Firebase aguardado via `suspendCancellableCoroutine` (mesma extensão privada `awaitTask()` duplicada no arquivo, como já é feito em `FirestoreTeamRepository.kt`/`FirestoreShiftSwapRepository.kt` — não criar um utilitário compartilhado novo);
- queries simples (`whereEqualTo`) para evitar índice composto; filtrar o restante em Kotlin depois de buscar, igual ao `fetchActiveTeams()`/`fetchAllTeams()`;
- mapper em arquivo separado, com `fun X.toFirestoreMap(): Map<String, Any?>` e `fun DocumentSnapshot.toXOrNull(): X?` / `fun Map<String, Any?>.toXOrNull(): X?`, defensivo (retorna `null` em campo ausente/inválido em vez de lançar exceção), com os helpers privados `string()`, `boolean()`, `stringList()`, `timestamp()`/`toTimestamp()` reimplementados no arquivo (mesmo padrão de duplicação do `TeamFirestoreMapper.kt`, não extrair para util compartilhado);
- converter `LocalDate`/`LocalTime`/`LocalDateTime` para `String` no formato ISO-8601 (`toString()`/`LocalDate.parse(...)` etc.), do mesmo jeito que `ShiftSwapFirestoreMapper.kt` já faz — leia esse arquivo antes de implementar para copiar a técnica exata;
- documento Firestore usa como ID o campo `*Id` do modelo (ex.: `member.memberId`, `pattern.patternId`), igual ao `teamId` em `TeamConfig`;
- nomes de coleção: `members`, `work_patterns`, `shift_definitions`, `schedule_periods`, `schedule_assignments`, `oncall_periods`, `oncall_assignments` (todos em `snake_case`, como já é `shift_swap_requests`).

**Fora do escopo desta fase**: `source_files` e `import_jobs` ficam para a FASE 7d (importador), que é quem realmente vai gerar esses documentos. Não criar repositório para eles agora.

### 1. `MemberRepository`

```kotlin
interface MemberRepository {
    suspend fun listMembers(teamId: String): Result<List<Member>>
    suspend fun listActiveMembers(teamId: String): Result<List<Member>>
    suspend fun getMemberById(teamId: String, memberId: String): Result<Member?>
    suspend fun upsertMember(member: Member): Result<Unit>
}
```

Coleção `members`, documento por `memberId`. `listMembers`/`listActiveMembers` filtram por `teamId` (query simples) e, no caso de `listActiveMembers`, por `active == true` filtrado em Kotlin após a busca (mesmo padrão de `fetchActiveTeams`).

### 2. `ScheduleRepository`

```kotlin
interface ScheduleRepository {
    suspend fun listWorkPatterns(teamId: String): Result<List<WorkPattern>>
    suspend fun getWorkPatternById(teamId: String, patternId: String): Result<WorkPattern?>
    suspend fun upsertWorkPattern(pattern: WorkPattern): Result<Unit>

    suspend fun listShiftDefinitions(teamId: String): Result<List<ShiftDefinition>>
    suspend fun upsertShiftDefinition(shift: ShiftDefinition): Result<Unit>

    suspend fun listSchedulePeriods(teamId: String): Result<List<SchedulePeriod>>
    suspend fun getActiveSchedulePeriod(teamId: String): Result<SchedulePeriod?>
    suspend fun upsertSchedulePeriod(period: SchedulePeriod): Result<Unit>

    suspend fun listScheduleAssignments(teamId: String, periodId: String): Result<List<ScheduleAssignment>>
    suspend fun listScheduleAssignmentsForMember(teamId: String, periodId: String, memberId: String): Result<List<ScheduleAssignment>>
    suspend fun upsertScheduleAssignment(assignment: ScheduleAssignment): Result<Unit>
}
```

Coleções: `work_patterns` (doc por `patternId`), `shift_definitions` (doc por `shiftId`), `schedule_periods` (doc por `periodId`), `schedule_assignments` (doc por `assignmentId`).

- `getActiveSchedulePeriod`: busca por `teamId` (query simples) e filtra `active == true` em Kotlin, retorna o primeiro encontrado ou `null`.
- `listScheduleAssignments`: query simples por `teamId`, filtra `periodId` em Kotlin.
- `listScheduleAssignmentsForMember`: mesma base de `listScheduleAssignments`, filtra também por `memberId` em Kotlin.

### 3. `OnCallRepository`

```kotlin
interface OnCallRepository {
    suspend fun listOnCallPeriods(teamId: String): Result<List<OnCallPeriod>>
    suspend fun getActiveOnCallPeriod(teamId: String): Result<OnCallPeriod?>
    suspend fun upsertOnCallPeriod(period: OnCallPeriod): Result<Unit>

    suspend fun listOnCallAssignments(teamId: String, periodId: String): Result<List<OnCallAssignment>>
    suspend fun upsertOnCallAssignment(assignment: OnCallAssignment): Result<Unit>
}
```

Coleções: `oncall_periods` (doc por `periodId`), `oncall_assignments` (doc por `onCallId`). Mesma lógica de filtragem em Kotlin descrita acima para `ScheduleRepository`.

## Regras obrigatórias

- não alterar `data/schedule/ScheduleModels.kt` nem `ScheduleEnums.kt`;
- não duplicar `TeamRepository`/`FirestoreTeamRepository`/`ShiftSwapRepository`/`FirestoreShiftSwapRepository` — só ler como referência de estilo;
- não criar repositório para `source_files`/`import_jobs` (fica para a FASE 7d);
- não criar UI, tela, dashboard;
- não alterar o parser (`data/parser/`);
- não alterar `CalendarScreen`, `PlantaoScreen`, nem qualquer outra tela;
- não alterar Dropbox, OneDrive ou atualização do app;
- não mexer nos arquivos `.xls` de fixture (`/home/lvergani/Downloads/Escala-SOC-Controle-Julho.xls`, `/home/lvergani/Downloads/Relatorio-PlantaoCOSI.xls`);
- não usar Hilt, Room, Retrofit ou WorkManager;
- não criar Firestore rules;
- não alterar `versionCode`/`versionName` em `app/build.gradle.kts` — repositório sem uso visível no app não é liberação de funcionalidade.

Arquivos que você PODE criar (só dentro desta pasta):
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/MemberRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/FirestoreMemberRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/MemberFirestoreMapper.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/FirestoreScheduleRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleFirestoreMapper.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/OnCallRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/FirestoreOnCallRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/OnCallFirestoreMapper.kt`

Nenhum outro arquivo do projeto deve ser modificado.

## Validação

- rodar `./gradlew clean assembleDebug`;
- `git diff --check` limpo;
- não copiar APK;
- não atualizar `version.json`;
- não alterar `versionCode`/`versionName`.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar os 9 arquivos criados e um resumo do que cada um contém;
- confirmar que `ScheduleModels.kt`/`ScheduleEnums.kt` não foram alterados;
- confirmar que nenhum repositório/mapper existente (`team`, `swap`) foi alterado;
- confirmar que nenhuma tela, parser, Dropbox, OneDrive ou Gradle foi tocado;
- confirmar que `versionCode`/`versionName` permanecem inalterados;
- informar se `./gradlew clean assembleDebug` passou, colando a saída final (sucesso ou erro completo);
- informar qualquer dúvida/bloqueio, inclusive qualquer ambiguidade encontrada na conversão de `LocalDate`/`LocalTime`/`LocalDateTime` para Firestore.
```

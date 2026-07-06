# Próximo prompt para o Codex

- Fase: FASE 7b — Modelos Kotlin da escala Firebase (jornadas/turnos/atribuições/plantão)
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: as specs `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md` e `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md` já definem a arquitetura de dados para migrar a escala para Firestore, de forma genérica (jornadas 6x1, administrativa, híbrida, plantão) e multi-time (SOC, NOC, Segurança da Informação). Esta fase cria **somente os modelos Kotlin puros** dessa arquitetura — nenhum repositório, mapper, UI ou parser ainda.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo:
- leia `docs/spec/01-REGRAS-DO-PROJETO.md`;
- leia por completo `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md`;
- leia por completo `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`;
- leia os modelos já existentes, para seguir o mesmo estilo e não duplicar nada:
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/team/TeamModels.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapModels.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/domain/model/ShiftDay.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/domain/model/ShiftType.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/domain/model/PlantaoShift.kt`

Objetivo: criar **apenas modelos Kotlin puros** (data classes/enums, sem lógica de I/O) para a nova arquitetura de escala/jornada/plantão descrita nas specs 20 e 21. Isso é só a FASE 7b de um plano maior (7a spec → 7b modelos → 7c repositórios → 7d importador → ... → 7i segurança). Nenhuma fase depois desta está autorizada agora.

## Escopo desta fase

Somente modelos/data classes/enums em Kotlin puro. Nada além disso:

- SEM `FirestoreRepository`/interface de repositório;
- SEM mapper Firestore (`toFirestoreMap`, `toXOrNull`, etc.);
- SEM UI, SEM tela nova, SEM alteração de tela existente;
- SEM alteração do parser;
- SEM dashboard;
- SEM Firestore rules;
- SEM alteração de `versionCode`/`versionName` — modelo novo sem uso visível no app não é liberação de funcionalidade, é preparação interna.

## 1. Criar pacote novo

`app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/`

## 2. Criar os arquivos

Pode dividir em dois arquivos para manter organizado, mas sem exagerar:

- `ScheduleEnums.kt` — todos os enums.
- `ScheduleModels.kt` — todas as data classes.

### `ScheduleEnums.kt`

```kotlin
package br.com.leorvergani.escalasoc.data.schedule

enum class WorkPatternType {
    SHIFT_6X1,
    BUSINESS_DAYS_FIXED,
    HYBRID_BUSINESS_DAYS,
    ON_CALL_ONLY,
    CUSTOM
}

enum class AssignmentType {
    WORK_SHIFT,
    BUSINESS_DAY,
    ON_CALL,
    OFF,
    VACATION,
    ABSENCE,
    HOLIDAY,
    NOTE_ONLY
}

enum class LocationMode {
    PRESENTIAL,
    REMOTE,
    HYBRID,
    NOT_APPLICABLE
}

enum class ScheduleSourceType {
    MANUAL_IMPORT,
    FIREBASE_DASHBOARD,
    DEMO,
    ONEDRIVE,
    DROPBOX
}

enum class SourceFileType {
    SCALE,
    ON_CALL,
    MEMBERS,
    OTHER
}

enum class ImportJobStatus {
    PENDING,
    PREVIEW_READY,
    PUBLISHED,
    FAILED,
    CANCELLED
}
```

### `ScheduleModels.kt`

Data classes, seguindo exatamente os campos abaixo (nomes e tipos), no mesmo estilo de `TeamModels.kt`/`ShiftSwapModels.kt` (imports `java.time.Instant`/`LocalDate`/`LocalTime`/`LocalDateTime`, sem kotlinx-datetime, sem anotação de serialização):

```kotlin
package br.com.leorvergani.escalasoc.data.schedule

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class WorkPattern(
    val patternId: String,
    val teamId: String,
    val name: String,
    val type: WorkPatternType,
    val weekdays: List<String> = emptyList(),
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val breakStart: LocalTime? = null,
    val breakEnd: LocalTime? = null,
    val dailyHours: Double? = null,
    val locationMode: LocationMode = LocationMode.NOT_APPLICABLE,
    val allowedShiftIds: List<String> = emptyList(),
    val restRules: Map<String, String> = emptyMap(),
    val active: Boolean = true,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class ShiftDefinition(
    val shiftId: String,
    val teamId: String,
    val name: String,
    val shortLabel: String,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val crossesMidnight: Boolean = false,
    val colorKey: String? = null,
    val active: Boolean = true,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class SchedulePeriod(
    val periodId: String,
    val teamId: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val sourceType: ScheduleSourceType,
    val sourceFileId: String? = null,
    val active: Boolean = true,
    val publishedAt: Instant? = null,
    val publishedBy: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class ScheduleAssignment(
    val assignmentId: String,
    val teamId: String,
    val periodId: String,
    val memberId: String? = null,
    val memberEmail: String? = null,
    val scaleName: String,
    val date: LocalDate,
    val assignmentType: AssignmentType,
    val shiftId: String? = null,
    val shiftName: String? = null,
    val startDateTime: LocalDateTime? = null,
    val endDateTime: LocalDateTime? = null,
    val breakStartDateTime: LocalDateTime? = null,
    val breakEndDateTime: LocalDateTime? = null,
    val locationMode: LocationMode = LocationMode.NOT_APPLICABLE,
    val dailyHours: Double? = null,
    val reason: String? = null,
    val note: String? = null,
    val sourceFileId: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class OnCallPeriod(
    val periodId: String,
    val teamId: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val active: Boolean = true,
    val sourceFileId: String? = null,
    val publishedAt: Instant? = null,
    val publishedBy: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class OnCallAssignment(
    val onCallId: String,
    val teamId: String,
    val periodId: String? = null,
    val memberId: String? = null,
    val memberEmail: String? = null,
    val scaleName: String,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val label: String,
    val sourceFileId: String? = null,
    val active: Boolean = true,
    val notes: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class SourceFileRecord(
    val sourceFileId: String,
    val teamId: String,
    val fileName: String,
    val fileType: SourceFileType,
    val storagePath: String? = null,
    val importedAt: Instant? = null,
    val importedBy: String? = null,
    val parserVersion: String? = null,
    val checksum: String? = null,
    val status: ImportJobStatus = ImportJobStatus.PENDING,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val createdAt: Instant,
    val updatedAt: Instant
)

data class ImportJob(
    val jobId: String,
    val teamId: String,
    val sourceFileId: String? = null,
    val importType: SourceFileType,
    val startedAt: Instant,
    val finishedAt: Instant? = null,
    val status: ImportJobStatus = ImportJobStatus.PENDING,
    val warnings: List<String> = emptyList(),
    val errors: List<String> = emptyList(),
    val createdAssignmentsCount: Int = 0,
    val createdBy: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)
```

### Helpers opcionais (só se ficarem simples, uma linha cada, no mesmo estilo de `TeamModels.kt`)

Ao final de `ScheduleModels.kt`, ou em `ScheduleModels.kt` mesmo (não criar arquivo extra só para isso):

```kotlin
fun ScheduleAssignment.isWork(): Boolean =
    assignmentType == AssignmentType.WORK_SHIFT || assignmentType == AssignmentType.BUSINESS_DAY

fun ScheduleAssignment.isOff(): Boolean =
    assignmentType == AssignmentType.OFF || assignmentType == AssignmentType.VACATION || assignmentType == AssignmentType.ABSENCE || assignmentType == AssignmentType.HOLIDAY

fun ScheduleAssignment.isBusinessDay(): Boolean =
    assignmentType == AssignmentType.BUSINESS_DAY

fun ScheduleAssignment.crossesMidnight(): Boolean =
    startDateTime != null && endDateTime != null && endDateTime.toLocalDate().isAfter(startDateTime.toLocalDate())

fun OnCallAssignment.durationHours(): Double =
    java.time.Duration.between(startDateTime, endDateTime).toMinutes() / 60.0
```

Se algum desses helpers não ficar trivial de escrever corretamente (uma linha, sem lógica de borda complexa), pode omitir — não é obrigatório, é só conveniência.

## Regras obrigatórias

- não duplicar `TeamConfig` — `teams` já existe em `data/team/TeamModels.kt`, esta fase não cria um "Team" novo;
- não alterar `ShiftDay`, `ShiftType`, `PlantaoShift`, nem qualquer arquivo em `domain/model/`;
- não alterar o parser (`data/parser/`);
- não alterar `CalendarScreen`, `PlantaoScreen`, nem qualquer outra tela;
- não criar repositório (nenhuma interface `*Repository`, nenhuma classe `Firestore*Repository`);
- não criar mapper Firestore;
- não criar dashboard;
- não criar Firestore rules;
- não mexer em Dropbox, OneDrive ou atualização do app;
- não mexer nos arquivos `.xls` de fixture (`/home/lvergani/Downloads/Escala-SOC-Controle-Julho.xls`, `/home/lvergani/Downloads/Relatorio-PlantaoCOSI.xls`) — nem ler, nem copiar, nem commitar;
- não usar Hilt, Room, Retrofit ou WorkManager;
- não alterar `versionCode`/`versionName` em `app/build.gradle.kts`.

Arquivos que você PODE criar (só dentro desta pasta):
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleEnums.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt`

Nenhum outro arquivo do projeto deve ser modificado.

## Validação

- rodar `./gradlew clean assembleDebug`;
- `git diff --check` limpo;
- não copiar APK;
- não atualizar `version.json`;
- não alterar `versionCode`/`versionName`.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar os arquivos criados e um resumo do que cada um contém;
- confirmar que nenhum arquivo fora de `data/schedule/` foi alterado;
- confirmar que `TeamConfig`, `ShiftDay`, `ShiftType`, `PlantaoShift` e o parser não foram tocados;
- confirmar que `versionCode`/`versionName` permanecem inalterados;
- informar se `./gradlew clean assembleDebug` passou, colando a saída final (sucesso ou erro completo);
- informar qualquer dúvida/bloqueio, inclusive se algum campo das specs 20/21 pareceu ambíguo ou incompatível com os modelos existentes.
```

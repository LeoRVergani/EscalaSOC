# Próximo prompt para o Codex

- Fase: FASE 7d-2 — Gravar preview de importação no Firestore (rascunho, sem publicar)
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: FASE 7d-1 já converte planilha em `ScheduleImportPreview`/`OnCallImportPreview` em memória. Esta fase cria a camada que grava esse preview no Firestore como rascunho (`active = false`, nada publicado), reaproveitando os repositórios da FASE 7c e criando os dois que faltam (`source_files`, `import_jobs`). A validação com escrita real no Firestore (emulador Android + teste instrumentado) será feita por Claude depois desta entrega, não pelo Codex nesta execução — ver seção "O que NÃO fazer nesta execução" abaixo.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo, leia por completo:
- `docs/spec/01-REGRAS-DO-PROJETO.md`
- `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md`
- `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleEnums.kt`
- todo o conteúdo de `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/` (FASE 7d-1: `ScheduleImportPreview.kt`, `ScheduleImportConverter.kt`, `OnCallImportConverter.kt`, `LocalFixtureImportPreview.kt`)
- os repositórios da FASE 7c, para copiar exatamente o mesmo estilo:
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/MemberRepository.kt` / `FirestoreMemberRepository.kt` / `MemberFirestoreMapper.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleRepository.kt` / `FirestoreScheduleRepository.kt` / `ScheduleFirestoreMapper.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/OnCallRepository.kt` / `FirestoreOnCallRepository.kt` / `OnCallFirestoreMapper.kt`

Objetivo: criar os repositórios Firestore que faltam (`source_files`, `import_jobs`) e um coordenador (`ScheduleImportPreviewWriter`) que grava um `ScheduleImportPreview`/`OnCallImportPreview` no Firestore como rascunho — sempre `active = false`, nunca publicado, nunca sobrescrevendo um período já ativo.

## O que NÃO fazer nesta execução

- não tentar rodar `connectedAndroidTest` nem interagir com emulador/dispositivo — não há garantia de emulador disponível neste ambiente de execução; a validação com escrita real no Firestore fica para uma etapa posterior, feita por Claude num emulador já preparado;
- não apagar nenhum arquivo de teste que você criar nesta fase (diferente da FASE 7d-1) — o teste instrumentado desta fase é entregue, não descartado, porque será executado depois;
- não alterar `CalendarScreen`, `PlantaoScreen`, o parser, Dropbox/OneDrive/update, nem os repositórios/mapper da FASE 7c;
- não criar UI, dashboard, Cloud Functions ou `firestore.rules`;
- não alterar `versionCode`/`versionName`, não gerar APK, não atualizar `version.json`.

## Escopo desta fase

### 1. `SourceFileRepository.kt` + `FirestoreSourceFileRepository.kt` + `SourceFileFirestoreMapper.kt`

Coleção `source_files`, documento por `sourceFileId`. Usa o modelo `SourceFileRecord` já existente (não alterar).

```kotlin
interface SourceFileRepository {
    fun newSourceFileId(): String
    suspend fun listSourceFiles(teamId: String): Result<List<SourceFileRecord>>
    suspend fun getSourceFileById(teamId: String, sourceFileId: String): Result<SourceFileRecord?>
    suspend fun upsertSourceFile(record: SourceFileRecord): Result<Unit>
}
```

`newSourceFileId()` **não é suspend** — é só `collection.document().id` (geração local do Firestore, sem round-trip de rede), igual ao que o próprio SDK já faz internamente. Implementar como método síncrono na implementação Firestore.

### 2. `ImportJobRepository.kt` + `FirestoreImportJobRepository.kt` + `ImportJobFirestoreMapper.kt`

Coleção `import_jobs`, documento por `jobId`. Usa o modelo `ImportJob` já existente (não alterar).

```kotlin
interface ImportJobRepository {
    fun newImportJobId(): String
    suspend fun listImportJobs(teamId: String): Result<List<ImportJob>>
    suspend fun getImportJobById(teamId: String, jobId: String): Result<ImportJob?>
    suspend fun upsertImportJob(job: ImportJob): Result<Unit>
}
```

Mesmo padrão de `newSourceFileId()` para `newImportJobId()`.

Mappers dos dois: mesmo padrão defensivo de `MemberFirestoreMapper.kt`/`ScheduleFirestoreMapper.kt` (helpers privados duplicados no arquivo — `string`, `boolean`, `stringList`, `enum<T>`, `timestamp`/`toTimestamp`, `int` para `createdAssignmentsCount`). `errors`/`warnings` são `List<String>`, podem ser listas vazias.

### 3. `ScheduleImportPreviewWriter.kt`

Novo arquivo em `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/` (mesmo pacote da FASE 7d-1, já que consome os previews de lá).

```kotlin
class ScheduleImportPreviewWriter(
    private val sourceFileRepository: SourceFileRepository = FirestoreSourceFileRepository(),
    private val importJobRepository: ImportJobRepository = FirestoreImportJobRepository(),
    private val memberRepository: MemberRepository = FirestoreMemberRepository(),
    private val scheduleRepository: ScheduleRepository = FirestoreScheduleRepository(),
    private val onCallRepository: OnCallRepository = FirestoreOnCallRepository()
) {
    suspend fun saveSchedulePreview(
        preview: ScheduleImportPreview,
        importedBy: String?
    ): Result<ImportJob> { /* ver regras abaixo */ }

    suspend fun saveOnCallPreview(
        preview: OnCallImportPreview,
        importedBy: String?
    ): Result<ImportJob> { /* ver regras abaixo */ }
}
```

#### `saveSchedulePreview`

1. Se `preview.period == null`, retornar `Result.failure` com mensagem clara (ex.: "Preview de escala sem período, nada a gravar.") — não gravar nada.
2. **Guarda obrigatória contra sobrescrever período ativo**: buscar `scheduleRepository.listSchedulePeriods(preview.teamId)`; se já existir um `SchedulePeriod` com o mesmo `periodId` do preview e `active == true`, retornar `Result.failure` com mensagem clara (ex.: "Já existe um período ativo com este id; importação abortada para não substituir a escala publicada.") — **não gravar nada**, nem o `source_files`/`import_jobs`.
3. Gerar `sourceFileId = sourceFileRepository.newSourceFileId()`. Criar `SourceFileRecord(fileType = SourceFileType.SCALE, status = ImportJobStatus.PREVIEW_READY, teamId = preview.teamId, fileName = preview.sourceFileName, storagePath = null, importedAt = Instant.now(), importedBy = importedBy, parserVersion = null, checksum = null, errors = preview.errors, warnings = preview.warnings, createdAt/updatedAt = mesmo instante)`. Gravar com `sourceFileRepository.upsertSourceFile(...)`.
4. Gerar `jobId = importJobRepository.newImportJobId()`. Criar `ImportJob(importType = SourceFileType.SCALE, status = ImportJobStatus.PENDING, sourceFileId = sourceFileId, startedAt = Instant.now(), finishedAt = null, warnings = preview.warnings, errors = preview.errors, createdAssignmentsCount = preview.assignments.size, createdBy = importedBy, createdAt/updatedAt = mesmo instante)`. Gravar com `importJobRepository.upsertImportJob(...)`.
5. A partir daqui, envolver o restante em `try/catch`: se qualquer gravação falhar, atualizar o `ImportJob` para `status = ImportJobStatus.FAILED`, `finishedAt = Instant.now()`, `errors = errors + mensagem da exceção`, gravar essa versão do job (best-effort, ignorar falha dessa gravação de status) e retornar `Result.failure` com a exceção original.
6. Gravar `preview.period.copy(sourceFileId = sourceFileId)` com `scheduleRepository.upsertSchedulePeriod(...)` — **sempre `active = false`, `publishedAt = null`, `publishedBy = null`** (o preview já vem assim da FASE 7d-1; não alterar esses três campos para outra coisa).
7. Gravar cada `Member` de `preview.members` com `memberRepository.upsertMember(...)` — como o `memberId` é determinístico (mesma função da FASE 7d-1), reimportar o mesmo mês só atualiza os membros já existentes, nunca apaga outros membros do time que não estejam nesta planilha.
8. Gravar cada `ScheduleAssignment` de `preview.assignments`, com `sourceFileId` preenchido (`assignment.copy(sourceFileId = sourceFileId)`), via `scheduleRepository.upsertScheduleAssignment(...)`.
9. Atualizar o `ImportJob` para `status = ImportJobStatus.PREVIEW_READY`, `finishedAt = Instant.now()`, gravar, e retornar `Result.success(job atualizado)`.

#### `saveOnCallPreview`

Mesma lógica, adaptada:

1. Se `preview.period == null`, `Result.failure`.
2. Mesma guarda contra período ativo, usando `onCallRepository.listOnCallPeriods(preview.teamId)` e comparando `periodId`.
3. `SourceFileRecord` com `fileType = SourceFileType.ON_CALL`.
4. `ImportJob` com `importType = SourceFileType.ON_CALL`, `createdAssignmentsCount = preview.assignments.size`.
5. Mesmo tratamento de falha (`FAILED` + mensagem) que no fluxo de escala.
6. Gravar `preview.period.copy(sourceFileId = sourceFileId)` via `onCallRepository.upsertOnCallPeriod(...)` — `active = false`, `publishedAt = null`, `publishedBy = null`.
7. Gravar cada `OnCallAssignment` de `preview.assignments` com `sourceFileId` preenchido **e `active = false`** (mesmo que o modelo tenha `active = true` como default — nesta fase de rascunho, nenhum registro de plantão deve aparecer como "ativo" antes de qualquer publicação futura), via `onCallRepository.upsertOnCallAssignment(...)`.
8. Atualizar `ImportJob` para `PREVIEW_READY` + `finishedAt`, retornar `Result.success`.

## Teste instrumentado (entregar, não apagar)

Criar `app/src/androidTest/java/br/com/leorvergani/escalasoc/data/schedule/importer/SchedulePreviewWriterInstrumentedSmokeTest.kt`:

- lê os fixtures a partir do armazenamento do dispositivo/emulador, não do host: `File("/sdcard/Download/Escala-SOC-Controle-Julho.xls")` e `File("/sdcard/Download/Relatorio-PlantaoCOSI.xls")` (esses arquivos serão colocados lá manualmente via `adb push` antes da execução — não é responsabilidade deste teste nem desta fase);
- usa `org.junit.Assume.assumeTrue(file.exists())` para os dois arquivos, pulando graciosamente se não existirem nesta execução;
- usa `runBlocking` (ou `runTest`, o que já estiver disponível) para chamar `buildLocalFixturePreview(scaleFile, plantaoFile, teamId = "soc", teamName = "SOC")`;
- chama `ScheduleImportPreviewWriter().saveSchedulePreview(preview.schedule, importedBy = "smoke-test@local")` e `saveOnCallPreview(preview.onCall, importedBy = "smoke-test@local")`;
- usa `Log.i("SchedulePreviewWriterSmoke", ...)` (tag fixo) para logar: `job.status`, `job.createdAssignmentsCount`, contagem de `preview.schedule.members`/`preview.schedule.assignments`/`preview.onCall.assignments`, e qualquer erro;
- faz asserções simples (`assertEquals(ImportJobStatus.PREVIEW_READY, job.getOrThrow().status)`) para os dois `Result`, sem travar se um dos dois falhar por já existir período ativo (nesse caso o teste deve reportar isso no log, não necessariamente falhar — decida com bom senso, mas não deixe uma `Exception` não tratada derrubar o teste sem log útil).

Este teste **não deve ser executado por você nesta fase** (nem `connectedAndroidTest`, nem qualquer tentativa de subir emulador) — só precisa compilar. Para confirmar que compila, rodar `./gradlew assembleDebugAndroidTest` (não `connectedAndroidTest`).

## Regras obrigatórias

- não alterar `data/schedule/ScheduleModels.kt`, `ScheduleEnums.kt`, nem os repositórios/mapper da FASE 7c (`MemberRepository`/`FirestoreMemberRepository`/`MemberFirestoreMapper`, `ScheduleRepository`/`FirestoreScheduleRepository`/`ScheduleFirestoreMapper`, `OnCallRepository`/`FirestoreOnCallRepository`/`OnCallFirestoreMapper`) nem os arquivos da FASE 7d-1 (`data/schedule/importer/Schedule*.kt`, `OnCallImportConverter.kt`, `LocalFixtureImportPreview.kt`);
- não alterar o parser (`data/parser/`);
- não alterar `CalendarScreen`, `PlantaoScreen`;
- não alterar Dropbox, OneDrive ou atualização do app;
- não mexer nos arquivos `.xls` de fixture, não commitá-los;
- não usar Hilt, Room, Retrofit ou WorkManager;
- não criar UI, dashboard, Cloud Functions, `firestore.rules`;
- não alterar `versionCode`/`versionName`; não copiar APK; não atualizar `version.json`;
- `active`/`publishedAt`/`publishedBy` de `SchedulePeriod`/`OnCallPeriod` gravados sempre como rascunho (`false`/`null`/`null`) nesta fase — nunca publicar automaticamente;
- nunca sobrescrever um período (`SchedulePeriod`/`OnCallPeriod`) que já esteja `active == true` no Firestore — abortar com `Result.failure` nesse caso, conforme descrito acima;
- nunca apagar/limpar coleções — só `upsert` (`set`) documento a documento pelos ids determinísticos já existentes.

Arquivos que você PODE criar:
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/SourceFileRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/FirestoreSourceFileRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/SourceFileFirestoreMapper.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ImportJobRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/FirestoreImportJobRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ImportJobFirestoreMapper.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/ScheduleImportPreviewWriter.kt`
- `app/src/androidTest/java/br/com/leorvergani/escalasoc/data/schedule/importer/SchedulePreviewWriterInstrumentedSmokeTest.kt`

Nenhum outro arquivo do projeto deve ser modificado.

## Validação de build

- rodar `./gradlew clean assembleDebug` — precisa passar;
- rodar `./gradlew assembleDebugAndroidTest` — precisa compilar (não precisa executar em dispositivo);
- `git diff --check` limpo;
- `git status` não deve mostrar nenhum arquivo `.xls`.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar os 8 arquivos criados e um resumo do que cada um faz;
- confirmar que nenhum arquivo da FASE 7c/7d-1 foi alterado;
- confirmar a guarda contra sobrescrever período ativo (onde está implementada, em que método);
- confirmar que `active`/`publishedAt`/`publishedBy` sempre saem como rascunho nesta camada;
- colar a saída do `./gradlew clean assembleDebug` e do `./gradlew assembleDebugAndroidTest`;
- confirmar que `versionCode`/`versionName` não mudaram e que nenhum `.xls` foi commitado;
- informar qualquer dúvida/bloqueio.
```

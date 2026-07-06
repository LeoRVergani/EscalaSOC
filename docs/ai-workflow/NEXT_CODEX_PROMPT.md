# Próximo prompt para o Codex

- Fase: FASE 7e-2 — Publicar/ativar preview de escala e plantão no Firebase (ação ADM explícita)
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: a FASE 7f já fez o app ler `active = true` do Firebase quando existir. A FASE 7e-1 já grava previews como rascunho (`active = false`). Falta o elo entre as duas: uma ação ADM explícita, com confirmação forte, para transformar um preview `PREVIEW_READY` em período ativo — sem nunca publicar nada automaticamente.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo, leia por completo:
- `docs/spec/01-REGRAS-DO-PROJETO.md`
- `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md`
- `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/FirebaseImportScreen.kt` **inteiro** (fase 7e-1, tela que você vai estender)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt`, `ScheduleEnums.kt` (não alterar, só ler)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleRepository.kt`, `FirestoreScheduleRepository.kt`, `OnCallRepository.kt`, `FirestoreOnCallRepository.kt`, `ImportJobRepository.kt`, `FirestoreImportJobRepository.kt` (fase 7c — **não alterar nenhum**, só consumir; todos os métodos que você precisa já existem: `listSchedulePeriods`, `upsertSchedulePeriod`, `listOnCallPeriods`, `upsertOnCallPeriod`, `listImportJobs`, `upsertImportJob`)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ActiveScheduleGateway.kt` (fase 7f — **não alterar**, só entender que ele já lê `active == true` corretamente; publicar um período só precisa marcar o campo, o gateway já reage a isso)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/admin/AdminConfig.kt`, `AdminStateStorage.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/swap/RequestSwapDialog.kt` (só para copiar o padrão visual de `AlertDialog` já usado no projeto)

## Contexto importante (decisões já tomadas, não redescobrir)

- **Não existe `getSchedulePeriodById`/`getOnCallPeriodById` nos repositórios** — só `listSchedulePeriods(teamId)`/`listOnCallPeriods(teamId)`. Para encontrar "qual período corresponde a este `ImportJob`", use `sourceFileId`: cada `SchedulePeriod`/`OnCallPeriod` gravado pela FASE 7d-2 tem `sourceFileId` preenchido com o mesmo valor do `ImportJob.sourceFileId` correspondente. Correlacione em memória (`periods.firstOrNull { it.sourceFileId == job.sourceFileId }`), não crie método novo de busca por id nos repositórios.
- **A orquestração de publicar/desativar cruza 3 coleções** (`schedule_periods`/`oncall_periods` + `import_jobs`), então não faz sentido colocar essa lógica dentro de `ScheduleRepository`/`OnCallRepository` (que hoje são focados numa coleção cada). Criar um serviço novo, isolado, que compõe os repositórios já existentes — sem alterar nenhum deles.
- **`ActiveScheduleGateway` não precisa de nenhuma mudança** — ele já lê `active == true`; publicar é só escrever esse campo. Não toque nesse arquivo.
- **A tela já é ADM-only por construção** — `FirebaseImportScreen` só é alcançável de dentro do bloco já autorizado de `AdminScaleCard` (fase 7e-1). Não é necessário adicionar um gate novo dentro da própria tela; é suficiente continuar assim (documentar isso na entrega, e que o endurecimento real de segurança — Firestore rules — é trabalho futuro, já registrado nas specs 20/21).

## Escopo desta fase

### 1. Novo arquivo: `data/schedule/SchedulePublishService.kt`

```kotlin
package br.com.leorvergani.escalasoc.data.schedule

class SchedulePublishService(
    private val scheduleRepository: ScheduleRepository = FirestoreScheduleRepository(),
    private val onCallRepository: OnCallRepository = FirestoreOnCallRepository(),
    private val importJobRepository: ImportJobRepository = FirestoreImportJobRepository()
) {
    suspend fun publishSchedulePeriod(teamId: String, periodId: String, publishedBy: String?): Result<Unit>
    suspend fun deactivateSchedulePeriod(teamId: String, periodId: String): Result<Unit>

    suspend fun publishOnCallPeriod(teamId: String, periodId: String, publishedBy: String?): Result<Unit>
    suspend fun deactivateOnCallPeriod(teamId: String, periodId: String): Result<Unit>
}
```

**`publishSchedulePeriod`**, dentro de `runCatching { withContext(Dispatchers.IO) { ... } }`:

1. `val periods = scheduleRepository.listSchedulePeriods(teamId).getOrThrow()`.
2. `val target = periods.firstOrNull { it.periodId == periodId } ?: error("Período de escala não encontrado.")`.
3. `val now = Instant.now()`.
4. Para cada outro período do mesmo `teamId` com `active == true` e `periodId` diferente: `scheduleRepository.upsertSchedulePeriod(other.copy(active = false, updatedAt = now)).getOrThrow()` — **não alterar `publishedAt`/`publishedBy` desses outros períodos**, é só histórico de quando cada um já foi publicado, só o `active` muda.
5. `scheduleRepository.upsertSchedulePeriod(target.copy(active = true, publishedAt = now, publishedBy = publishedBy, updatedAt = now)).getOrThrow()`.
6. Localizar e atualizar o `ImportJob` correspondente: `importJobRepository.listImportJobs(teamId).getOrNull().orEmpty().firstOrNull { it.sourceFileId == target.sourceFileId && it.importType == SourceFileType.SCALE }` — se encontrado, `importJobRepository.upsertImportJob(job.copy(status = ImportJobStatus.PUBLISHED, finishedAt = now, updatedAt = now)).getOrThrow()`; se não encontrado, **não é erro**, apenas seguir (o período pode ter sido criado sem um `ImportJob` associado).

**`deactivateSchedulePeriod`**: localizar o período por `periodId` em `listSchedulePeriods(teamId)`, `upsertSchedulePeriod(period.copy(active = false, updatedAt = Instant.now()))` — **não alterar `publishedAt`/`publishedBy`** (fica registrado que já foi publicado um dia), **não alterar o `ImportJob`** (continua `PUBLISHED`, é só histórico).

**`publishOnCallPeriod`**/**`deactivateOnCallPeriod`**: mesma lógica, usando `onCallRepository` e `SourceFileType.ON_CALL`.

Qualquer exceção deve propagar como `Result.failure` (não precisa de tratamento especial de erro parcial aqui — se uma etapa falhar no meio, a próxima chamada do ADM pode tentar de novo, o botão da UI trata isso como falha simples).

### 2. `ui/settings/FirebaseImportScreen.kt` — estender a seção de importações

Hoje a tela tem `ImportJobsSection(state: ImportJobsUiState)` que só lista `import_jobs`. Estender para:

- ao carregar (`loadImportJobs`), buscar também `scheduleRepository.listSchedulePeriods("soc")` e `onCallRepository.listOnCallPeriods("soc")` (pode reaproveitar instâncias já criadas na tela, ex. via `FirestoreScheduleRepository()`/`FirestoreOnCallRepository()` — a tela já usa `FirestoreImportJobRepository()` hoje, seguir o mesmo padrão de instanciar direto);
- para cada `ImportJob`, correlacionar com o período pelo `sourceFileId` (ver seção 1);
- exibir, junto com o que já é mostrado (arquivo, período, assignments, warnings/errors, status, data), o estado `active` do período correlacionado;
- **ação por item**, condicionada ao estado:
  - se `job.status == ImportJobStatus.PREVIEW_READY` e o período correlacionado existir e `active == false`: mostrar botão `"Publicar escala"` (se `job.importType == SCALE`) ou `"Publicar plantão"` (se `ON_CALL`);
  - se o período correlacionado existir e `active == true`: mostrar botão `"Desativar período"`;
  - caso contrário (sem período correlacionado, ou já publicado e outro foi ativado depois): não mostrar nenhum botão de ação, só o texto informativo de sempre.
- **confirmação forte antes de publicar**: usar `AlertDialog` (mesmo padrão visual de `RequestSwapDialog.kt`), com:
  - para escala: título "Publicar escala" e texto "Publicar esta escala como ativa para o time SOC? Isso fará o app dos usuários passar a usar esta escala pelo Firebase.";
  - para plantão: título "Publicar plantão" e texto "Publicar este plantão como ativo para o time SOC?";
  - para desativar: título "Desativar período" e texto "Desativar este período? O app volta a usar o fallback local para os usuários." (ou texto equivalente, adequado ao contexto);
  - botão de confirmar chama `SchedulePublishService().publishSchedulePeriod(...)`/`publishOnCallPeriod(...)`/`deactivateSchedulePeriod(...)`/`deactivateOnCallPeriod(...)` dentro do `rememberCoroutineScope().launch { withContext(Dispatchers.IO) { ... } }` já usado na tela; `publishedBy` = mesmo `adminEmail` (de `AdminStateStorage`) já usado para `importedBy`;
  - após a ação (sucesso ou falha), mostrar uma mensagem simples de resultado (reaproveitar o padrão de `errorMessage`/mensagens já usado na tela) e recarregar a lista (`loadImportJobs()` + recarregar períodos) para refletir o novo estado;
  - botão de cancelar simplesmente fecha o diálogo sem chamar nada.
- **nada disso pode disparar automaticamente ao abrir a tela** — só ao clicar explicitamente no botão de publicar/desativar e depois confirmar no diálogo.

## Regras obrigatórias

- não alterar `ScaleWorkbookParser.kt`, `PlantaoWorkbookParser.kt`, nem qualquer parser;
- não alterar Dropbox, OneDrive, `AppUpdateManager` ou o fluxo de busca de XLS atual;
- não alterar `ActiveScheduleGateway.kt`;
- não alterar `data/schedule/ScheduleModels.kt`, `ScheduleEnums.kt`, nem os repositórios/mapper das fases 7b/7c (`ScheduleRepository`, `FirestoreScheduleRepository`, `OnCallRepository`, `FirestoreOnCallRepository`, `ImportJobRepository`, `FirestoreImportJobRepository`, `MemberRepository`, `SourceFileRepository` e seus mappers) — só consumir;
- não alterar `data/schedule/importer/` (fases 7d-1/7d-2) a não ser que seja estritamente necessário — não deveria ser;
- não apagar nenhum documento (`schedule_periods`, `schedule_assignments`, `oncall_periods`, `oncall_assignments`, `import_jobs`, `source_files`) — só `upsert` (atualizar campos);
- não criar Cloud Functions, não criar `firestore.rules` — documentar no relatório final que a segurança real (impedir escrita indevida via regra do Firestore) ainda depende de trabalho futuro;
- não usar Hilt, Room, Retrofit ou WorkManager;
- não commitar arquivos `.xls`;
- não mexer em bottom navigation, não criar tela nova (tudo dentro de `FirebaseImportScreen.kt` existente).

## Versionamento

- em `app/build.gradle.kts`: `versionCode` de `23` para `24`; `versionName` de `"1.15.0"` para `"1.16.0"` (MINOR — função ADM nova, visível e funcional, sem quebrar fluxo existente);
- rodar `./gradlew clean assembleDebug`;
- **não** copiar APK nem atualizar `version.json` — isso fica para depois da validação manual de Claude no emulador.

## Validação obrigatória

- rodar `./gradlew clean assembleDebug` — precisa passar;
- `git diff --check` limpo;
- `git status` sem nenhum `.xls`;
- não é necessário (nem esperado) que você rode o app num emulador nesta execução — a validação manual completa (publicar escala, publicar plantão, confirmar leitura no app, desativar, testar fallback/offline) será feita por Claude depois desta entrega.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar todos os arquivos criados/alterados;
- explicar como publicar uma escala e como publicar um plantão, passo a passo, do ponto de vista do ADM na tela;
- confirmar que nada é publicado automaticamente (a ação exige clique + confirmação em diálogo);
- confirmar que `ActiveScheduleGateway`, os repositórios da fase 7c e o importador da fase 7d-1/7d-2 não foram alterados;
- confirmar que nenhum documento é apagado, só atualizado;
- confirmar `versionCode = 24` / `versionName = "1.16.0"`;
- colar a saída final do `./gradlew clean assembleDebug`;
- documentar explicitamente que a segurança real (impedir um usuário não-ADM de publicar diretamente no Firestore) depende de Firestore rules/Cloud Functions futuras, ainda não implementadas;
- informar qualquer dúvida/bloqueio.
```

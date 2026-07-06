# Próximo prompt para o Codex

- Fase: FASE 7e-1 — Tela ADM "Importação Firebase" (preview/rascunho, sem publicar)
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: as fases 7d-1 (converter planilha em preview em memória) e 7d-2 (gravar preview no Firestore como rascunho) já existem e foram validadas com escrita real no Firestore. Esta fase cria a primeira superfície de UI para acionar esse fluxo manualmente — visível só para ADM, sem publicar nada, sem o app comum ler Firebase ainda.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo, leia por completo:
- `docs/spec/01-REGRAS-DO-PROJETO.md`
- `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md`
- `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/ScheduleImportPreview.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/ScheduleImportConverter.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/OnCallImportConverter.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/ScheduleImportPreviewWriter.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ImportJobRepository.kt` e `FirestoreImportJobRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt` e `ScheduleEnums.kt` (não alterar, só ler `ImportJob`/`ImportJobStatus`)
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt` **inteiro** — em especial a composable privada `AdminScaleCard()` (o cartão ADM existente, onde a entrada da nova tela deve ser adicionada) e como `ShiftSwapEntryCard(onOpenSwap = onOpenSwap)` recebe um callback de navegação
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/ImportScaleScreen.kt` **inteiro** — é o template a copiar para o picker de arquivo, `FileImportRepository`/`ImportResult` e o enum `LocalImportState { Idle, Loading, Success, Error }`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/navigation/EscalaSocApp.kt` **inteiro** — não há `NavController`; navegação é `var xOpen by remember { mutableStateOf(false) }` + `else if (xOpen) { XScreen(onBack = { xOpen = false }) }`, igual ao já feito para `PlantaoScreen`/`ShiftSwapScreen`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/admin/AdminConfig.kt` e `AdminStateStorage.kt`

## Contexto importante (não redescobrir, usar como está)

- **Não existe `NavController`** neste app. Todas as telas fora da bottom navigation abrem via uma flag booleana em `EscalaSocApp()` mais um callback passado para dentro de `SettingsScreen`, exatamente como `onOpenSwap`/`onOpenPlantao` já fazem.
- **Gate de ADM já existe** em `AdminScaleCard()` dentro de `SettingsScreen.kt`: usa `AdminStateStorage(context)` para ler/observar `state.adminEmail`; `authorized = adminEmail.isNotBlank()`. O login ADM (`MicrosoftAuthManager(activity).adminSignIn()`) já valida contra `AdminConfig.ALLOWED_ADMIN_EMAILS` antes de gravar `adminEmail`. **Não recriar esse login** — a nova tela só precisa aparecer dentro do bloco já `authorized` desse cartão.
- **Picker de arquivo**: `ImportScaleScreen.kt` já tem o padrão pronto — `rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument())`, `context.contentResolver.takePersistableUriPermission(...)`, e depois `FileImportRepository(context.applicationContext).importLocalFile(uri)` retornando `ImportResult.Success(file: ImportedFile)` (com `file.cachePath`, `file.fileName`, `file.extension`) ou `ImportResult.Failure`. Copiar esse padrão, não reinventar.
- **Time**: usar constantes fixas `teamId = "soc"`, `teamName = "SOC"` nesta fase — não existe seletor de time ainda, mesma convenção já usada em outros lugares do app (ex. fallback do `RequestSwapDialog`).

## Objetivo

Criar uma tela nova, `FirebaseImportScreen`, acessível só por ADM, que:
1. permite escolher um arquivo XLS de escala, gerar `ScheduleImportPreview` (via `ScheduleImportConverter`) e gravá-lo no Firestore como rascunho (via `ScheduleImportPreviewWriter.saveSchedulePreview`);
2. permite escolher um arquivo XLS de plantão, gerar `OnCallImportPreview` (via `OnCallImportConverter`) e gravá-lo como rascunho (via `saveOnCallPreview`);
3. mostra o resultado de cada gravação: nome/período do `SchedulePeriod`/`OnCallPeriod`, quantidade de membros (só na escala), quantidade de assignments, warnings, errors, `status` do `ImportJob` retornado, e uma confirmação textual explícita de que o período ficou `active = false` (rascunho, não publicado);
4. lista os últimos `import_jobs` do time `"soc"` (via `FirestoreImportJobRepository().listImportJobs("soc")`), com `importType`, `status`, `createdAssignmentsCount` e `startedAt`, carregada ao abrir a tela e recarregada depois de cada gravação bem-sucedida.

## Arquivo novo: `ui/settings/FirebaseImportScreen.kt`

```kotlin
@Composable
fun FirebaseImportScreen(onBack: () -> Unit) {
    // ScreenContainer/PremiumHeader com botão de voltar, mesmo padrão de PlantaoScreen/ShiftSwapScreen
}
```

Estrutura sugerida dentro da tela:

- cabeçalho com título "Importação Firebase" e ação de voltar (`onBack`);
- aviso textual fixo no topo: algo como "Ferramenta de teste ADM. Grava a escala/plantão como rascunho no Firestore (active = false). Não publica nem substitui a escala em uso." — deixar essa mensagem visível sempre, não é só um detalhe de log;
- seção "Escala": botão "Selecionar planilha de escala (.xls)" (mesmo `scaleMimeTypes`/`OpenDocument` de `ImportScaleScreen.kt` — pode duplicar o array de mime types localmente neste arquivo, não precisa exportar o de `ImportScaleScreen.kt`), estado local (`enum class FirebaseImportState { Idle, Loading, Success, Error }`, declarado neste arquivo, não reaproveitar o `LocalImportState` privado de `ImportScaleScreen.kt`), e depois de processar mostra:
  - nome do arquivo, período (`startDate`–`endDate`), `members.size`, `assignments.size`, `warnings` (cada um numa linha), `errors` (cada um numa linha, destacado com `AlertCritical`), `job.status`, e a linha fixa "Período gravado como rascunho (active = false)" quando o resultado for sucesso;
  - em caso de `Result.failure` do writer (ex.: guarda de período ativo), mostrar a mensagem de erro em destaque, sem derrubar a tela;
- seção "Plantão": mesmo padrão, para `.xls` de plantão, mostrando período, `assignments.size` (plantão não tem "membros" como conceito próprio nesta fase), warnings/errors, status do job, confirmação de rascunho;
- seção "Últimas importações do time SOC": lista simples (`Column` com `Text` por item, sem necessidade de `LazyColumn` se a lista for curta) mostrando os `import_jobs` retornados por `listImportJobs("soc")`, mais recentes primeiro (o repositório já ordena por `startedAt` desc); mostrar algo como `"${job.importType} · ${job.status} · ${job.createdAssignmentsCount} assignments · ${job.startedAt}"`. Se a lista vier vazia ou a chamada falhar, mostrar uma mensagem simples, sem travar a tela.

Fluxo de gravação (dentro de `rememberCoroutineScope().launch { withContext(Dispatchers.IO) { ... } }`, igual ao resto do app):

1. usuário seleciona arquivo → `state = Loading`;
2. `FileImportRepository(context.applicationContext).importLocalFile(uri)` → em caso de `ImportResult.Failure`, `state = Error` com a mensagem;
3. em caso de sucesso, montar `File(result.file.cachePath)` e chamar `ScheduleImportConverter().convert(file, result.file.fileName, result.file.extension, teamId = "soc", teamName = "SOC")` (ou `OnCallImportConverter().convert(...)` na seção de plantão);
4. chamar `ScheduleImportPreviewWriter().saveSchedulePreview(preview, importedBy = adminEmail)` (ou `saveOnCallPreview`), onde `adminEmail` vem de `AdminStateStorage(context).adminEmail` (ler o mesmo jeito que `AdminScaleCard` já lê);
5. guardar o preview + o `Result<ImportJob>` em estado local para renderizar o resumo (`state = Success` ou `Error` dependendo do resultado do `Result`, não do processo de conversão em si);
6. recarregar a lista de `import_jobs`.

## Entrada na tela: dentro de `AdminScaleCard()` em `SettingsScreen.kt`

- adicionar um novo parâmetro `onOpenFirebaseImport: () -> Unit` em `AdminScaleCard(...)` (hoje provavelmente sem parâmetros ou só com os que já existem — ler a assinatura atual antes de mudar);
- dentro do bloco já `authorized` desse cartão (onde hoje aparecem as ações de OneDrive ADM), adicionar mais um `TextButton("Importação Firebase") { onOpenFirebaseImport() }` — não duplicar o gate de autorização, só adicionar mais uma ação dentro do que já existe;
- propagar isso para `SettingsScreen(onOpenPlantao, onOpenSwap, onOpenFirebaseImport)` (novo parâmetro), repassando para a chamada de `AdminScaleCard(...)` dentro de `SettingsScreen`;
- em `EscalaSocApp.kt`: adicionar `var firebaseImportOpen by remember { mutableStateOf(false) }`, um novo ramo `else if (firebaseImportOpen) { FirebaseImportScreen(onBack = { firebaseImportOpen = false }) }` (seguindo exatamente o padrão de `plantaoOpen`/`swapOpen`), e no `when (selectedTab)` passar `onOpenFirebaseImport = { firebaseImportOpen = true }` para a chamada de `SettingsScreen(...)`.

## Regras obrigatórias

- não publicar período automaticamente — o preview grava exatamente como a FASE 7d-2 já faz (`active = false`, `publishedAt = null`); a tela **não deve conter nenhum botão de "publicar" ou "ativar"**, só importar/gravar como rascunho;
- não fazer `CalendarScreen` nem `PlantaoScreen` lerem Firebase — não tocar nesses dois arquivos;
- não alterar o parser (`data/parser/`);
- não alterar Dropbox, OneDrive ou atualização do app;
- não alterar `ScheduleImportConverter.kt`, `OnCallImportConverter.kt`, `ScheduleImportPreviewWriter.kt`, nem qualquer repositório/mapper de `data/schedule/` — só consumir;
- não criar dashboard web, Cloud Functions ou `firestore.rules`;
- não usar Hilt, Room, Retrofit ou WorkManager; não criar ViewModel — `remember`/`mutableStateOf`/`rememberCoroutineScope` bastam, mesmo padrão do resto do app;
- não mexer nos arquivos `.xls` de fixture, não commitá-los;
- a tela não pode aparecer para usuário comum nem na bottom navigation — só dentro do cartão ADM já autorizado.

## Versionamento

Esta fase adiciona uma tela nova (funcionalidade nova, ADM-only, sem quebrar fluxo existente) — conforme `docs/spec/09-RELEASE-E-VERSIONAMENTO.md`, é MINOR:
- em `app/build.gradle.kts`: `versionCode` de `21` para `22`; `versionName` de `"1.13.1"` para `"1.14.0"`;
- rodar `./gradlew clean assembleDebug`;
- **não** copiar APK para a pasta do Dropbox, **não** atualizar `version.json` — isso só acontece se o usuário pedir explicitamente depois.

## Validação obrigatória

- rodar `./gradlew clean assembleDebug` — precisa passar;
- `git diff --check` limpo;
- `git status` não deve mostrar nenhum arquivo `.xls`;
- este teste de UI (seleção de arquivo real, toques na tela) **não deve ser executado por você nesta fase** — não há garantia de emulador disponível; a validação manual no emulador (import real dos dois fixtures, conferir contagens na tela e no Firestore) será feita por Claude depois desta entrega.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar todos os arquivos criados/alterados (esperado: `FirebaseImportScreen.kt` novo; `SettingsScreen.kt` e `EscalaSocApp.kt` alterados);
- confirmar que nenhum arquivo de `data/schedule/` foi alterado, só consumido;
- confirmar que a tela não publica nem ativa nenhum período;
- confirmar que `CalendarScreen`/`PlantaoScreen`/parser/Dropbox/OneDrive/update não foram tocados;
- confirmar `versionCode = 22` / `versionName = "1.14.0"`;
- colar a saída final do `./gradlew clean assembleDebug`;
- explicar como acessar a tela (caminho de navegação a partir de Perfil/Configurações);
- informar qualquer dúvida/bloqueio.
```

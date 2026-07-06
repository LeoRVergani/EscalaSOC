FASE 7d-1 concluída na branch `feature/troca-escala-microsoft-firebase`.

Criei os 4 arquivos permanentes em `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/` e atualizei [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md) com o relatório completo, incluindo a evidência dos fixtures reais.

Validações executadas:
- `./gradlew testDebugUnitTest --tests "br.com.leorvergani.escalasoc.data.schedule.importer.LocalFixtureImportPreviewManualCheckTest"`: passou.
- Fixture escala: `2026-06-26` a `2026-07-25`, 9 membros, 270 assignments, 0 warnings, 0 errors.
- Fixture plantão: `2026-06-25` a `2026-07-26`, 31 assignments, 0 warnings, 0 errors.
- Teste temporário removido ao final.
- `./gradlew clean assembleDebug`: passou.
- `git diff --check`: limpo.
- Nenhum `.xls` aparece no `git status`.

Observação de worktree: já existiam alterações fora desta fase em `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/`; não mexi nelas. `versionCode`/`versionName` não foram alterados.
ectedCollaborator = null` para discovery. Essa chamada fornece a lista completa de colaboradores, o período base e warnings/errors do arquivo.

Se houver errors, nenhum colaborador, ou período ausente, o preview volta com `period = null`, `members = emptyList()` e `assignments = emptyList()`.

Quando o discovery é válido, o conversor cria um `SchedulePeriod` inativo (`active = false`) com `periodId = teamId + yyyyMM`, gera um `Member` determinístico por nome da aba `Escalistas`, e então chama o parser novamente para cada colaborador. Os `days` de cada chamada viram `ScheduleAssignment`, com mapeamento explícito de `ShiftType` para `AssignmentType`, horários montados só quando `startTime`/`endTime` existem, `memberEmail = null`, `sourceFileId = null` e warnings/errors acumulados com `distinct()`.

## Conversão do plantão

`OnCallImportConverter` chama `PlantaoWorkbookParser.parse(...)` uma vez. Como esse parser lança exceção em caso de falha, a chamada fica protegida por `try/catch` e retorna preview com `period = null` e `errors` preenchido quando necessário.

Em sucesso, cria `OnCallPeriod` inativo (`active = false`) com `periodId = "${teamId}_oncall_${yyyyMM}"`, label padrão `"Plantão"` quando nenhum label é informado, e um `OnCallAssignment` por `PlantaoShift`, usando `onCallId = "${teamId}_${shift.id}"`, `scaleName = shift.plantonista` e `notes = shift.source`.

## Validação com fixtures reais

Fixtures encontrados:

- `/home/lvergani/Downloads/Escala-SOC-Controle-Julho.xls`
- `/home/lvergani/Downloads/Relatorio-PlantaoCOSI.xls`

Comando executado:

```text
./gradlew testDebugUnitTest --tests "br.com.leorvergani.escalasoc.data.schedule.importer.LocalFixtureImportPreviewManualCheckTest"
```

Saída do Gradle:

```text
Calculating task graph as no cached configuration is available for tasks: testDebugUnitTest --tests br.com.leorvergani.escalasoc.data.schedule.importer.LocalFixtureImportPreviewManualCheckTest
> Task :app:preBuild UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:preDebugUnitTestBuild UP-TO-DATE
> Task :app:javaPreCompileDebug UP-TO-DATE
> Task :app:generateDebugResources UP-TO-DATE
> Task :app:processDebugGoogleServices UP-TO-DATE
> Task :app:createDebugCompatibleScreenManifests UP-TO-DATE
> Task :app:generateDebugBuildConfig UP-TO-DATE
> Task :app:javaPreCompileDebugUnitTest
> Task :app:extractDeepLinksDebug UP-TO-DATE
> Task :app:mapDebugSourceSetPaths UP-TO-DATE
> Task :app:packageDebugResources UP-TO-DATE
> Task :app:processDebugNavigationResources UP-TO-DATE
> Task :app:checkDebugAarMetadata UP-TO-DATE
> Task :app:compileDebugNavigationResources UP-TO-DATE
> Task :app:parseDebugLocalResources UP-TO-DATE
> Task :app:generateDebugRFile UP-TO-DATE
> Task :app:processDebugMainManifest UP-TO-DATE
> Task :app:processDebugManifest UP-TO-DATE
> Task :app:processDebugManifestForPackage UP-TO-DATE
> Task :app:mergeDebugResources UP-TO-DATE
> Task :app:processDebugResources UP-TO-DATE
> Task :app:compileDebugKotlin
> Task :app:processDebugJavaRes
> Task :app:compileDebugJavaWithJavac UP-TO-DATE
> Task :app:bundleDebugClassesToCompileJar
> Task :app:bundleDebugClassesToRuntimeJar
> Task :app:compileDebugUnitTestKotlin
> Task :app:compileDebugUnitTestJavaWithJavac NO-SOURCE
> Task :app:processDebugUnitTestJavaRes
> Task :app:testDebugUnitTest

BUILD SUCCESSFUL in 8s
27 actionable tasks: 8 executed, 19 up-to-date
Configuration cache entry stored.
```

O Gradle não imprimiu os `println` no console, mas eles ficaram no XML `app/build/test-results/testDebugUnitTest/TEST-br.com.leorvergani.escalasoc.data.schedule.importer.LocalFixtureImportPreviewManualCheckTest.xml` antes do `clean`:

```text
teamName=SOC
schedule.periodStart=2026-06-26
schedule.periodEnd=2026-07-25
schedule.members=9
schedule.assignments=270
schedule.warnings=0
schedule.errors=0
onCall.periodStart=2026-06-25
onCall.periodEnd=2026-07-26
onCall.assignments=31
onCall.warnings=0
onCall.errors=0
```

O arquivo temporário `app/src/test/java/br/com/leorvergani/escalasoc/data/schedule/importer/LocalFixtureImportPreviewManualCheckTest.kt` foi apagado ao final.

## Build final

Comando executado:

```text
./gradlew clean assembleDebug
```

Saída:

```text
Calculating task graph as configuration cache cannot be reused because a build logic input of type 'IsTerminalSmartValueSource' has changed.
> Task :app:generateDebugAssets UP-TO-DATE
> Task :app:preBuild UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:clean
> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE
> Task :app:createDebugCompatibleScreenManifests
> Task :app:generateDebugResources
> Task :app:generateDebugBuildConfig
> Task :app:validateSigningDebug
> Task :app:javaPreCompileDebug
> Task :app:processDebugGoogleServices
> Task :app:writeDebugSigningConfigVersions
> Task :app:writeDebugAppMetadata
> Task :app:mapDebugSourceSetPaths
> Task :app:desugarDebugFileDependencies
> Task :app:processDebugNavigationResources
> Task :app:extractDeepLinksDebug
> Task :app:mergeDebugJniLibFolders
> Task :app:mergeDebugAssets
> Task :app:compileDebugNavigationResources
> Task :app:compressDebugAssets
> Task :app:mergeDebugNativeLibs
> Task :app:checkDebugAarMetadata
> Task :app:packageDebugResources

> Task :app:stripDebugDebugSymbols
Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so, libdatastore_shared_counter.so. Run with --info option to learn more.

> Task :app:checkDebugDuplicateClasses
> Task :app:mergeLibDexDebug
> Task :app:parseDebugLocalResources
> Task :app:generateDebugRFile
> Task :app:processDebugMainManifest
> Task :app:processDebugManifest
> Task :app:processDebugManifestForPackage
> Task :app:generateDebugGlobalSynthetics
> Task :app:mergeDebugResources
> Task :app:processDebugResources

> Task :app:compileDebugKotlin
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:83:17 'fun acquireTokenSilentAsync(p0: Array<(out) String!>, p1: String, p2: SilentAuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:104:17 'fun acquireToken(p0: Activity, p1: Array<(out) String!>, p2: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:139:17 'fun signIn(p0: Activity, p1: String?, p2: Array<(out) String!>, p3: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/components/Common.kt:146:43 'val Icons.Filled.Help: ImageVector' is deprecated. Use the AutoMirrored version at Icons.AutoMirrored.Filled.Help.

> Task :app:processDebugJavaRes
> Task :app:compileDebugJavaWithJavac
> Task :app:mergeExtDexDebug
> Task :app:dexBuilderDebug
> Task :app:mergeProjectDexDebug
> Task :app:mergeDebugJavaResource
> Task :app:packageDebug
> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 18s
40 actionable tasks: 40 executed
Configuration cache entry stored.
```

## Confirmações

- `git diff --check`: limpo.
- Nenhum arquivo `.xls` aparece no `git status`.
- `ScaleWorkbookParser.kt`, `PlantaoWorkbookParser.kt`, `ScaleParseResult.kt`, `ShiftDay.kt`, `ShiftType.kt`, `PlantaoShift.kt`, `ScheduleModels.kt` e `ScheduleEnums.kt` não foram alterados.
- Nenhum mapper/repositório Firestore foi criado ou alterado nesta fase.
- Nenhum dado foi gravado no Firebase/Firestore.
- Nenhuma UI, `CalendarScreen`, `PlantaoScreen`, Dropbox, OneDrive, atualização do app, Gradle, Hilt, Room, Retrofit ou WorkManager foi alterado.
- `versionCode` e `versionName` permanecem inalterados: `versionCode = 21`, `versionName = "1.13.1"`.
- Arquivos de código permanentes criados: somente os 4 arquivos em `data/schedule/importer/`.
- Além dos 4 arquivos de código, este relatório `docs/ai-workflow/CODEX_RESULT.md` foi atualizado conforme exigido pela entrega.

## Observações

- O plantão real validado cobre `2026-06-25` a `2026-07-26`, enquanto a escala cobre `2026-06-26` a `2026-07-25`. O parser aceitou os dados sem warnings/errors; fica registrado só como diferença de intervalo entre os fixtures.
- O XML do teste temporário também registrou no `system-err`: `ERROR StatusLogger Log4j2 could not find a logging implementation...`; isso veio da pilha de teste/Apache POI e não falhou a execução.
- Já havia alterações pré-existentes em `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e a pasta não rastreada `referencias/claude/escala-soc/build/`; não foram tocadas nesta fase.

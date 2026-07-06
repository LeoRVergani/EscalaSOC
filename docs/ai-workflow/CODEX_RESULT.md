FASE 7c concluída.

Criei os 9 arquivos de repositório/mapper em `data/schedule/` e registrei a entrega em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Validações:
- `./gradlew clean assembleDebug`: passou.
- `git diff --check`: limpo.
- `ScheduleModels.kt` e `ScheduleEnums.kt`: não alterados.
- `data/team/`, `data/swap/`, telas, parser, Dropbox, OneDrive e Gradle: não tocados.
- `versionCode = 21` e `versionName = "1.13.1"` permanecem inalterados.

Observação: já havia alterações pré-existentes em `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e a pasta não rastreada `referencias/claude/escala-soc/build/`; não mexi nelas.
de `Member` para Firestore e de `DocumentSnapshot`/`Map<String, Any?>` para `Member?`.

4. `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleRepository.kt`
   - Interface Kotlin pura para jornadas, turnos, períodos e atribuições de escala.

5. `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/FirestoreScheduleRepository.kt`
   - Implementação Firestore para `work_patterns`, `shift_definitions`, `schedule_periods` e `schedule_assignments`, com queries simples por `teamId` e filtros complementares em Kotlin.

6. `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleFirestoreMapper.kt`
   - Mapper defensivo para `WorkPattern`, `ShiftDefinition`, `SchedulePeriod` e `ScheduleAssignment`.

7. `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/OnCallRepository.kt`
   - Interface Kotlin pura para períodos e atribuições de plantão.

8. `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/FirestoreOnCallRepository.kt`
   - Implementação Firestore para `oncall_periods` e `oncall_assignments`, com query simples por `teamId` e filtro por `periodId` em Kotlin.

9. `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/OnCallFirestoreMapper.kt`
   - Mapper defensivo para `OnCallPeriod` e `OnCallAssignment`.

## Confirmações de escopo

- `ScheduleModels.kt` e `ScheduleEnums.kt` não foram alterados.
- Nenhum repositório/mapper existente de `data/team/` ou `data/swap/` foi alterado.
- Nenhuma tela, parser, Dropbox, OneDrive ou arquivo Gradle foi tocado.
- `versionCode` e `versionName` permanecem inalterados: `versionCode = 21`, `versionName = "1.13.1"`.
- Não foi criado repositório para `source_files` nem para `import_jobs`.
- Não houve alteração de UI, dashboard, parser, fixtures `.xls`, Firestore rules, Hilt, Room, Retrofit ou WorkManager.

## Conversão de datas/horas

- `LocalDate` foi gravado/lido como string ISO-8601 com `DateTimeFormatter.ISO_LOCAL_DATE`.
- `LocalTime` foi gravado/lido como string ISO-8601 com `DateTimeFormatter.ISO_LOCAL_TIME`.
- `LocalDateTime` foi gravado/lido como string ISO-8601 com `DateTimeFormatter.ISO_LOCAL_DATE_TIME`.
- `Instant` foi gravado/lido como `Timestamp`, seguindo o padrão de `TeamFirestoreMapper.kt`.
- Não ficou ambiguidade pendente nessa conversão.

## Validação

`git diff --check`: passou sem saída.

`./gradlew clean assembleDebug`: passou.

Saída final:

```text
Reusing configuration cache.
> Task :app:generateDebugAssets UP-TO-DATE
> Task :app:preBuild UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:clean
> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE
> Task :app:validateSigningDebug
> Task :app:createDebugCompatibleScreenManifests
> Task :app:writeDebugSigningConfigVersions
> Task :app:writeDebugAppMetadata
> Task :app:processDebugGoogleServices
> Task :app:generateDebugResources
> Task :app:javaPreCompileDebug
> Task :app:generateDebugBuildConfig
> Task :app:desugarDebugFileDependencies
> Task :app:mergeDebugJniLibFolders
> Task :app:mapDebugSourceSetPaths
> Task :app:extractDeepLinksDebug
> Task :app:packageDebugResources
> Task :app:mergeDebugAssets
> Task :app:processDebugNavigationResources
> Task :app:compressDebugAssets
> Task :app:compileDebugNavigationResources
> Task :app:mergeDebugNativeLibs
> Task :app:checkDebugAarMetadata

> Task :app:stripDebugDebugSymbols
Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so, libdatastore_shared_counter.so. Run with --info option to learn more.

> Task :app:parseDebugLocalResources
> Task :app:generateDebugRFile
> Task :app:checkDebugDuplicateClasses
> Task :app:mergeLibDexDebug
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
> Task :app:dexBuilderDebug
> Task :app:mergeProjectDexDebug
> Task :app:mergeExtDexDebug
> Task :app:mergeDebugJavaResource
> Task :app:packageDebug
> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 17s
40 actionable tasks: 40 executed
Configuration cache entry reused.
```

## Observações

- Havia alterações pré-existentes em `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e a pasta não rastreada `referencias/claude/escala-soc/build/`; não foram tocadas por esta fase.

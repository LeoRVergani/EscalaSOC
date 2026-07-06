Implementado e documentado em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Criados os 8 arquivos pedidos:
- `SourceFileRepository` + Firestore repo + mapper
- `ImportJobRepository` + Firestore repo + mapper
- `ScheduleImportPreviewWriter`
- `SchedulePreviewWriterInstrumentedSmokeTest`

A guarda contra período ativo ficou em `saveSchedulePreview(...)` e `saveOnCallPreview(...)`, antes de qualquer gravação. Os períodos e plantões são forçados para rascunho (`active = false`, `publishedAt = null`, `publishedBy = null`), e `OnCallAssignment` também sai `active = false`.

Validação:
- `./gradlew clean assembleDebug`: passou.
- `git diff --check`: limpo.
- `./gradlew assembleDebugAndroidTest`: bloqueado pelo sandbox antes de compilar, por lock em `~/.gradle` e depois por bloqueio de socket local do Gradle (`FileLockContentionHandler`). Registrei a saída completa em `CODEX_RESULT.md`.

Não alterei os arquivos da FASE 7c/7d-1, nem `ScheduleModels.kt`, `ScheduleEnums.kt`, parser, telas, Dropbox/OneDrive/update ou versão. `versionCode = 21`, `versionName = 1.13.1`, e nenhum `.xls/.xlsx` aparece no `git status`.

Observação: já existiam alterações fora desta fase em `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/`; preservei.
/br/com/leorvergani/escalasoc/data/schedule/importer/ScheduleImportPreviewWriter.kt`
   - Coordenador que grava previews de escala e plantão como rascunho no Firestore, cria `source_files`/`import_jobs`, marca job como `FAILED` em falha posterior e nunca publica automaticamente.
8. `app/src/androidTest/java/br/com/leorvergani/escalasoc/data/schedule/importer/SchedulePreviewWriterInstrumentedSmokeTest.kt`
   - Smoke test instrumentado entregue para execução futura em emulador/dispositivo com fixtures em `/sdcard/Download`.

## Arquivos preservados

Nenhum arquivo da FASE 7c/7d-1 foi alterado:

- `MemberRepository.kt`, `FirestoreMemberRepository.kt`, `MemberFirestoreMapper.kt`
- `ScheduleRepository.kt`, `FirestoreScheduleRepository.kt`, `ScheduleFirestoreMapper.kt`
- `OnCallRepository.kt`, `FirestoreOnCallRepository.kt`, `OnCallFirestoreMapper.kt`
- `ScheduleImportPreview.kt`, `ScheduleImportConverter.kt`, `OnCallImportConverter.kt`, `LocalFixtureImportPreview.kt`

Também não foram alterados `ScheduleModels.kt`, `ScheduleEnums.kt`, parser, telas, Dropbox, OneDrive, atualização do app, `versionCode` ou `versionName`.

## Guardas e rascunho

- A guarda contra sobrescrever período ativo está em `ScheduleImportPreviewWriter.saveSchedulePreview(...)`, antes de qualquer gravação, usando `scheduleRepository.listSchedulePeriods(preview.teamId)` e comparando `periodId` + `active == true`.
- A guarda equivalente de plantão está em `ScheduleImportPreviewWriter.saveOnCallPreview(...)`, antes de qualquer gravação, usando `onCallRepository.listOnCallPeriods(preview.teamId)` e comparando `periodId` + `active == true`.
- `SchedulePeriod` é gravado com `sourceFileId` preenchido e `active = false`, `publishedAt = null`, `publishedBy = null`.
- `OnCallPeriod` é gravado com `sourceFileId` preenchido e `active = false`, `publishedAt = null`, `publishedBy = null`.
- `OnCallAssignment` é gravado com `sourceFileId` preenchido e `active = false`.

## Validação

### `./gradlew clean assembleDebug`

Resultado: passou.

```text
Calculating task graph as configuration cache cannot be reused because a build logic input of type 'IsTerminalSmartValueSource' has changed.
> Task :app:generateDebugAssets UP-TO-DATE
> Task :app:preBuild UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:clean
> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE
> Task :app:mergeDebugJniLibFolders
> Task :app:generateDebugResources
> Task :app:validateSigningDebug
> Task :app:desugarDebugFileDependencies
> Task :app:processDebugGoogleServices
> Task :app:writeDebugAppMetadata
> Task :app:javaPreCompileDebug
> Task :app:generateDebugBuildConfig
> Task :app:writeDebugSigningConfigVersions
> Task :app:createDebugCompatibleScreenManifests
> Task :app:mapDebugSourceSetPaths
> Task :app:extractDeepLinksDebug
> Task :app:mergeDebugAssets
> Task :app:processDebugNavigationResources
> Task :app:mergeDebugNativeLibs
> Task :app:compressDebugAssets
> Task :app:compileDebugNavigationResources
> Task :app:packageDebugResources
> Task :app:checkDebugAarMetadata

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

BUILD SUCCESSFUL in 21s
40 actionable tasks: 40 executed
Configuration cache entry stored.
```

### `./gradlew assembleDebugAndroidTest`

Resultado: não chegou a compilar por bloqueio ambiental do sandbox ao abrir lock/socket do Gradle. Não foi executado `connectedAndroidTest` nem houve interação com emulador/dispositivo.

Saída do comando pedido:

```text
Exception in thread "main" java.io.FileNotFoundException: /home/lvergani/.gradle/wrapper/dists/gradle-9.4.1-bin/arn2x92ynaizyzdaamcbpbhtj/gradle-9.4.1-bin.zip.lck (Read-only file system)
	at java.base/java.io.RandomAccessFile.open0(Native Method)
	at java.base/java.io.RandomAccessFile.open(RandomAccessFile.java:356)
	at java.base/java.io.RandomAccessFile.<init>(RandomAccessFile.java:273)
	at java.base/java.io.RandomAccessFile.<init>(RandomAccessFile.java:223)
	at org.gradle.wrapper.GradleWrapperMain.main(SourceFile:67)
```

Tentativa com `GRADLE_USER_HOME` apontando para cache local gravável do projeto:

```text
FAILURE: Build failed with an exception.

* What went wrong:
Gradle could not start your build.
> Could not create service of type FileLockContentionHandler using BasicGlobalScopeServices.createFileLockContentionHandler().
   > Could not determine a usable wildcard IP for this machine.
```

Confirmação adicional do ambiente: uma chamada JShell simples também falhou ao tentar abrir socket local com `java.net.SocketException: Operation not permitted`.

### `git diff --check`

Resultado: limpo, sem saída.

## Versão e fixtures

- `versionCode` permanece `21`.
- `versionName` permanece `1.13.1`.
- `version.json` não existe neste workspace e não foi criado/alterado.
- `git status` não mostra nenhum arquivo `.xls` ou `.xlsx`.

## Dúvidas/bloqueios

Único bloqueio: `./gradlew assembleDebugAndroidTest` não pôde ser concluído neste sandbox por restrição de escrita em `~/.gradle` e, ao mover o cache para área gravável, por bloqueio de sockets locais usados pelo Gradle para o `FileLockContentionHandler`. A implementação e o teste instrumentado foram entregues, mas a compilação do androidTest precisa ser reexecutada fora deste sandbox/restrição.

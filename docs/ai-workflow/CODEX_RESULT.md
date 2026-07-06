Concluído. Implementei a FASE 7e-2 e escrevi o relatório em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Arquivos criados/alterados por esta fase:
- [SchedulePublishService.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/SchedulePublishService.kt)
- [FirebaseImportScreen.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/FirebaseImportScreen.kt)
- [app/build.gradle.kts](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/build.gradle.kts)
- [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md)

Validações:
- `./gradlew clean assembleDebug` passou.
- `git diff --check` limpo.
- `git status` sem `.xls`.
- `versionCode = 24` / `versionName = "1.16.0"`.

Não alterei `ActiveScheduleGateway`, parsers/importadores, repositórios/mappers da fase 7c, Dropbox/OneDrive/update flow, nem copiei APK ou atualizei `version.json`.

Observação de workspace: já havia alterações pré-existentes em `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e um diretório não rastreado em `referencias/claude/escala-soc/build/`; deixei ambos intactos.
a `active = false` e `updatedAt`; não altera `publishedAt`, `publishedBy` nem o `ImportJob`.
- A tela `FirebaseImportScreen` agora carrega `import_jobs`, `schedule_periods` e `oncall_periods`, correlaciona por `sourceFileId`, exibe `active` do período e mostra ações por item quando aplicável.

## Como publicar uma escala

1. ADM abre a tela "Importação Firebase".
2. Importa uma planilha de escala, que continua sendo gravada como preview/rascunho (`active = false`).
3. Na lista "Últimas importações do time SOC", localiza o item de escala com status `PREVIEW_READY`.
4. Se houver período correlacionado e ele estiver `active = false`, toca em "Publicar escala".
5. Confirma no diálogo "Publicar escala".
6. A tela chama `SchedulePublishService.publishSchedulePeriod(...)`, recarrega a lista e passa a mostrar o período como `active = true`.

## Como publicar um plantão

1. ADM abre a tela "Importação Firebase".
2. Importa uma planilha de plantão, que continua sendo gravada como preview/rascunho (`active = false`).
3. Na lista, localiza o item de plantão com status `PREVIEW_READY`.
4. Se houver período correlacionado e ele estiver `active = false`, toca em "Publicar plantão".
5. Confirma no diálogo "Publicar plantão".
6. A tela chama `SchedulePublishService.publishOnCallPeriod(...)`, recarrega a lista e passa a mostrar o período como `active = true`.

## Confirmações de escopo

- Nada é publicado automaticamente ao abrir a tela ou ao importar preview. Publicar/desativar exige clique explícito no botão do item e confirmação em `AlertDialog`.
- `ActiveScheduleGateway.kt` não foi alterado.
- Repositórios da fase 7c não foram alterados: `ScheduleRepository`, `FirestoreScheduleRepository`, `OnCallRepository`, `FirestoreOnCallRepository`, `ImportJobRepository`, `FirestoreImportJobRepository` e mappers permanecem intactos.
- Importadores/parsers da fase 7d-1/7d-2 não foram alterados.
- Nenhum documento Firestore é apagado. A fase só faz `upsert`/atualização de campos.
- Não copiei APK e não atualizei `version.json`.
- `versionCode = 24` e `versionName = "1.16.0"`.
- A tela continua sendo alcançada pelo fluxo ADM existente; a segurança real contra escrita indevida diretamente no Firestore ainda depende de Firestore rules/Cloud Functions futuras, não implementadas nesta fase.

## Validação

- `./gradlew clean assembleDebug`: passou.
- `git diff --check`: limpo.
- `git status`: sem nenhum `.xls`.

Saída final do build:

```text
Reusing configuration cache.
> Task :app:preBuild UP-TO-DATE
> Task :app:generateDebugAssets UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:clean
> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE
> Task :app:validateSigningDebug
> Task :app:generateDebugResources
> Task :app:javaPreCompileDebug
> Task :app:desugarDebugFileDependencies
> Task :app:createDebugCompatibleScreenManifests
> Task :app:processDebugGoogleServices
> Task :app:writeDebugAppMetadata
> Task :app:writeDebugSigningConfigVersions
> Task :app:mergeDebugJniLibFolders
> Task :app:generateDebugBuildConfig
> Task :app:mapDebugSourceSetPaths
> Task :app:extractDeepLinksDebug
> Task :app:packageDebugResources
> Task :app:mergeDebugAssets
> Task :app:processDebugNavigationResources
> Task :app:compressDebugAssets
> Task :app:mergeDebugNativeLibs
> Task :app:checkDebugAarMetadata
> Task :app:compileDebugNavigationResources
> Task :app:checkDebugDuplicateClasses

> Task :app:stripDebugDebugSymbols
Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so, libdatastore_shared_counter.so. Run with --info option to learn more.

> Task :app:parseDebugLocalResources
> Task :app:mergeLibDexDebug
> Task :app:generateDebugRFile
> Task :app:processDebugMainManifest
> Task :app:processDebugManifest
> Task :app:processDebugManifestForPackage
> Task :app:generateDebugGlobalSynthetics
> Task :app:mergeDebugResources
> Task :app:processDebugResources
> Task :app:mergeExtDexDebug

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

BUILD SUCCESSFUL in 23s
40 actionable tasks: 40 executed
Configuration cache entry reused.
```

## Dúvidas/bloqueios

Nenhum bloqueio encontrado.

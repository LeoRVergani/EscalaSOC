Implementada a FASE 3a.

Criado [ShiftSwapModels.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapModels.kt) com:

- `ShiftSwapStatus`
- `ShiftSwapShiftSummary`
- `ShiftSwapParticipant`
- `ShiftSwapRequest`
- helpers puros de transição: `validNextStatuses`, `canTransitionTo`, `isFinalStatus`

Atualizei [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md) com a entrega obrigatória, incluindo a saída do build.

Validação: `./gradlew clean assembleDebug` passou com `BUILD SUCCESSFUL in 20s`. Só apareceram avisos já existentes de deprecation/MSAL e o aviso de strip da lib `androidx.graphics.path`.

Não criei Firebase, repositório, UI, ViewModel, navegação, dependência Gradle, `ALLOWED_COORDINATOR_EMAILS`, nem alterei `versionCode`/`versionName`. Não fiz commit.
pe` reutilizando `domain/model/ShiftType.kt`
  - `label: String`
  - `startTime: LocalTime?`
  - `endTime: LocalTime?`
- `data class ShiftSwapParticipant`
  - `email: String`
  - `displayName: String?`
  - `scaleName: String?`
- `data class ShiftSwapRequest`
  - `id: String`
  - `requester: ShiftSwapParticipant`
  - `target: ShiftSwapParticipant`
  - `requesterShift: ShiftSwapShiftSummary`
  - `targetShift: ShiftSwapShiftSummary`
  - `status: ShiftSwapStatus`
  - `createdAt: Instant`
  - `updatedAt: Instant`
  - `targetRespondedAt: Instant?`
  - `coordinatorRespondedAt: Instant?`
  - `coordinatorEmail: String?`
  - `coordinatorName: String?`
  - `rejectReason: String?`
  - `notes: String?`
  - `sourceScalePeriod: String?`
  - `sourceScaleVersionOrImportDate: String?`
- Funcoes/propriedade utilitarias puras:
  - `ShiftSwapStatus.validNextStatuses(): Set<ShiftSwapStatus>`
  - `ShiftSwapStatus.canTransitionTo(nextStatus: ShiftSwapStatus): Boolean`
  - `ShiftSwapStatus.isFinalStatus: Boolean`

## Confirmacoes de escopo

- Implementada somente a FASE 3a.
- Nao foi criado `ShiftSwapRepository`.
- Nao foi criada interface ou implementacao de repositorio.
- Nao foi adicionado Firebase, Firestore, `google-services.json`, `firestore.rules` ou Cloud Functions.
- Nao foi criada UI, ViewModel, navegacao ou chamada real de solicitacao de troca.
- Nao foi usado `ALLOWED_ADMIN_EMAILS`.
- Nao foi criado `ALLOWED_COORDINATOR_EMAILS`.
- Nao foi alterado Gradle.
- Nao foi alterado `versionCode`.
- Nao foi alterado `versionName`.
- Nao foi copiado APK.
- Nao foi criado ou atualizado `version.json`.
- Nao foram alterados arquivos em `docs/spec/`.

## Resultado do build

Comando executado:

```bash
./gradlew clean assembleDebug
```

Resultado: BUILD SUCCESSFUL.

Saida:

```text
Calculating task graph as configuration cache cannot be reused because a build logic input of type 'IsTerminalSmartValueSource' has changed.
> Task :app:preBuild UP-TO-DATE
> Task :app:generateDebugAssets UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:clean
> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE
> Task :app:generateDebugBuildConfig
> Task :app:writeDebugSigningConfigVersions
> Task :app:extractDeepLinksDebug
> Task :app:mapDebugSourceSetPaths
> Task :app:generateDebugResources
> Task :app:validateSigningDebug
> Task :app:writeDebugAppMetadata
> Task :app:javaPreCompileDebug
> Task :app:desugarDebugFileDependencies
> Task :app:createDebugCompatibleScreenManifests
> Task :app:mergeDebugJniLibFolders
> Task :app:packageDebugResources
> Task :app:mergeDebugAssets
> Task :app:processDebugNavigationResources
> Task :app:compressDebugAssets
> Task :app:mergeDebugNativeLibs
> Task :app:compileDebugNavigationResources
> Task :app:checkDebugAarMetadata

> Task :app:stripDebugDebugSymbols
Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so. Run with --info option to learn more.

> Task :app:checkDebugDuplicateClasses
> Task :app:parseDebugLocalResources
> Task :app:generateDebugRFile
> Task :app:mergeLibDexDebug
> Task :app:processDebugMainManifest
> Task :app:processDebugManifest
> Task :app:processDebugManifestForPackage
> Task :app:generateDebugGlobalSynthetics
> Task :app:mergeDebugResources
> Task :app:processDebugResources

> Task :app:compileDebugKotlin
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:81:17 'fun acquireTokenSilentAsync(p0: Array<(out) String!>, p1: String, p2: SilentAuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:102:17 'fun acquireToken(p0: Activity, p1: Array<(out) String!>, p2: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:137:17 'fun signIn(p0: Activity, p1: String?, p2: Array<(out) String!>, p3: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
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

BUILD SUCCESSFUL in 20s
39 actionable tasks: 39 executed
Configuration cache entry stored.
```

Avisos observados: deprecations ja existentes em `MicrosoftAuthManager.kt`/`Common.kt` e aviso de strip de `libandroidx.graphics.path.so`. Nenhum erro.

## Uso previsto na FASE 3b

Na FASE 3b, quando o projeto Firebase estiver pronto e o `google-services.json` for fornecido, estes modelos devem ser a base do `ShiftSwapRepository` e da implementacao Firestore. A fase futura devera criar os conversores/mapeamento para documentos Firestore, validar transicoes de status e gravar os snapshots de tecnico/turno sem alterar a planilha oficial.

## Duvidas ou bloqueios

Nenhum bloqueio tecnico nesta fase. A proxima fase com repositorio Firestore continua bloqueada ate a criacao/configuracao do projeto Firebase e fornecimento do `google-services.json`.

Concluído.

Alterei apenas [DemoAccounts.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/demo/DemoAccounts.kt:13):

- `REQUESTER.email`: `testesoc.a@ici.tec.br`
- `TARGET.email`: `testesoc.b@ici.tec.br`

Mantive `scaleName`, `displayName` e `role` intactos. Não alterei `RequestSwapDialog.kt` nem os demais arquivos Kotlin citados; confirmei que não havia e-mail antigo duplicado no código. As ocorrências restantes de `teste.soc1`/`teste.soc2` estão só em docs históricos.

Também atualizei [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md:1) com as confirmações e a saída do build.

Validação: `./gradlew clean assembleDebug` passou com `BUILD SUCCESSFUL in 28s`.

Não fiz commit. O workspace ainda tem itens não rastreados que já estavam presentes: `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/`.
ebugAssets UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:clean
> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE
> Task :app:javaPreCompileDebug
> Task :app:generateDebugBuildConfig
> Task :app:writeDebugAppMetadata
> Task :app:generateDebugResources
> Task :app:validateSigningDebug
> Task :app:desugarDebugFileDependencies
> Task :app:createDebugCompatibleScreenManifests
> Task :app:writeDebugSigningConfigVersions
> Task :app:processDebugGoogleServices
> Task :app:mergeDebugJniLibFolders
> Task :app:extractDeepLinksDebug
> Task :app:mapDebugSourceSetPaths
> Task :app:mergeDebugAssets
> Task :app:packageDebugResources
> Task :app:processDebugNavigationResources
> Task :app:compressDebugAssets
> Task :app:mergeDebugNativeLibs
> Task :app:compileDebugNavigationResources

> Task :app:stripDebugDebugSymbols
Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so, libdatastore_shared_counter.so. Run with --info option to learn more.

> Task :app:checkDebugAarMetadata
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

BUILD SUCCESSFUL in 28s
40 actionable tasks: 40 executed
Configuration cache entry stored.
```

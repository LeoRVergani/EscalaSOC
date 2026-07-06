Implementado e registrado em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Arquivos da fase:
- [FirebaseImportScreen.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/FirebaseImportScreen.kt) novo
- [SettingsScreen.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt)
- [EscalaSocApp.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/navigation/EscalaSocApp.kt)
- [app/build.gradle.kts](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/build.gradle.kts), com `versionCode = 22` e `versionName = "1.14.0"`

Validação:
- `./gradlew clean assembleDebug`: passou.
- `git diff --check`: limpo.
- `git status` não mostra `.xls`/`.xlsx`.
- Não alterei `data/schedule/`, parser, `CalendarScreen`, `PlantaoScreen`, Dropbox, OneDrive ou update.

A tela fica em `Perfil` -> `Administração da escala` -> `Importação Firebase`, somente dentro do bloco ADM autorizado. Ela grava apenas rascunho (`active = false`) e não tem ação de publicar/ativar.

Observação: `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/` já aparecem no status como alterações fora desta entrega; não mexi neles.
trar como ADM, se ainda não estiver autorizado -> `Importação Firebase`.

## Validação

### `./gradlew clean assembleDebug`

Resultado: passou.

```text
> Task :app:generateDebugRFile
> Task :app:mergeLibDexDebug
> Task :app:processDebugMainManifest
> Task :app:processDebugManifest
> Task :app:processDebugManifestForPackage
> Task :app:mergeDebugResources
> Task :app:generateDebugGlobalSynthetics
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

BUILD SUCCESSFUL in 55s
40 actionable tasks: 40 executed
Configuration cache entry stored.
```

### `git diff --check`

Resultado: limpo, sem saída.

## Dúvidas/bloqueios

Nenhum bloqueio. O teste manual de UI com seleção real de arquivos não foi executado, conforme instruído.

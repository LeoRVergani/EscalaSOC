# CODEX_RESULT

## Fase executada

FASE 1 - Sessao Microsoft para usuario comum.

## Arquivos criados

- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/UserSession.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/UserSessionStorage.kt`
- `docs/ai-workflow/CODEX_RESULT.md`

## Arquivos alterados

- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt`
- `app/build.gradle.kts`

## Resumo do que mudou

- Criada storage dedicada para sessao Microsoft do usuario comum usando `SharedPreferences` em `escala_soc_user_session`, com `userEmail`, `userDisplayName` e `clear()`.
- Criado estado em memoria `UserSession`, separado de `ScaleSession`, para expor e-mail, nome de exibicao e estado logado/deslogado.
- Adicionado um novo card "Conta corporativa" abaixo do card "Administracao da escala" no Perfil.
- O novo card usa `MicrosoftAuthManager.signIn()`, `auth.accessToken()` e `MicrosoftGraphClient().me(token)` para identificar e-mail/UPN e nome de exibicao.
- O login comum salva a sessao em `UserSessionStorage` e atualiza `UserSession`.
- O botao "Sair da conta" chama `MicrosoftAuthManager.signOut()` e limpa apenas a storage nova de usuario comum.
- Depois do login, o app tenta associar automaticamente a conta Microsoft a um colaborador da escala usando comparacao normalizada e conservadora. Se houver exatamente um match, preenche `ScaleSession.selectedCollaborator`; se nao houver match ou houver ambiguidade, mantem o fluxo manual.
- Atualizado versionamento em `app/build.gradle.kts`: `versionCode` 14 -> 15 e `versionName` 1.8.1 -> 1.9.0.

## Confirmacao do que foi preservado

- Implementada somente a FASE 1.
- Nao foi implementada FASE 2 ou posterior.
- Nao foi criado `data/swap`.
- Nao foi criado Firebase, Firestore, FCM, `firestore.rules` ou `functions/index.js`.
- Nao foi criado `AdminConfig.ALLOWED_COORDINATOR_EMAILS`.
- Nao foi alterado parser.
- Nao foi alterada importacao manual.
- Nao foi alterado "Procurar escalas".
- Nao foi alterado OneDrive ADM.
- Nao foi alterado Dropbox ADM.
- Nao foi alterada atualizacao via `version.json`.
- Nao foi alterado clima.
- Nao foram alteradas notificacoes existentes.
- Nao foi alterado Plantao COSI.
- Nao foi alterado bottom navigation.
- Nao foi alterado `ScaleSession.kt`.
- Nao foi alterado `MicrosoftAuthManager.kt`, `MicrosoftGraphClient.kt` ou `MicrosoftGraphModels.kt`.
- Nao foi alterado `AndroidManifest.xml`.
- Nao foram alterados arquivos em `docs/spec/`.
- O card "Administracao da escala" foi preservado; o novo card foi adicionado separado e abaixo dele.
- Nao foram logados tokens, authorization codes, refresh tokens ou access tokens.
- Nao foi copiado APK nem atualizado `version.json`, conforme instrucao especifica desta fase.

## Resultado do build

Comando executado:

```bash
./gradlew clean assembleDebug
```

Resultado: BUILD SUCCESSFUL.

Saida completa:

```text
Starting a Gradle Daemon, 2 incompatible Daemons could not be reused, use --status for details
Calculating task graph as no cached configuration is available for tasks: clean assembleDebug
> Task :app:preBuild UP-TO-DATE
> Task :app:generateDebugAssets UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:clean
> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE
> Task :app:validateSigningDebug
> Task :app:createDebugCompatibleScreenManifests
> Task :app:writeDebugAppMetadata
> Task :app:generateDebugResources
> Task :app:mapDebugSourceSetPaths
> Task :app:generateDebugBuildConfig
> Task :app:extractDeepLinksDebug
> Task :app:desugarDebugFileDependencies
> Task :app:writeDebugSigningConfigVersions
> Task :app:mergeDebugJniLibFolders
> Task :app:packageDebugResources
> Task :app:javaPreCompileDebug
> Task :app:processDebugNavigationResources
> Task :app:checkDebugAarMetadata
> Task :app:mergeDebugAssets
> Task :app:compileDebugNavigationResources
> Task :app:compressDebugAssets
> Task :app:mergeDebugNativeLibs
> Task :app:checkDebugDuplicateClasses
> Task :app:parseDebugLocalResources
> Task :app:mergeLibDexDebug

> Task :app:stripDebugDebugSymbols
Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so. Run with --info option to learn more.

> Task :app:generateDebugRFile
> Task :app:processDebugMainManifest
> Task :app:processDebugManifest
> Task :app:processDebugManifestForPackage
> Task :app:mergeDebugResources
> Task :app:generateDebugGlobalSynthetics
> Task :app:processDebugResources
> Task :app:mergeExtDexDebug

> Task :app:compileDebugKotlin
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:81:17 'fun acquireTokenSilentAsync(p0: Array<(out) String!>, p1: String, p2: SilentAuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:102:17 'fun acquireToken(p0: Activity, p1: Array<(out) String!>, p2: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:137:17 'fun signIn(p0: Activity, p1: String?, p2: Array<(out) String!>, p3: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/components/Common.kt:146:43 'val Icons.Filled.Help: ImageVector' is deprecated. Use the AutoMirrored version at Icons.AutoMirrored.Filled.Help.

> Task :app:processDebugJavaRes
> Task :app:compileDebugJavaWithJavac
> Task :app:mergeDebugJavaResource
> Task :app:dexBuilderDebug
> Task :app:mergeProjectDexDebug
> Task :app:packageDebug
> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 54s
39 actionable tasks: 39 executed
Configuration cache entry stored.
```

## Erros encontrados

Nenhum erro de build.

Avisos observados:

- `libandroidx.graphics.path.so` nao foi stripada e foi empacotada como esta.
- APIs MSAL usadas em `MicrosoftAuthManager.kt` ja apareciam como deprecated.
- `Icons.Filled.Help` em `Common.kt` ja aparece como deprecated.

## Como testar manualmente

1. Abrir o app.
2. Ir em Perfil.
3. No card "Conta corporativa", tocar em "Entrar com conta corporativa".
4. Concluir login Microsoft.
5. Confirmar que e-mail/UPN e nome aparecem no card.
6. Fechar e reabrir o app e confirmar que a sessao continua aparecendo.
7. Se houver escala carregada, confirmar se o analista foi associado automaticamente quando houver match unico.
8. Se nao houver match, confirmar que a selecao manual continua funcionando.
9. Confirmar que o card "Administracao da escala" continua funcionando normalmente para ADM.

## Commit

Nao fiz commit.


Concluído. Criei apenas o novo pacote `data/team/` com:

- [TeamModels.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/team/TeamModels.kt)
- [TeamRepository.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/team/TeamRepository.kt)
- [FirestoreTeamRepository.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/team/FirestoreTeamRepository.kt)
- [TeamFirestoreMapper.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/team/TeamFirestoreMapper.kt)

Também atualizei [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md) com o relatório obrigatório da fase, incluindo saída final do build, escopo, versionamento, decisão de filtrar em Kotlin e próximos usos.

Validação: `./gradlew clean assembleDebug` passou com `BUILD SUCCESSFUL in 26s`. `versionCode = 18` e `versionName = "1.12.0"` não foram alterados. Nenhuma UI ou arquivo em `data/swap/` foi editado. Não fiz commit.

Observação de worktree: `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/` continuam não rastreados como já estavam; deixei esses itens intocados.
cao, tela, parser, OneDrive, Dropbox, update, `firestore.rules`, Cloud Functions, FCM/push ou modo de teste foi criado/alterado.
- Nenhum arquivo em `data/swap/` foi editado.
- Alem deste relatorio obrigatorio (`docs/ai-workflow/CODEX_RESULT.md`), nenhum arquivo fora de `app/src/main/java/br/com/leorvergani/escalasoc/data/team/` foi alterado por esta fase.
- `versionCode` e `versionName` nao foram alterados. Permanecem:
  - `versionCode = 18`
  - `versionName = "1.12.0"`

## Build

Comando executado:

```bash
./gradlew clean assembleDebug
```

Resultado: passou.

Saida final:

```text
Reusing configuration cache.
> Task :app:generateDebugAssets UP-TO-DATE
> Task :app:preBuild UP-TO-DATE
> Task :app:preDebugBuild UP-TO-DATE
> Task :app:clean
> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE
> Task :app:validateSigningDebug
> Task :app:processDebugGoogleServices
> Task :app:generateDebugBuildConfig
> Task :app:writeDebugAppMetadata
> Task :app:desugarDebugFileDependencies
> Task :app:generateDebugResources
> Task :app:javaPreCompileDebug
> Task :app:createDebugCompatibleScreenManifests
> Task :app:writeDebugSigningConfigVersions
> Task :app:mapDebugSourceSetPaths
> Task :app:extractDeepLinksDebug
> Task :app:mergeDebugJniLibFolders
> Task :app:processDebugNavigationResources
> Task :app:mergeDebugAssets
> Task :app:compileDebugNavigationResources
> Task :app:compressDebugAssets
> Task :app:mergeDebugNativeLibs
> Task :app:packageDebugResources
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

BUILD SUCCESSFUL in 26s
40 actionable tasks: 40 executed
Configuration cache entry reused.
```

Os avisos sao pre-existentes: APIs MSAL depreciadas e `Icons.Filled.Help` depreciado.

## Decisao Firestore/Kotlin

As checagens/listagens por e-mail (`approverEmails` e `adminEmails`) nao usam `whereArrayContains`. O repositorio busca os times (`listActiveTeams()` para aprovadores e colecao inteira para admins) e filtra em Kotlin com `TeamConfig.hasApprover()`/`TeamConfig.hasAdmin()`.

Motivo: nesta fase nao serao criados indices/regras Firestore, e a colecao `teams` deve ser pequena. Filtrar em Kotlin evita depender de indice composto ou configuracao Firestore adicional agora.

## Uso nas proximas fases

- FASE 6c: a tela "Administracao de times" podera usar `createTeam`, `updateTeam`, `listActiveTeams`, `getTeamById` e as consultas de admin.
- FASE 6d: a selecao de time ativo podera listar apenas times ativos com `listActiveTeams()`.
- FASE 6e: a tela "Aprovacoes" podera descobrir quais times ativos o usuario aprova com `listTeamsWhereApprover(email)` e limitar as solicitacoes por time.

## Duvidas/bloqueios

Nenhuma duvida ou bloqueio encontrado.

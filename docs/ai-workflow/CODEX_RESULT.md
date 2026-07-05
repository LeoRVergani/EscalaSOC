Implementado a FASE 5.

Criei [RequestSwapDialog.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/swap/RequestSwapDialog.kt), alterei apenas `RealDayDetailCard` em [CalendarScreen.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/calendar/CalendarScreen.kt:311), atualizei [app/build.gradle.kts](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/build.gradle.kts:31) para `versionCode = 18` e `versionName = "1.12.0"`, e escrevi o relatório em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

O escopo ficou restrito à solicitação a partir da Escala: sem coordenador, push, Cloud Functions, regras Firestore ou edição de planilha. Os arquivos de `data/swap/`, sessão, `DayShiftsReader.kt` e `CollaboratorComponents.kt` foram só usados, não editados.

Build executado: `./gradlew clean assembleDebug` passou com `BUILD SUCCESSFUL in 17s`. `git diff --check` também está limpo. Não fiz commit. Há itens pré-existentes ainda no status fora do escopo: `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/`.
essao, `DayShiftsReader.kt` e `CollaboratorComponents.kt` nao foram editados, apenas usados.

Arquivos usados diretamente:

- `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapModels.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/FirestoreShiftSwapRepository.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/UserSession.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/ScaleSession.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/parser/DayShiftsReader.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/components/CollaboratorComponents.kt`

## Logica implementada

`RequestSwapDialog(day: ShiftDay, onDismiss: () -> Unit)`:

- Se o usuario nao esta logado, mostra exatamente: `Entre com sua conta corporativa para solicitar troca.`
- Se nao ha colaborador selecionado na escala, mostra exatamente: `Selecione seu nome na escala antes de solicitar troca.`
- No fluxo normal:
  - Lista `ScaleSession.lastParseResult?.validCollaborators().orEmpty()`, excluindo `ScaleSession.selectedCollaborator` com comparacao sem diferenciar maiusculas/minusculas.
  - Usa `CollaboratorChip` em grade e `CollaboratorAvatar` no resumo do colaborador atual.
  - Se nao houver colegas, mostra `Nenhum colega disponível para troca.`
  - Ao escolher um colega, mostra exatamente: `Você quer solicitar troca deste turno com $colega?`
  - Ao confirmar, mostra estado de envio e desabilita o botao.
  - Busca o turno do colega no mesmo dia com `DayShiftsReader().readShiftsForDate(File(persistedPath), extension, day.date)` em `Dispatchers.IO`.
  - Se o arquivo/extensao local estiverem ausentes, ou se o colega nao for encontrado em nenhum turno, mostra: `Não foi possível identificar o turno de $colega nesse dia.`
  - Cria `ShiftSwapRequest` com `requesterShift` vindo do `ShiftDay`, `targetShift` vindo do `ShiftType` encontrado, e `status = PENDENTE_TECNICO_DESTINO`.
  - Chama `ShiftSwapRepository.createRequest` usando `FirestoreShiftSwapRepository`.
  - Em sucesso, mostra exatamente: `Solicitação enviada.`
  - Em falha, mostra erro generico: `Não foi possível enviar a solicitação. Tente novamente.`

## E-mail derivado do colega

Como esta fase ainda nao tem diretorio real de e-mails corporativos por colaborador, o e-mail do colega foi derivado assim:

- pega o dominio do e-mail do usuario logado depois de `@`;
- normaliza o nome do colega para minusculo e remove espacos;
- combina `nomeNormalizado@dominio`.

Exemplo: usuario logado `fulano@ici.tec.br` e colega `altaborda` vira `altaborda@ici.tec.br`.

O codigo tem comentario curto indicando que isso e uma simplificacao desta fase e que uma fase futura pode substituir por um diretorio real de usuarios.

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
> Task :app:desugarDebugFileDependencies
> Task :app:createDebugCompatibleScreenManifests
> Task :app:generateDebugResources
> Task :app:writeDebugAppMetadata
> Task :app:javaPreCompileDebug
> Task :app:validateSigningDebug
> Task :app:processDebugGoogleServices
> Task :app:generateDebugBuildConfig
> Task :app:writeDebugSigningConfigVersions
> Task :app:mergeDebugJniLibFolders
> Task :app:extractDeepLinksDebug
> Task :app:mapDebugSourceSetPaths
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
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:81:17 'fun acquireTokenSilentAsync(p0: Array<(out) String!>, p1: String, p2: SilentAuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:102:17 'fun acquireToken(p0: Activity, p1: Array<(out) String!>, p2: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:137:17 'fun signIn(p0: Activity, p1: String?, p2: Array<(out) String!>, p3: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/components/Common.kt:146:43 'val Icons.Filled.Help: ImageVector' is deprecated. Use the AutoMirrored version at Icons.AutoMirrored.Filled.Help.

> Task :app:processDebugJavaRes
> Task :app:compileDebugJavaWithJavac
> Task :app:dexBuilderDebug
> Task :app:mergeProjectDexDebug
> Task :app:mergeDebugJavaResource
> Task :app:mergeExtDexDebug
> Task :app:packageDebug
> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 17s
40 actionable tasks: 40 executed
Configuration cache entry reused.
```

## Como testar manualmente

1. Abrir a aba Escala.
2. Selecionar um dia com turno de trabalho.
3. Tocar em `Solicitar troca`.
4. Escolher um colega.
5. Confirmar em `Enviar solicitação`.
6. Ver a mensagem `Solicitação enviada.`
7. Abrir `Trocas de escala` > `Enviados` e conferir se o pedido aparece.

## Duvidas ou bloqueios

Nenhum bloqueio encontrado.

Observacao: o envio real depende de o Firestore estar acessivel no ambiente/dispositivo usado no teste, como nas fases anteriores.

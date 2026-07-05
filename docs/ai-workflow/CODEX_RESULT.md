Implementado a FASE 4.

Criei [ShiftSwapScreen.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/swap/ShiftSwapScreen.kt) e alterei [SettingsScreen.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt), [EscalaSocApp.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/navigation/EscalaSocApp.kt), [app/build.gradle.kts](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/build.gradle.kts) e [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Build executado: `./gradlew clean assembleDebug` passou com `BUILD SUCCESSFUL in 42s`.
Versão atualizada: `versionCode = 17`, `versionName = "1.11.0"`.

Confirmei no relatório que o escopo ficou restrito à tela de solicitações: sem criar solicitação nova, sem coordenador, sem push/Cloud Functions/regras Firestore e sem item novo na bottom navigation. Também confirmei que `data/swap/` e `data/session/` não foram editados, e que os cards “Administração da escala” e “Conta corporativa” não tiveram conteúdo alterado.
dicionado um card separado "Trocas de escala" abaixo de "Conta corporativa".

## Versionamento

- `versionCode`: 16 -> 17
- `versionName`: 1.10.0 -> 1.11.0

## Build

Comando executado:

```bash
./gradlew clean assembleDebug
```

Resultado: passou.

Saida final:

```text
> Task :app:compileDebugKotlin
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:81:17 'fun acquireTokenSilentAsync(p0: Array<(out) String!>, p1: String, p2: SilentAuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:102:17 'fun acquireToken(p0: Activity, p1: Array<(out) String!>, p2: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:137:17 'fun signIn(p0: Activity, p1: String?, p2: Array<(out) String!>, p3: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/ui/components/Common.kt:146:43 'val Icons.Filled.Help: ImageVector' is deprecated. Use the AutoMirrored version at Icons.AutoMirrored.Filled.Help.

> Task :app:processDebugJavaRes
> Task :app:compileDebugJavaWithJavac
> Task :app:mergeDebugJavaResource
> Task :app:mergeExtDexDebug
> Task :app:dexBuilderDebug
> Task :app:mergeProjectDexDebug
> Task :app:packageDebug
> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 42s
40 actionable tasks: 40 executed
Configuration cache entry stored.
```

## Como testar manualmente

- Abrir Perfil sem estar logado, tocar em "Ver minhas solicitações" no card "Trocas de escala" e confirmar a mensagem: "Entre com sua conta corporativa para ver suas solicitações."
- Entrar com a conta corporativa pelo card "Conta corporativa", voltar ao card "Trocas de escala" e abrir "Ver minhas solicitações".
- Com usuário logado, confirmar que a tela mostra "Recebidos" e "Enviados" com estado de carregamento, erro ou vazio. Nesta fase ainda pode aparecer vazio porque não existe fluxo de criação de solicitação real no app.
- Quando houver solicitações reais no Firestore para o e-mail logado, validar que recebidas pendentes mostram "Aceitar"/"Recusar" e enviadas pendentes mostram "Cancelar".

## Duvidas/Bloqueios

- Nenhum bloqueio de build.
- Em runtime, leitura/escrita pode falhar se as regras/configuração atual do Firestore não permitirem a operação. Esta fase não altera regras Firestore por escopo.
- Itens fora do escopo já estavam presentes no status e não foram alterados: `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/`.

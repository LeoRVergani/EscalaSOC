Implementado e registrado em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Alterações feitas:
- `ShiftSwapRequest` agora tem `teamId`/`teamName` opcionais.
- Mapper Firestore grava e lê os dois campos sem quebrar documentos antigos.
- Novas solicitações gravam:
  - Demo: `soc-demo` / `SOC DEMO`
  - Login real: `soc` / `SOC`
- Tela de solicitações mostra `Time: ...`, com fallback `Time: Não identificado`.
- Versão atualizada para `versionCode = 20`, `versionName = "1.13.0"`.

Verificação:
- `./gradlew clean assembleDebug` passou com `BUILD SUCCESSFUL in 53s`.
- `git diff --check` limpo.

Observação: já existiam arquivos não rastreados antes/fora da alteração (`docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/`); não mexi neles.
demo` / `SOC DEMO`.
  - Login Microsoft real usa fallback temporário `soc` / `SOC`.
  - A lógica de `deriveColleagueEmail()` foi preservada.

- `app/src/main/java/br/com/leorvergani/escalasoc/ui/swap/ShiftSwapScreen.kt`
  - Card de solicitação agora exibe `Time: <nome>`.
  - Quando `teamName` é nulo, exibe `Time: Não identificado`.

- `app/build.gradle.kts`
  - `versionCode` atualizado de `19` para `20`.
  - `versionName` atualizado de `1.12.1` para `1.13.0`.

- `docs/ai-workflow/CODEX_RESULT.md`
  - Relatório desta execução.

## Compatibilidade com documentos antigos

Solicitações antigas sem `teamId`/`teamName` continuam sendo lidas porque o mapper usa `string("teamId")` e `string("teamName")` sem `?: return null`.

Assim, a ausência desses campos não invalida o documento; o objeto fica com `teamId = null` e `teamName = null`, e a tela mostra o fallback `Time: Não identificado`.

## Lógica de resolução de time

- Se `UserSession.userEmail` bater com algum e-mail de `DemoUser.entries`, comparação case-insensitive, a solicitação grava:
  - `teamId = "soc-demo"`
  - `teamName = "SOC DEMO"`

- Caso contrário, para login Microsoft real, a solicitação grava o fallback temporário:
  - `teamId = "soc"`
  - `teamName = "SOC"`

## Versionamento

- Novo `versionCode`: `20`
- Novo `versionName`: `1.13.0`

## Build

Comando executado:

```bash
./gradlew clean assembleDebug
```

Resultado: passou.

Saída final:

```text
> Task :app:compileDebugKotlin
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:81:17 'fun acquireTokenSilentAsync(p0: Array<(out) String!>, p1: String, p2: SilentAuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:102:17 'fun acquireToken(p0: Activity, p1: Array<(out) String!>, p2: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:137:17 'fun signIn(p0: Activity, p1: String?, p2: Array<(out) String!>, p3: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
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

BUILD SUCCESSFUL in 53s
40 actionable tasks: 40 executed
Configuration cache entry stored.
```

## Teste manual sugerido

1. Entrar como Teste SOC A.
2. Solicitar troca com Teste SOC B.
3. Conferir em Enviados que a nova solicitação mostra `Time: SOC DEMO`.
4. Sair e entrar como Teste SOC B.
5. Conferir em Recebidos que o pedido aparece com o mesmo time.
6. Se houver solicitações antigas sem `teamId`/`teamName`, confirmar que elas continuam aparecendo e mostram `Time: Não identificado`, sem travar a tela.

## Dúvidas ou bloqueios

Nenhum bloqueio encontrado.

Não copiei APK e não atualizei `version.json`, conforme instrução desta fase.

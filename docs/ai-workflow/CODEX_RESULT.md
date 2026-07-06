Concluído.

Criei os modelos puros em:

- [ScheduleEnums.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleEnums.kt)
- [ScheduleModels.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt)

Também atualizei o relatório obrigatório em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Validação:

- `./gradlew clean assembleDebug`: passou.
- `git diff --check`: limpo.
- `versionCode = 21` e `versionName = "1.13.1"` permanecem inalterados.
- Não toquei em `TeamConfig`, `ShiftDay`, `ShiftType`, `PlantaoShift`, parser, telas, repositórios, mappers ou Gradle.

Observação de worktree: já existiam alterações em `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/`; preservei sem tocar.
o apenas como entrega obrigatória do prompt.
- `TeamConfig` não foi duplicado nem alterado.
- `ShiftDay`, `ShiftType`, `PlantaoShift` e demais arquivos em `domain/model/` não foram alterados.
- O parser (`data/parser/`) não foi alterado.
- Nenhuma tela, dashboard, repositório, mapper Firestore, regra Firestore, Dropbox, OneDrive, Hilt, Room, Retrofit ou WorkManager foi criado/alterado.
- `versionCode` e `versionName` permanecem inalterados em `app/build.gradle.kts`: `versionCode = 21` e `versionName = "1.13.1"`.

## Validação

- `git diff --check`: passou sem saída.
- `./gradlew clean assembleDebug`: passou.

Saída final do build:

```text
> Task :app:compileDebugKotlin
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:83:17 'fun acquireTokenSilentAsync(p0: Array<(out) String!>, p1: String, p2: SilentAuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:104:17 'fun acquireToken(p0: Activity, p1: Array<(out) String!>, p2: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
w: file:///home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt:139:17 'fun signIn(p0: Activity, p1: String?, p2: Array<(out) String!>, p3: AuthenticationCallback): Unit' is deprecated. Deprecated in Java.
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

BUILD SUCCESSFUL in 20s
40 actionable tasks: 40 executed
Configuration cache entry reused.
```

## Dúvidas ou bloqueios

- Nenhum bloqueio.
- Não identifiquei incompatibilidade entre os campos solicitados e os modelos existentes.
- Observação: `OnCallPeriod` foi criado exatamente com os campos do prompt. A spec 21 cita `sourceType` em `oncall_periods`, mas o modelo solicitado para esta fase não inclui esse campo; mantive o contrato explícito da FASE 7b.

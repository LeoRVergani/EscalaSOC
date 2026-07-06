Concluído.

Alterei apenas os dois `scaleName` em [DemoAccounts.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/demo/DemoAccounts.kt:12):

- `REQUESTER.scaleName = "testesoc.a"`
- `TARGET.scaleName = "testesoc.b"`
- e-mails preservados exatamente como estavam.

Também li `DemoScaleWorkbookGenerator.kt`, `DemoScaleLoader.kt` e `DemoPlantaoData.kt`; não havia literais duplicados `teste.soc1`/`teste.soc2`, então nenhum deles precisou de ajuste.

Registrei a entrega em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md:1), incluindo a saída final do build.

Verificação: `./gradlew clean assembleDebug` passou com sucesso:

```text
BUILD SUCCESSFUL in 37s
40 actionable tasks: 40 executed
```

Não fiz commit. Observação: o Git mostra `app/src/main/java/br/com/leorvergani/escalasoc/data/demo/` como diretório não rastreado; o arquivo editado está dentro dele.

> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 37s
40 actionable tasks: 40 executed
Configuration cache entry stored.
```

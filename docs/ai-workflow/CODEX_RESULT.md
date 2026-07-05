FASE 3b implementada e registrada em [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md).

Arquivos criados:
- [ShiftSwapRepository.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapRepository.kt)
- [FirestoreShiftSwapRepository.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/swap/FirestoreShiftSwapRepository.kt)
- [ShiftSwapFirestoreMapper.kt](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapFirestoreMapper.kt)

Arquivos alterados:
- [gradle/libs.versions.toml](/home/lvergani/AndroidStudioProjects/EscalaSOC/gradle/libs.versions.toml)
- [build.gradle.kts](/home/lvergani/AndroidStudioProjects/EscalaSOC/build.gradle.kts)
- [app/build.gradle.kts](/home/lvergani/AndroidStudioProjects/EscalaSOC/app/build.gradle.kts)
- [CODEX_RESULT.md](/home/lvergani/AndroidStudioProjects/EscalaSOC/docs/ai-workflow/CODEX_RESULT.md)

Build executado: `./gradlew clean assembleDebug` passou com `BUILD SUCCESSFUL in 2m 44s`.

Versão atualizada: `versionCode 16`, `versionName "1.10.0"`. `ShiftSwapModels.kt` não foi editado. O plugin `google-services` foi aplicado condicionalmente. Não implementei UI, Cloud Functions, FCM, regras Firestore, Auth/Analytics, nem toquei no `google-services.json`.

Observação: `docs/ai-workflow/NEXT_CODEX_PROMPT.md` e `referencias/claude/escala-soc/build/` continuam não rastreados e fora do escopo; não mexi neles.
# Implementacao

- `ShiftSwapRepository` define operacoes `suspend fun` com retorno `Result<T>` para criar, aceitar, recusar, aprovar, rejeitar, cancelar e listar solicitacoes.
- `FirestoreShiftSwapRepository` usa `FirebaseFirestore.getInstance()` e a colecao `shift_swap_requests`.
- As mudancas de status rodam em transacao Firestore, leem o documento atual, validam `current.status.canTransitionTo(nextStatus)` e so entao gravam a nova versao.
- Conversao de `Task` para suspensao foi feita com `suspendCancellableCoroutine`, sem adicionar `kotlinx-coroutines-play-services`.
- Operacoes de Firestore foram encapsuladas em `Dispatchers.IO`.
- `ShiftSwapFirestoreMapper` achata/desachata os campos flat especificados, converte `Instant` <-> `Timestamp`, `LocalDate`/`LocalTime` <-> strings ISO-8601, e ignora documentos invalidos/desconhecidos retornando `null` no mapper de leitura.

## Build

Comando executado:

```bash
./gradlew clean assembleDebug
```

Resultado: passou.

Saida final:

```text
> Task :app:dexBuilderDebug
> Task :app:mergeProjectDexDebug
> Task :app:packageDebug
> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 2m 44s
40 actionable tasks: 40 executed
```

Observacao: durante o build apareceram apenas avisos de deprecacao ja conhecidos em `MicrosoftAuthManager.kt` e `Icons.Filled.Help`, nao relacionados a esta fase.

## Consumo pela FASE 4/UI

A futura UI de solicitacoes deve instanciar `FirestoreShiftSwapRepository()` e chamar a interface `ShiftSwapRepository`: criar pedido com status `PENDENTE_TECNICO_DESTINO`, listar enviados por `requester.email`, listar recebidos por `target.email`, aceitar/recusar/cancelar por `id` e listar `AGUARDANDO_COORDENADOR` para a futura area de coordenador.

## Duvidas/Bloqueios

- Nenhum bloqueio de build.
- As regras de seguranca do Firestore configuradas no console (modo teste vs. producao) podem impedir leitura/escrita em runtime. Esta fase nao criou nem ajustou `firestore.rules`, conforme escopo.

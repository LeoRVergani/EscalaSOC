# Release e Versionamento

## Estado atual observado

No código atual desta etapa:

- `versionCode = 4`
- `versionName = "1.2.0"`

Esta etapa é somente documentação/spec, portanto não altera versão.

## Regra de versão

### PATCH

Correção pequena.

Exemplo:

`1.1.0 -> 1.1.1`

### MINOR

Melhoria ou função nova sem quebra grande de fluxo.

Exemplo:

`1.1.0 -> 1.2.0`

### MAJOR

Mudança grande ou quebra de fluxo.

Exemplo:

`1.1.0 -> 2.0.0`

## Regra obrigatória de versionCode

`versionCode` sempre aumenta +1 a cada APK publicado.

Não publicar APK novo com `versionCode` igual ou menor que o anterior.

## Quando atualizar versão

Em toda alteração de código solicitada futuramente que resulte em APK:

1. Atualizar `app/build.gradle.kts`.
2. Rodar `./gradlew clean assembleDebug`.
3. Copiar APK para:

`/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`

4. Criar/atualizar:

`/home/lvergani/Downloads/dropbox_update_scripts/version.json`

## Quando não atualizar versão

Não atualizar `versionCode` nem `versionName` quando:

- a mudança for apenas documentação/spec;
- não houver alteração funcional;
- não houver APK novo;
- o usuário pedir explicitamente para não gerar APK.

## Modelo version.json

Modelo oficial solicitado:

```json
{
  "versionCode": X,
  "versionName": "X.Y.Z",
  "apkUrl": "https://www.dropbox.com/scl/fi/sgoi2ykk9m1c4ebw0ggwo/EscalaSOC-latest.apk?rlkey=jyhffmy7ir4stmhd04xkho83n&st=2sy7gzs6&dl=1",
  "releaseNotes": "Resumo da alteração."
}
```

## Compatibilidade com o código atual

O `AppUpdateManager` atual lê `changelog`, não `releaseNotes`. Para releases reais, enquanto o app não for ajustado, recomenda-se publicar também:

```json
{
  "versionCode": X,
  "versionName": "X.Y.Z",
  "apkUrl": "https://www.dropbox.com/scl/fi/sgoi2ykk9m1c4ebw0ggwo/EscalaSOC-latest.apk?rlkey=jyhffmy7ir4stmhd04xkho83n&st=2sy7gzs6&dl=1",
  "releaseNotes": "Resumo da alteração.",
  "changelog": "Resumo da alteração."
}
```

## Checklist de release futuro

- [ ] Confirmar tipo de versão: PATCH, MINOR ou MAJOR.
- [ ] Atualizar `versionCode` +1.
- [ ] Atualizar `versionName`.
- [ ] Rodar `./gradlew clean assembleDebug`.
- [ ] Confirmar APK gerado em `app/build/outputs/apk/debug/`.
- [ ] Copiar APK como `EscalaSOC-latest.apk`.
- [ ] Atualizar `version.json`.
- [ ] Conferir link público do APK.
- [ ] Conferir link público do `version.json`.
- [ ] Testar atualização pelo app.

# Atualização do App

## Objetivo

O app verifica atualização fora da Play Store usando `version.json` publicado no Dropbox. Quando o `versionCode` remoto é maior que o `BuildConfig.VERSION_CODE`, o app baixa o APK e abre o instalador Android.

## APK publicado

Nome oficial:

`EscalaSOC-latest.apk`

## Manifest de atualização

Nome oficial:

`version.json`

## Links públicos atuais

### APK

https://www.dropbox.com/scl/fi/sgoi2ykk9m1c4ebw0ggwo/EscalaSOC-latest.apk?rlkey=jyhffmy7ir4stmhd04xkho83n&st=2sy7gzs6&dl=1

### version.json

https://www.dropbox.com/scl/fi/36m3c87z17vr7ookglthh/version.json?rlkey=2ouklj4ns7gu2mwy0e64jftfi&st=zl1qcfxg&dl=1

## Pasta local dos scripts

Pasta local esperada:

`/home/lvergani/Downloads/dropbox_update_scripts`

## Arquivos esperados na pasta local

- `EscalaSOC-latest.apk`
- `version.json`

## Comportamento atual do app

O `AppUpdateManager` atual:

- baixa `version.json`;
- lê `versionCode`;
- lê `versionName`;
- lê `apkUrl`;
- lê `changelog` quando existir;
- compara `versionCode` remoto com `BuildConfig.VERSION_CODE`;
- se houver versão nova, baixa o APK;
- se Android exigir permissão de fontes desconhecidas, abre a tela de permissão;
- abre o instalador via `FileProvider`.

## Compatibilidade de release notes

A regra de release em `09-RELEASE-E-VERSIONAMENTO.md` usa o campo `releaseNotes` no modelo de `version.json`.

O código atual lê `changelog`. Até o app ser ajustado em uma mudança futura, recomenda-se incluir os dois campos com o mesmo texto ao publicar um release real:

```json
{
  "versionCode": 5,
  "versionName": "1.2.1",
  "apkUrl": "https://www.dropbox.com/scl/fi/sgoi2ykk9m1c4ebw0ggwo/EscalaSOC-latest.apk?rlkey=jyhffmy7ir4stmhd04xkho83n&st=2sy7gzs6&dl=1",
  "releaseNotes": "Resumo da alteração.",
  "changelog": "Resumo da alteração."
}
```

## Cuidados

- Não alterar `versionCode`/`versionName` sem mudança de código que gere APK.
- Não gerar APK em mudanças apenas de documentação/spec.
- Não trocar links públicos sem pedido explícito.
- Não quebrar o download de `version.json`.
- Não quebrar o fallback de APK.

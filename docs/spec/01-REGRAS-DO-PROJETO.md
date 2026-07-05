# Regras do Projeto

## Regras obrigatórias

- Toda mudança deve ser cirúrgica e limitada ao pedido.
- Não redesenhar telas inteiras sem pedido explícito.
- Não mexer no parser sem necessidade real.
- Não mexer em Dropbox, OneDrive ou atualização do app sem pedido explícito.
- Não alterar horários oficiais dos turnos.
- Não salvar senha.
- Não usar App Secret dentro do Android.
- Não logar tokens, authorization codes, refresh tokens ou access tokens.
- Não quebrar importação manual pelo seletor Android.
- Não quebrar o botão "Procurar escalas".
- Não quebrar atualização via `version.json`.
- Não usar Hilt, Room, Retrofit ou WorkManager sem aprovação explícita.
- Manter nomes de arquivos originais, especialmente os arquivos de escala e publicação.
- Listar arquivos alterados ao final de cada entrega.
- Sempre rodar `./gradlew clean assembleDebug` quando houver alteração de código.

## Regras de documentação/spec

- Alteração apenas em `docs/spec/` não exige build, APK ou mudança de versão.
- Alteração apenas de documentação não deve atualizar `versionCode` nem `versionName`.
- Alteração apenas de documentação não deve gerar APK.
- A spec deve refletir o app existente antes de propor mudanças.

## Áreas sensíveis

### Parser

O parser define o contrato entre a planilha `.xls` e o modelo interno de escala. Qualquer mudança nele pode afetar Hoje, Escala, Alertas, Perfil, notificações, importação manual, Dropbox e fluxo ADM.

### Dropbox

Dropbox é usado para:

- baixar a escala publicada para usuários comuns;
- publicar a escala pelo ADM;
- hospedar `version.json`;
- hospedar `EscalaSOC-latest.apk`.

Não alterar URLs, caminhos, OAuth ou publicação sem pedido direto.

### OneDrive/Microsoft Graph

OneDrive/Graph é usado no fluxo ADM. Não alterar escopos, busca de pasta, link compartilhado ou validação de e-mail sem pedido direto.

### Atualização do app

O fluxo de atualização compara `versionCode` remoto com `BuildConfig.VERSION_CODE`, baixa o APK e abre o instalador Android. Não alterar esse fluxo sem pedido direto.

## Versionamento

- Só atualizar `app/build.gradle.kts` quando houver alteração funcional/de código que gere novo APK.
- `versionCode` sempre aumenta em +1 a cada APK publicado.
- `versionName` segue SemVer conforme `09-RELEASE-E-VERSIONAMENTO.md`.

## Entrega esperada em mudanças futuras

Ao final de qualquer tarefa futura, informar:

- arquivos alterados;
- se houve alteração de código;
- se `versionCode/versionName` foram alterados;
- se o build foi executado;
- se APK e `version.json` foram gerados/publicados ou apenas preparados.

# OneDrive, Dropbox e Fluxo ADM

## Visão geral

O fluxo ADM serve para transformar a escala oficial mensal do OneDrive em uma escala publicada no Dropbox para uso dos usuários comuns.

Esse fluxo é sensível. Não alterar autenticação, caminhos, nomes, escopos, publicação ou parser sem pedido explícito.

## OneDrive ADM

### Conta ADM autorizada

O modo ADM exige login Microsoft/MSAL e validação do e-mail contra `AdminConfig.ALLOWED_ADMIN_EMAILS`.

No código atual, a lista fica em:

`app/src/main/java/br/com/leorvergani/escalasoc/data/admin/AdminConfig.kt`

### Pasta

Pasta esperada:

`Escala`

### Link compartilhado

Há link compartilhado configurado em `AdminConfig.ONEDRIVE_SCALE_FOLDER_SHARED_URL`.

O fluxo tenta buscar por path e, se necessário, por link compartilhado convertido para Graph Share ID.

### Busca por mês atual

O app calcula o mês atual com base em `LocalDate.now()`, procura arquivos `.xls` com nome:

`Escala-SOC-Controle-{Mês}.xls`

### Verificação de mês anterior

Além do mês atual, o app verifica o mês anterior e registra se foi encontrado.

### Validação com parser

O arquivo encontrado é baixado, validado pelo `ScaleWorkbookParser` e só segue para publicação se:

- não houver erros de parser;
- houver dias processados.

### Preparação do arquivo final

Quando a validação passa, o app salva/importa a escala e prepara:

`Escala-SOC-Controle-Atual.xls`

Esse arquivo fica preparado no cache para publicação Dropbox ADM.

## Dropbox ADM

### App Key

O Android usa `DROPBOX_APP_KEY` em `AdminConfig`.

### Sem App Secret no Android

Nunca incluir App Secret no app Android. O fluxo atual usa OAuth/PKCE justamente para evitar segredo embarcado.

### OAuth/PKCE

O fluxo Dropbox ADM usa:

- authorization code;
- code verifier;
- code challenge S256;
- redirect URI `br.com.leorvergani.escalasoc://dropbox-auth`;
- escopos `files.content.read files.content.write`;
- refresh token quando retornado pelo Dropbox.

### Caminho de publicação

Caminho oficial:

`/EscalaSOC/Escala-SOC-Controle-Atual.xls`

### Arquivo final

Nome final:

`Escala-SOC-Controle-Atual.xls`

## Cuidados obrigatórios

- Não deletar o arquivo do Dropbox para não mudar link público.
- Preferir atualização/overwrite mantendo o mesmo caminho público.
- Quando evoluir o fluxo, preferir APIs que permitam conferir metadata/rev.
- Verificar `server_modified`, `size` e `rev` quando possível.
- Não logar tokens.
- Não logar authorization code.
- Não logar refresh token.
- Não adicionar App Secret no Android.

## Estado atual da publicação

O código atual publica usando endpoint Dropbox `files/upload` com `mode = overwrite`, `autorename = false` e o caminho oficial configurado em `AdminConfig.DROPBOX_SCALE_UPLOAD_PATH`.

Qualquer melhoria futura deve preservar o arquivo público final e não quebrar o botão "Procurar escalas" usado pelos usuários comuns.

# Troca de Escala - Testes

## Login

- Abrir app sem login.
- Ver tela de login Microsoft.
- Entrar com conta Microsoft corporativa.
- Confirmar e-mail/UPN identificado.
- Reabrir app e manter sessão.
- Sair e entrar novamente, se a fase implementar saída.
- Testar conta que casa automaticamente com nome da escala.
- Testar conta que não casa com nome da escala.
- Confirmar fallback manual de colaborador.
- Confirmar que técnico comum não acessa ADM.
- Confirmar que técnico comum não acessa Aprovações.

## Solicitação

- Técnico A solicita troca para Técnico B.
- Solicitação grava `requesterEmail` corretamente.
- Solicitação grava `targetEmail` corretamente.
- Status inicial fica `PENDENTE_TECNICO_DESTINO`.
- Técnico B vê pedido recebido.
- Técnico A vê pedido enviado.
- Técnico B aceita.
- Após aceite, status fica `AGUARDANDO_COORDENADOR`.
- Técnico B recusa.
- Após recusa, status fica `RECUSADA_TECNICO_DESTINO`.
- Técnico A cancela antes do aceite.
- Após cancelamento, status fica `CANCELADA_SOLICITANTE`.
- Técnico A não cancela depois que status vira `AGUARDANDO_COORDENADOR`.

## Coordenador

- Usuário sem permissão não vê Aprovações.
- Coordenador vê Aprovações.
- Coordenador vê apenas pedidos em `AGUARDANDO_COORDENADOR`.
- Coordenador aprova.
- Após aprovação, status fica `APROVADA_COORDENADOR`.
- Coordenador rejeita.
- Após rejeição, status fica `RECUSADA_COORDENADOR`.
- App registra `coordinatorEmail`.
- App registra `coordinatorName`, quando disponível.
- App registra `coordinatorRespondedAt`.
- ADM que não está em `ALLOWED_COORDINATOR_EMAILS` não aprova como coordenador.

## Firebase

- Firestore grava status correto.
- Firestore impede edição indevida quando regras estiverem ativas.
- Device token vincula no e-mail correto.
- Push chega quando possível.
- App continua funcionando se push não chegar.
- Usuário vê estado atualizado ao abrir Solicitações manualmente.
- Cloud Functions, quando implementadas, validam transições sensíveis.

## Regressão

- Importação manual continua funcionando.
- "Procurar escalas" continua funcionando.
- OneDrive ADM continua funcionando.
- Dropbox ADM continua funcionando.
- Atualização via `version.json` continua funcionando.
- Clima continua funcionando.
- Notificações atuais continuam funcionando.
- `ScaleSession` continua atualizando as telas atuais corretamente.
- Plantão COSI continua funcionando, se já existir no código atual.
- Bottom navigation continua com Hoje, Escala, Importar, Alertas e Perfil.
- Parser não tem comportamento alterado sem pedido explícito.

## Build e release

Quando houver alteração de código:

- rodar `./gradlew clean assembleDebug`;
- confirmar APK em `app/build/outputs/apk/debug/`;
- copiar APK para `/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`;
- atualizar `/home/lvergani/Downloads/dropbox_update_scripts/version.json`;
- confirmar `versionCode` incrementado;
- confirmar `versionName` conforme SemVer.

Esta etapa atual de documentação não exige build, APK nem mudança de versão.

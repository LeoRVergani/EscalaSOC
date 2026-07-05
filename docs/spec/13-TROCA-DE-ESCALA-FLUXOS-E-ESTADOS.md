# Troca de Escala - Fluxos e Estados

## Fluxo 1 - Login

1. Usuário abre o app.
2. Se já existe conta Microsoft ativa, o app entra direto.
3. Se não existe conta ativa, o app mostra tela de login.
4. Usuário toca em "Entrar com conta corporativa".
5. App chama o fluxo Microsoft usando `MicrosoftAuthManager`.
6. Após o login, o app mantém a sessão Microsoft conforme o mecanismo já usado pelo MSAL.
7. App tenta associar o usuário à escala carregada.

Associação com a escala:

- comparar e-mail, `displayName` e nome normalizado;
- ignorar acentos;
- ignorar maiúsculas/minúsculas;
- normalizar espaços extras;
- se encontrar correspondência segura, preencher `ScaleSession.selectedCollaborator`;
- se não encontrar, manter a escolha manual de colaborador.

## Fluxo 2 - Solicitar troca

1. Técnico abre um dia ou turno na tela Escala ou Plantão.
2. Técnico toca em "Solicitar troca".
3. App mostra o turno de origem.
4. Técnico escolhe o colega.
5. Técnico escolhe o turno ou dia do colega, se a UI exigir.
6. App mostra resumo antes de enviar.
7. Técnico confirma.
8. App cria uma solicitação no backend com status `PENDENTE_TECNICO_DESTINO`.
9. Técnico destino recebe aviso/push quando disponível.

Texto de confirmação recomendado:

`Você quer trocar seu turno X com o turno Y de Fulano?`

## Fluxo 3 - Técnico destino responde

1. Técnico destino abre "Solicitações".
2. App lista pedidos recebidos.
3. Técnico destino vê solicitante, datas, horários e turnos.
4. Técnico destino aceita ou recusa.
5. Se recusar, status muda para `RECUSADA_TECNICO_DESTINO`.
6. Se aceitar, status muda para `AGUARDANDO_COORDENADOR`.
7. Coordenador recebe aviso quando disponível.

O técnico destino só pode responder pedidos destinados ao próprio e-mail Microsoft.

## Fluxo 4 - Aprovador responde

1. Aprovador abre "Aprovações".
2. App lista solicitações em `AGUARDANDO_COORDENADOR`.
3. Aprovador confere os dois técnicos, datas, horários e turnos.
4. Aprovador aprova ou rejeita.
5. Se aprovar, status muda para `APROVADA_COORDENADOR`.
6. Se rejeitar, status muda para `RECUSADA_COORDENADOR`.
7. Técnicos envolvidos são avisados quando possível.

Somente aprovador pode ver e executar esse fluxo.

Um aprovador só vê e só pode agir sobre solicitações do(s) time(s) em que seu e-mail está em `approverEmails` (ver `docs/spec/19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md`).

## Fluxo 5 - Cancelamento

O solicitante pode cancelar enquanto o status for `PENDENTE_TECNICO_DESTINO`.

Após aceite do técnico destino, o cancelamento deve ser bloqueado na primeira versão ou tratado por regra futura. Isso evita conflito quando o pedido já foi encaminhado para decisão do coordenador.

## Transições válidas

Transições principais:

- `RASCUNHO_LOCAL` -> `PENDENTE_TECNICO_DESTINO`
- `PENDENTE_TECNICO_DESTINO` -> `RECUSADA_TECNICO_DESTINO`
- `PENDENTE_TECNICO_DESTINO` -> `AGUARDANDO_COORDENADOR`
- `PENDENTE_TECNICO_DESTINO` -> `CANCELADA_SOLICITANTE`
- `AGUARDANDO_COORDENADOR` -> `APROVADA_COORDENADOR`
- `AGUARDANDO_COORDENADOR` -> `RECUSADA_COORDENADOR`
- `PENDENTE_TECNICO_DESTINO` -> `EXPIRADA`, opcional futuro
- `AGUARDANDO_COORDENADOR` -> `EXPIRADA`, opcional futuro

Status finais:

- `RECUSADA_TECNICO_DESTINO`
- `APROVADA_COORDENADOR`
- `RECUSADA_COORDENADOR`
- `CANCELADA_SOLICITANTE`
- `EXPIRADA`

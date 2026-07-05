# Troca de Escala - Autenticação e Papéis

> **Atualização (multi-time):** o modelo de "Coordenador/Supervisor" único e global descrito nas seções abaixo foi substituído por aprovadores por time. Ver `docs/spec/19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md` para o modelo atual. Este documento é mantido por contexto histórico; onde houver conflito, `19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md` prevalece.

## Modelo de login

A troca de escala deve reaproveitar o login Microsoft corporativo já existente no projeto, usando `MicrosoftAuthManager` sempre que possível. O objetivo é evitar uma segunda tela de cadastro ou senha dentro do app.

O login Microsoft passa a servir também para usuário comum, não apenas para o fluxo ADM. Mesmo assim, os papéis continuam separados.

## Identidade principal

A identidade principal da troca de escala deve ser o `username`, e-mail ou UPN retornado pela conta Microsoft.

Regras:

- usar e-mail/UPN como identificador estável;
- usar `displayName` apenas para exibição e tentativa de associação com a escala;
- não usar somente o nome escolhido manualmente como identidade de segurança;
- não salvar senha;
- não logar tokens, authorization codes, refresh tokens ou access tokens;
- não incluir App Secret no Android.

## Técnico comum

Técnico comum é qualquer usuário autorizado a entrar com conta Microsoft corporativa permitida pelo projeto.

Permissões:

- usar o app normalmente;
- consultar sua escala;
- solicitar troca;
- aceitar ou recusar troca recebida;
- cancelar solicitação própria enquanto ela ainda estiver pendente do técnico destino.

O técnico comum não pode aprovar troca como coordenador e não pode acessar funções ADM por estar apenas logado.

## Coordenador/Supervisor

O papel de aprovação deve aparecer na UI como coordenador.

O coordenador usa o mesmo login Microsoft, mas só recebe permissões de aprovação se o e-mail estiver em:

`AdminConfig.ALLOWED_COORDINATOR_EMAILS`

Essa lista pode controlar a visibilidade no app Android, mas decisões sensíveis de aprovação devem ser validadas também no backend quando houver Cloud Functions ou regras server-side equivalentes.

Permissões:

- visualizar solicitações em `AGUARDANDO_COORDENADOR`;
- aprovar troca;
- rejeitar troca;
- registrar observação ou motivo quando a UI oferecer esse campo.

O papel de coordenador não deve ser confundido com ADM. A lista de coordenadores é diferente da lista de administradores.

## ADM

ADM é o papel já existente no projeto.

O ADM usa:

`AdminConfig.ALLOWED_ADMIN_EMAILS`

Responsabilidades atuais:

- fluxo OneDrive ADM;
- preparação da escala oficial;
- conexão Dropbox ADM;
- publicação da escala;
- atualização do app quando aplicável.

O fluxo ADM deve ser preservado. A mudança de troca de escala não deve misturar permissões ADM com permissões de coordenador.

## Separação obrigatória de papéis

`ALLOWED_ADMIN_EMAILS` e `ALLOWED_COORDINATOR_EMAILS` devem ser listas diferentes.

A mesma pessoa pode estar nas duas listas, mas isso significa que ela possui dois papéis independentes. A UI e as validações devem tratar cada permissão separadamente.

Nenhuma implementação deve tratar ADM como coordenador automaticamente. Se um ADM também aprovar trocas, o e-mail dele precisa estar explicitamente na lista de coordenadores.

Exemplo:

- estar em `ALLOWED_ADMIN_EMAILS` libera administração da publicação da escala;
- estar em `ALLOWED_COORDINATOR_EMAILS` libera aprovações de troca;
- estar nas duas listas libera as duas áreas;
- estar em nenhuma lista mantém o usuário como técnico comum.

## Associação com nome da escala

O app deve tentar associar a conta Microsoft ao colaborador da escala local.

Entradas possíveis:

- e-mail/UPN;
- `displayName`;
- nome normalizado;
- nomes disponíveis na escala processada.

Comparação recomendada:

- ignorar acentos;
- ignorar maiúsculas/minúsculas;
- normalizar espaços extras;
- evitar associação automática quando houver ambiguidade.

Se o nome Microsoft não bater com a escala, o app deve manter o fallback manual atual de seleção de colaborador. `ScaleSession.selectedCollaborator` ainda pode existir como associação com o nome da escala, mas não deve substituir a identidade Microsoft para operações de troca.

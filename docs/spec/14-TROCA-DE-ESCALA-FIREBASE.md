# Troca de Escala - Firebase

> **Atualização (multi-time):** além da coleção `shift_swap_requests` descrita abaixo, agora existe também a coleção `teams` (times e seus aprovadores). Ver `docs/spec/19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md`.

## Arquitetura proposta

A comunicação entre aparelhos precisa de backend centralizado. Banco local, `localStorage` ou estado em memória não resolvem o problema, porque o técnico destino e o coordenador usam outros dispositivos.

Componentes previstos:

- Firebase Authentication, se já existir bootstrap anônimo ou se for criado vínculo futuro;
- Firestore para armazenar solicitações;
- Firebase Cloud Messaging para push;
- Cloud Functions para notificações e mudanças de status sensíveis.

## Identidade funcional

Mesmo que a primeira versão use Firebase Authentication anônimo para liberar acesso técnico ao Firestore, a identidade funcional da troca deve ser o e-mail/UPN Microsoft.

Isso permite entregar a funcionalidade sem bloquear tudo em uma integração mais complexa, mas mantém a regra de negócio baseada na conta corporativa logada.

Importante: login anônimo do Firebase com e-mail Microsoft informado pelo cliente não é uma garantia forte de identidade por si só. Para aprovação de coordenador e transições sensíveis, a implementação deve evoluir para validação em backend, Cloud Functions ou vínculo verificável com a autenticação Microsoft.

## Coleções sugeridas

### `shift_swap_requests`

Coleção principal das solicitações de troca.

Cada documento representa uma `ShiftSwapRequest`, com solicitante, destinatário, turnos envolvidos, status e timestamps.

### `users_private` ou `user_devices`

Coleção opcional para dados privados de usuário ou vínculo de dispositivos.

Deve ser usada apenas se houver necessidade clara de guardar preferências, vínculos de token ou metadados do usuário logado.

### `device_tokens`

Coleção sugerida para tokens FCM, se já existir no código ou for criada em fase própria.

Cada token deve ficar vinculado ao e-mail Microsoft logado. Quando o usuário sair da conta, o app deve evitar manter token antigo associado de forma incorreta.

## Regras de acesso

Regras obrigatórias:

- técnico solicitante pode criar solicitação em nome próprio;
- técnico destino pode aceitar ou recusar apenas solicitação destinada ao próprio e-mail;
- solicitante pode cancelar apenas solicitação própria e apenas enquanto estiver em `PENDENTE_TECNICO_DESTINO`;
- coordenador pode aprovar ou rejeitar apenas se o e-mail estiver autorizado;
- usuário comum não pode aprovar como coordenador;
- usuário não pode editar arbitrariamente campos sensíveis;
- device token deve ficar vinculado ao e-mail logado;
- tokens e dados sensíveis não devem ser expostos em logs.

As regras do Firestore não devem depender apenas de listas embarcadas no Android, como `AdminConfig.ALLOWED_COORDINATOR_EMAILS`, para autorizar operações críticas. A lista local pode esconder ou mostrar UI, mas a autorização final deve ser validada em backend quando a fase incluir Cloud Functions ou configuração server-side.

## Cloud Functions

Quando possível, Cloud Functions devem centralizar ações sensíveis:

- validar transições de status;
- registrar timestamps de resposta;
- notificar técnico destino;
- notificar coordenadores;
- notificar técnicos após decisão final;
- impedir que o app cliente force um status inválido.

O app Android pode solicitar uma ação, mas a função deve ser a autoridade para mudanças críticas quando isso for viável.

Para a fase de coordenador, a Cloud Function deve preferencialmente validar se o e-mail está autorizado antes de mudar status para `APROVADA_COORDENADOR` ou `RECUSADA_COORDENADOR`.

## Push

FCM deve ser usado como aviso, não como fonte de verdade.

O app deve funcionar mesmo se:

- push atrasar;
- push falhar;
- usuário estiver offline;
- usuário abrir manualmente a tela de solicitações.

Ao abrir a tela, o app deve consultar o backend e exibir o estado atual.

## Limite da primeira versão

Não tentar resolver toda a autenticação Firebase de forma perfeita se isso travar a entrega. O projeto pode manter `FirebaseAuthBootstrap` anônimo inicialmente, desde que:

- a identidade funcional continue sendo e-mail Microsoft;
- regras e funções sejam planejadas para endurecimento posterior;
- nenhuma senha ou segredo seja salvo no app;
- o app não dependa apenas de nome manual para aprovar operações.

# Troca de Escala - Modelo de Dados

## Entidade principal

A entidade principal do recurso é `ShiftSwapRequest`.

Ela representa uma solicitação de troca entre dois técnicos, com dados mínimos do solicitante, do destinatário, dos turnos envolvidos, estado atual e histórico básico de resposta.

## Campos sugeridos

- `id`: identificador único da solicitação.
- `requesterEmail`: e-mail/UPN do técnico solicitante.
- `requesterName`: nome de exibição do solicitante.
- `requesterScaleName`: nome do solicitante como aparece na escala, quando associado.
- `targetEmail`: e-mail/UPN do técnico destinatário.
- `targetName`: nome de exibição do destinatário.
- `targetScaleName`: nome do destinatário como aparece na escala, quando associado.
- `requesterShiftDate`: data do turno do solicitante.
- `requesterShiftType`: tipo técnico do turno do solicitante.
- `requesterShiftLabel`: texto amigável do turno do solicitante.
- `requesterShiftStart`: horário de início do turno do solicitante.
- `requesterShiftEnd`: horário de fim do turno do solicitante.
- `targetShiftDate`: data do turno do destinatário.
- `targetShiftType`: tipo técnico do turno do destinatário.
- `targetShiftLabel`: texto amigável do turno do destinatário.
- `targetShiftStart`: horário de início do turno do destinatário.
- `targetShiftEnd`: horário de fim do turno do destinatário.
- `status`: status oficial da solicitação.
- `createdAt`: data/hora de criação.
- `updatedAt`: data/hora da última alteração.
- `targetRespondedAt`: data/hora da resposta do técnico destino.
- `coordinatorRespondedAt`: data/hora da resposta do coordenador.
- `coordinatorEmail`: e-mail/UPN do coordenador que respondeu.
- `coordinatorName`: nome de exibição do coordenador que respondeu.
- `rejectReason`: motivo de rejeição, quando existir.
- `notes`: observações livres, quando existirem.
- `sourceScalePeriod`: período da escala local usada como referência.
- `sourceScaleVersionOrImportDate`: versão, nome do arquivo ou data de importação da escala usada como referência.
- `teamId`: identificador do time ao qual a solicitação pertence (ex.: `"soc"`, `"noc"`). Ver `docs/spec/19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md`.
- `teamName`: nome de exibição do time no momento da criação da solicitação.

## Status oficiais

Status permitidos:

- `RASCUNHO_LOCAL`: opcional, somente se a UI precisar montar um pedido antes de enviar.
- `PENDENTE_TECNICO_DESTINO`: pedido enviado e aguardando resposta do técnico destinatário.
- `RECUSADA_TECNICO_DESTINO`: técnico destinatário recusou.
- `AGUARDANDO_COORDENADOR`: os dois técnicos concordaram e a decisão está com o coordenador.
- `APROVADA_COORDENADOR`: coordenador aprovou.
- `RECUSADA_COORDENADOR`: coordenador rejeitou.
- `CANCELADA_SOLICITANTE`: solicitante cancelou antes do aceite do técnico destino.
- `EXPIRADA`: opcional futuro para pedidos antigos sem resposta.

## Terminologia

Usar o termo coordenador na UI.

Evitar "supervisor" nos textos visíveis se a decisão do projeto for coordenador. Se já existirem campos internos antigos com `supervisor`, a implementação deve planejar compatibilidade ou migração sem quebrar dados existentes.

## Relação com a escala local

O turno continua vindo da escala local processada pelo parser. O Firestore guarda uma cópia resumida dos turnos para histórico, auditoria e leitura por outros aparelhos.

Essa cópia resumida não substitui a planilha. Ela serve apenas para manter o significado do pedido mesmo que a escala local seja reimportada depois.

## Identificadores

O identificador funcional dos usuários deve ser o e-mail/UPN Microsoft normalizado.

O nome da escala deve ser armazenado separadamente, porque ele representa o vínculo com a planilha e pode variar por acento, abreviação ou formato.

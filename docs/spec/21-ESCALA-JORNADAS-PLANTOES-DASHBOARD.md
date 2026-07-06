# Escala: Jornadas, Plantões e Dashboard

> Este documento é **spec-only**, complementar a `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md`. Nenhuma fase aqui descrita autoriza mudança de código, remoção de fluxo existente ou publicação de build.

## 1. Visão geral

O projeto deve evoluir de:

**planilha + app mobile**

para:

**Firebase estruturado + app mobile + dashboard web.**

A planilha não deve sumir. Ela continua existindo como:

- origem de importação;
- backup;
- histórico;
- fallback.

Esta spec não descreve uma migração — descreve a arquitetura ampla que a migração da spec 20 deve poder crescer até alcançar, sem precisar ser redesenhada no meio do caminho.

## 2. Conceito principal

A spec 20 resolveu bem o caso concreto de hoje (escala 6x1 do SOC). Mas o projeto já sabe que vai precisar de mais tipos de jornada e de mais times com regras próprias — NOC, Segurança da Informação, e outros ainda não definidos. Modelar em cima de "a escala SOC" trava esse crescimento.

Em vez disso, o modelo de dados deve ser construído em torno de conceitos genéricos, independentes de qual time ou qual tipo de jornada está sendo representado:

- **time** — quem é dono da escala (SOC, NOC, Segurança da Informação, ...);
- **membro** — pessoa vinculada a um time;
- **jornada** (`work_pattern`) — o tipo de regime de trabalho de um membro (6x1, administrativa, plantão, híbrida, customizada);
- **turno** (`shift_definition`) — um bloco de horário nomeado, usado por jornadas do tipo turno (Madrugada, Manhã, Tarde, Noite, ou equivalentes de outro time);
- **atribuição** (`schedule_assignment`) — o que uma pessoa faz num dia específico (turno, dia administrativo, folga, férias, ausência, ...);
- **plantão** (`oncall_assignment`) — um intervalo de data/hora, podendo atravessar dias, sem a granularidade "por dia" das atribuições normais;
- **período publicado** (`schedule_period` / `oncall_period`) — o "release" de uma escala/plantão para um time num intervalo de tempo;
- **arquivo de origem** (`source_file`) — a planilha (ou outra origem) que gerou um período, para backup/auditoria;
- **auditoria** (`audit_log`) — quem mudou o quê, quando.

Qualquer tipo de jornada nova (por exemplo, um time com escala 12x36, ou um time só de plantão sem escala diária) deve caber nesses mesmos oito conceitos, sem exigir uma coleção nova por tipo de time.

## 3. Tipos de jornada (`work_patterns`)

`work_patterns` representa o tipo de regime de trabalho de um membro (ou o padrão default de um time). Tipos mínimos:

- **`SHIFT_6X1`** — escala de turnos 6x1, o caso já coberto pela spec 20 (Madrugada 01:00-07:00, Manhã 07:00-13:00, Tarde 13:00-19:00, Noite 19:00-01:00, folgas, férias, observações, alertas de descanso entre turnos).
- **`BUSINESS_DAYS_FIXED`** — segunda a sexta, horário fixo (exemplo: 08:00-18:00, 2h de almoço, 8h diárias), sem trabalho aos fins de semana.
- **`HYBRID_BUSINESS_DAYS`** — mesma base do `BUSINESS_DAYS_FIXED`, mais `locationMode` (presencial/remoto/híbrido) e regra de quais dias são presenciais/remotos.
- **`ON_CALL_ONLY`** — para pessoas que não entram na escala diária normal, só em plantões (ex.: analistas de Segurança da Informação que fazem plantão mas não têm turno fixo).
- **`CUSTOM`** — reservado para exceções futuras que não caibam nos tipos acima, sem forçar um tipo errado só para não criar um novo.

Uma pessoa pode ter mais de uma dimensão simultânea — por exemplo, um analista de Segurança da Informação pode ter `work_pattern` do tipo `HYBRID_BUSINESS_DAYS` como jornada principal e ainda entrar em `oncall_assignments` fora do seu expediente normal. Por isso jornada e plantão são modelados como conceitos separados (seção 2), não como variações de um mesmo tipo.

## 4. Modelo Firestore sugerido

Mesmo padrão arquitetural já usado em `data/team/` e `data/swap/`: repositório em Kotlin puro (`suspend fun ...: Result<T>`), mapper isolado, sem Room/DataStore. As coleções abaixo generalizam (não substituem) as equivalentes já descritas na spec 20 para o caso SOC — ver seção 5 sobre como as duas specs se relacionam.

### `teams`

Já existe (`TeamConfig`, `data/team/TeamModels.kt`). Reaproveitado sem mudança de forma:

```
teamId, teamName, active, approverEmails, adminEmails, plantaoLabel, createdAt, updatedAt
```

`plantaoLabel` é o que já permite cada time ter seu próprio nome de plantão sem hardcode — é o mecanismo que sustenta a regra "usar 'Plantão' na UI, não 'Plantão COSI'" (seção 7).

### `members`

```
memberId, teamId, displayName, scaleName, email, active, roles, defaultWorkPatternId, createdAt, updatedAt
```

`scaleName` existe separado de `displayName` porque a planilha usa nomes livres (às vezes abreviados/informais) que não batem 1:1 com o nome de exibição nem com o e-mail — é o campo que a spec 20 já identificou como ponto em aberto de reconciliação de identidade. `defaultWorkPatternId` aponta para o `work_pattern` padrão do membro, usado quando uma atribuição não especifica um pattern próprio.

### `work_patterns`

```
patternId, teamId, name, type       // type: SHIFT_6X1 | BUSINESS_DAYS_FIXED | HYBRID_BUSINESS_DAYS | ON_CALL_ONLY | CUSTOM
active
```

Campos condicionais por `type`:

- **`SHIFT_6X1`**: `cycleType: "6x1"`, `allowedShiftIds` (lista de `shift_definitions` válidos para esse pattern), `restRules` (regra de descanso mínimo entre turnos, para os alertas já existentes na spec 20).
- **`BUSINESS_DAYS_FIXED`**: `weekdays` (ex.: `MON-FRI`), `startTime`, `endTime`, `breakStart`, `breakEnd`, `dailyHours`.
- **`HYBRID_BUSINESS_DAYS`**: todos os campos de `BUSINESS_DAYS_FIXED`, mais `locationMode` (`REMOTE` / `PRESENTIAL` / `HYBRID`) e a regra de quais dias são presenciais/remotos.
- **`ON_CALL_ONLY`** e **`CUSTOM`**: sem campos de horário fixo — a jornada real desses membros vive inteiramente em `oncall_assignments`.

### `shift_definitions`

```
shiftId, teamId, name, shortLabel, startTime, endTime, crossesMidnight, colorKey, active
```

Cada time define seus próprios turnos — o SOC usa Madrugada/Manhã/Tarde/Noite (01:00-07:00 / 07:00-13:00 / 13:00-19:00 / 19:00-01:00), mas NOC ou outro time podem ter nomes e horários diferentes sem exigir mudança de schema. `shift_definitions` é referenciado por `work_patterns.allowedShiftIds` e por `schedule_assignments` do tipo `WORK_SHIFT`.

### `schedule_periods`

```
periodId, teamId, name, startDate, endDate, sourceType, sourceFileId, active, publishedAt, publishedBy, createdAt, updatedAt
```

Equivalente ao `scale_periods` da spec 20, generalizado para qualquer tipo de jornada, não só turno.

### `schedule_assignments`

Documento por pessoa/data (nunca um documento mensal gigante — mesma preocupação de granularidade já registrada na spec 20 para `scale_days`):

```
assignmentId, teamId, periodId, memberId, memberEmail, scaleName, date, assignmentType
```

`assignmentType`: `WORK_SHIFT` | `BUSINESS_DAY` | `ON_CALL` | `OFF` | `VACATION` | `ABSENCE` | `HOLIDAY` | `NOTE_ONLY`.

Campos condicionais por `assignmentType`:

- **`WORK_SHIFT`**: `shiftId`, `shiftName`, `startDateTime`, `endDateTime`.
- **`BUSINESS_DAY`**: `startDateTime`, `endDateTime`, `breakStartDateTime`, `breakEndDateTime`, `locationMode`, `dailyHours`.
- **`ON_CALL`**: aponta para um documento em `oncall_assignments` (por `oncallId`) em vez de duplicar o intervalo aqui — evita ter a mesma informação de plantão em dois lugares quando o plantão também precisa aparecer isolado no calendário de plantões.
- **`OFF` / `VACATION` / `ABSENCE`**: `reason`, `note`.
- **`HOLIDAY` / `NOTE_ONLY`**: só `note`, sem horário.

### `oncall_periods` / `oncall_assignments`

Plantão é modelado à parte de `schedule_assignments` porque sua granularidade é por **intervalo**, não por dia — pode começar 08:00 de um dia e terminar 18:00 do mesmo dia, ou atravessar a virada (ex.: 20:00 de um dia até 08:00 do dia seguinte), e cada time pode ter plantão com nome e regra própria.

```
oncall_periods:
  periodId, teamId, name, startDate, endDate, sourceType, sourceFileId, active, publishedAt, publishedBy

oncall_assignments:
  oncallId, teamId, periodId, memberId, memberEmail, scaleName, startDateTime, endDateTime, label, sourceFileId, active, notes
```

`label` é o texto exibido na UI — deve ser genérico ("Plantão", ou o valor de `teams.plantaoLabel`), nunca hardcoded como "Plantão COSI". Times diferentes (SOC, NOC, Segurança da Informação) podem ter documentos em `oncall_periods`/`oncall_assignments` totalmente independentes, cada um com seu próprio `label`.

### `source_files`

```
sourceFileId, teamId, fileName, fileType, storagePath, importedAt, importedBy, parserVersion, checksum, status, errors
```

Generaliza o `source_files` da spec 20 para cobrir tanto arquivos de escala quanto de plantão (`fileType` distingue). `parserVersion` é novo em relação à spec 20 — registra qual versão do parser gerou aquele resultado, útil quando o parser evoluir para suportar mais formatos.

### `import_jobs`

```
jobId, teamId, sourceFileId, importType, startedAt, finishedAt, status, warnings, errors, createdAssignmentsCount
```

`importType`: `SCALE` | `ON_CALL` | `MEMBERS`. Cada execução do importador (seção 7) gera um `import_job`, permitindo o dashboard futuro (seção 6) mostrar histórico de importações e não só o resultado final.

### `swap_requests`

Já existe como `shift_swap_requests` (`data/swap/`). Os campos usados hoje (`teamId`, `teamName`, requester/target, turnos envolvidos, status, timestamps, aprovador/coordenador) continuam válidos e compatíveis com este modelo mais amplo — nenhuma mudança de schema é proposta aqui, só o registro de que a troca de escala já é, na prática, parte deste modelo maior (uma atribuição pode ser trocada entre dois membros do mesmo time).

### `audit_logs`

```
action, entityType, entityId, teamId, actorEmail, actorName, before, after, createdAt
```

Cobre qualquer mutação feita pelo dashboard futuro (publicar escala, editar atribuição, cadastrar membro, aprovar troca) — é o que sustenta a tela de "Auditoria/histórico" da seção 6.

## 5. Relação com a spec 20

- A spec 20 (`docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md`) trata a migração inicial e concreta: pegar a escala 6x1 do SOC, que já existe hoje via planilha, e colocá-la em Firestore.
- Esta spec (21) trata a arquitetura ampla e futura: outros tipos de jornada, outros times, plantão desacoplado do "Plantão COSI", e o dashboard.
- A implementação **começa pela spec 20** — não se bloqueia esperando a 21 ficar pronta. Mas os modelos da spec 20 (`scale_periods`, `scale_days`, `scale_members`) devem ser entendidos como um caso particular do modelo desta spec (`schedule_periods`/`schedule_assignments`/`members` com `work_pattern` do tipo `SHIFT_6X1`), não como uma coleção definitiva e separada.
- Consequência prática para quando a fase 7b (modelos Kotlin) for implementada: vale a pena nomear os campos já pensando na generalização (por exemplo, preferir os nomes desta spec — `schedule_assignments`/`assignmentType` — em vez de reintroduzir os nomes mais específicos da spec 20 como coleções paralelas). Essa decisão de nomenclatura final fica para a fase de implementação, não para esta spec.

## 6. Dashboard futuro

Telas mínimas, na ordem em que um coordenador/líder/supervisor normalmente as usaria:

1. Login Microsoft
2. Seleção de time
3. Gestão de membros
4. Gestão de jornadas
5. Gestão de turnos
6. Importação de planilha
7. Pré-visualização da importação
8. Publicação da escala
9. Calendário da escala
10. Gestão de plantões
11. Trocas pendentes
12. Aprovações
13. Auditoria/histórico
14. Conflitos e alertas

O dashboard usa o mesmo modelo Firestore descrito na seção 4 — não há um schema "do dashboard" separado do schema "do app". Autorização segue o mesmo `approverEmails`/`adminEmails` por `teamId` já usado hoje em `TeamConfig`.

## 7. Importação de planilhas

Fixtures locais já documentadas em `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md` (seção "Fixtures locais de referência"), reaproveitadas aqui como referência de desenho do importador genérico:

- `/home/lvergani/Downloads/Escala-SOC-Controle-Julho.xls`
- `/home/lvergani/Downloads/Relatorio-PlantaoCOSI.xls`

Regras (as mesmas da spec 20, repetidas aqui por clareza):

- não commitar esses arquivos;
- não copiar para `docs/`;
- não subir automaticamente para Firebase nesta fase;
- usar apenas como referência para o desenho do importador futuro (como ler membros, turnos, folgas, férias/observações e plantões desses formatos específicos, sem alterar o parser atual).

## 8. Compatibilidade e rollout

- não remover o parser atual (`ScaleWorkbookParser`, `PlantaoWorkbookParser`);
- não remover a importação manual de planilha;
- não remover o download via Dropbox;
- não remover o fluxo ADM via OneDrive/Graph;
- não quebrar o Modo Demo;
- não quebrar a troca de escala já testada em produção;
- Firebase entra como **caminho novo**, não substituição imediata — o app pode continuar usando `ScaleSession`/leitura local enquanto a leitura Firebase (fase 7f) não estiver pronta e validada;
- o app sempre mantém fallback local, mesmo depois de a leitura via Firebase existir (mesma lógica de fallback já descrita na spec 20, seção 8).

## 9. Segurança futura

Não implementar nesta fase, mas documentar como necessidade conhecida:

- Firebase Auth ou identidade Microsoft associada de forma verificável (hoje a troca de escala já usa e-mail Microsoft como identidade funcional sem vínculo forte — ver `docs/spec/14-TROCA-DE-ESCALA-FIREBASE.md`);
- regras do Firestore por `teamId`, cobrindo todas as coleções da seção 4, não só `shift_swap_requests`;
- admins e aprovadores por time, reaproveitando `TeamConfig.adminEmails`/`approverEmails` como fonte, mas validados em backend, não só no app cliente;
- auditoria obrigatória (`audit_logs`) para toda mutação feita pelo dashboard;
- Cloud Functions para ações sensíveis (publicar escala, aprovar troca, editar atribuição de outra pessoa), se e quando a superfície de ataque justificar — mesma cautela já registrada na spec 14 sobre não travar a entrega tentando resolver autenticação/autorização perfeita de uma vez.

## 10. Plano de fases

- **FASE 7a** — spec 20, migração Firebase da escala atual (já criada).
- **FASE 7a.1** — spec 21, jornadas/plantões/dashboard (esta spec).
- **FASE 7b** — modelos Kotlin da escala Firebase (`WorkPattern`, `ShiftDefinition`, `SchedulePeriod`, `ScheduleAssignment`, `OnCallAssignment`, `SourceFile`, `ImportJob`; `Team`/`TeamConfig` já existe).
- **FASE 7c** — repositórios Firestore (`FirestoreScheduleRepository`, `FirestoreOnCallRepository`, `FirestoreMemberRepository`), sem UI.
- **FASE 7d** — importador planilha local → preview (reaproveita o parser atual, gera `ScheduleAssignment`/`OnCallAssignment` em memória, não publica automaticamente).
- **FASE 7e** — publicação da escala no Firebase via app ADM (tela simples para o ADM testar importação/publicação; dashboard web ainda não existe).
- **FASE 7f** — app lendo escala do Firebase (`CalendarScreen` passa a carregar período ativo do Firebase quando disponível; fallback local mantido).
- **FASE 7g** — plantão lendo do Firebase (tela de plantão passa a ler `oncall_assignments`; fallback local mantido; textos "Plantão COSI" viram "Plantão"/`teams.plantaoLabel`).
- **FASE 7h** — dashboard web inicial (projeto separado; login, seleção de time, listagem de escala, importação/publicação básica).
- **FASE 7i** — segurança, regras do Firestore, auditoria e Cloud Functions se necessário.

Cada fase acima vira, na hora de implementar, um prompt/spec própria e pequena — mesmo padrão já usado na série "Troca de Escala" (`10` a `19`) e na spec 20 — em vez de uma implementação única grande.

## 11. Regras desta tarefa

Nesta fase:

- somente documentação;
- não alterar código;
- não mexer no parser;
- não mexer em Gradle;
- não mudar versão;
- não rodar build;
- não criar dashboard ainda;
- não criar coleções no Firebase.

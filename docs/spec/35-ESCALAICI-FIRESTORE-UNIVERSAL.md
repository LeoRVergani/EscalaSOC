# 35 — EscalaICI Firestore Universal

**Fase:** 12c — spec-only, schema/documentação.
**Status:** PROPOSTA. Nenhuma publicação, regra Firebase, dashboard, parser,
app Android, app KMP/PWA, Gradle ou script de release é alterado por este
documento.

> Este documento continua a linha da spec
> `docs/spec/34-ESCALAICI-UNIVERSAL-SETORES-E-TIPOS-DE-ESCALA.md`: o modelo
> universal é aditivo. Ele documenta como o Firestore deve poder representar
> múltiplos setores, equipes, tipos de escala e códigos de atividade, sem
> substituir o que já existe em produção.

## 1. Objetivo

Documentar a base estrutural do **Firestore universal** do Escala ICI:
coleções, categorias de migração, campos sugeridos, exemplos de documento e
relacionamentos entre organização, unidades organizacionais, equipes,
membros, cargos, perfis de escala, turnos, códigos de atividade, escalas
publicadas, plantões, importações, permissões e preferências do app.

Esta fase também corrige a representação organizacional do N1/Service Desk:
o N1 não é subordinado a GEDSI/COSI. O modelo passa a explicitar duas árvores
paralelas sob o mesmo Diretor de Infraestrutura e Operações: uma para
GEDSI/COSI/SOC e outra para GST/CCS/SD/N1.

O objetivo é deixar claro como o Firestore deve ser estruturado quando a
implementação começar em fases futuras. Esta fase não grava dados reais, não
publica schema, não muda regras, não altera o app e não altera o dashboard.

## 2. Estado atual

No app Android antigo (`EscalaSOC`) já existem coleções reais em produção
para a escala oficial e para os metadados de importação:

| Coleção atual | Estado |
|---|---|
| `teams` | real em produção |
| `members` | real em produção |
| `work_patterns` | real em produção |
| `shift_definitions` | real em produção |
| `schedule_periods` | real em produção |
| `schedule_assignments` | real em produção |
| `oncall_periods` | real em produção |
| `oncall_assignments` | real em produção |
| `source_files` | real em produção |
| `import_jobs` | real em produção |

Essas coleções não devem ser removidas nem substituídas. A regra desta spec é
sempre **estender, não substituir**.

No repositório irmão `EscalaICI-KMP-Lab`, a FASE 12b/12b-2 já criou modelos
Kotlin puros que espelham a direção deste schema universal:

- `Organization`, `OrgUnit`, `Role`, `MemberTeamMembership`.
- `ScheduleProfile`, `ScheduleProfileType`, `SchedulePeriodMode`.
- `ScheduleUiConfig`.
- `ActivityCode`, `ActivityCodeType`.
- `BusinessHoursRule`, `TwelveByThirtySixRule`.
- `formatMemberWithRole()`, função pura para exibir cargo/função antes do
  nome quando o perfil habilita essa UI.

Também já existem no KMP lab os modelos de domínio usados como referência
para exemplos de escala e importação: `Member`, `Team`, `SchedulePeriod`,
`ScheduleAssignment`, `OnCallPeriod`, `OnCallAssignment`,
`SourceFileRecord` e `ImportJob`.

Lacuna encontrada nesta fase: o enum Kotlin `OrgUnitType` da FASE 12b tem
`PRESIDENCY`, `DIRECTORATE`, `MANAGEMENT`, `COORDINATION`, `SECTOR`,
`DEPARTMENT` e `TEAM_GROUP`, mas ainda não tem `SUPERVISION`. O valor
`SUPERVISION` é necessário para representar corretamente a Supervisão de
Service Desk. Esta spec documenta a necessidade, mas não altera Kotlin agora.

## 3. Problema que a FASE 12c resolve

A FASE 12c resolve o desenho estrutural do Firestore universal antes de
qualquer implementação real.

O problema não é apenas cadastrar mais um time. O problema é que o app está
evoluindo de uma escala do SOC para um produto que deve representar múltiplas
árvores organizacionais, múltiplas equipes, múltiplos tipos de escala e
vocabulários próprios de cada equipe.

Sem esta camada, o app tenderia a repetir hardcodes como "SOC", "COSI",
"Plantão COSI", "Madrugada/Manhã/Tarde/Noite" ou "M1/M2/M3/M4". Isso quebra
quando um setor usa uma hierarquia diferente, quando uma pessoa pertence a
mais de uma equipe, ou quando uma equipe trabalha por códigos de atividade
em vez de turnos fixos.

A FASE 12c documenta o schema que permite:

- representar a hierarquia real do ICI como dados;
- ligar pessoas a equipes por vínculo histórico;
- definir cargos/funções exibíveis no app;
- definir o perfil de escala de cada equipe;
- manter códigos de atividade amarrados a equipe/perfil;
- preservar os turnos do SOC;
- representar o N1 por matriz mensal de códigos;
- manter Plantão COSI como intervalo;
- preparar 12x36 e segunda a sexta sem criar coleções por setor.

## 4. Princípios da modelagem

1. **Estender, não substituir.** Coleções reais continuam existindo. Campos
   novos são opcionais e aditivos.
2. **Nunca hardcodar setor, equipe ou sigla.** ICI, GEDSI, COSI, SOC, GST,
   CCS, SD e N1 são documentos ou campos, não constantes espalhadas no app.
3. **A hierarquia é uma árvore de `org_units`.** Uma equipe pertence a uma
   unidade organizacional, e não diretamente a outra equipe.
4. **Pessoa não pertence a uma única equipe fixa.** `members.teamId` pode
   continuar como legado/atalho, mas a fonte de verdade universal é
   `member_team_memberships`.
5. **Códigos de atividade são sempre por equipe/perfil.** `M1`, `M2`, `M3`,
   `M4`, `E`, `G`, `T`, `F`, `X` e `AUS` pertencem ao N1/Técnicos de TI no
   contexto atual. SOC, COSI e GEDSI não herdam esses códigos.
6. **O card de atividade é configurável.** A UI só mostra o card quando
   `ScheduleUiConfig.showActivityCodeCard = true` no `schedule_profile` da
   equipe. SOC e perfil Administrativo deixam esse card desabilitado.
7. **Turno e código são conceitos diferentes.** SOC usa turnos fixos em
   `shift_templates`/`shift_definitions`; N1 usa códigos em
   `activity_codes`.
8. **Escala diária e plantão por intervalo ficam separados.**
   `schedule_assignments` representa pessoa/data; `oncall_assignments`
   representa intervalo de sobreaviso.
9. **Dashboard e app leem o mesmo schema.** Não existe schema separado para
   dashboard e app.
10. **Compatibilidade vem antes da limpeza.** Renomes e remoções devem ser
    evitados enquanto o app antigo e o KMP/PWA ainda dependem dos modelos
    atuais.

## 5. O que não será feito nesta fase

Esta fase não faz:

- deploy real de coleções no Firestore;
- criação ou alteração de Firebase Rules;
- seed de dados em produção;
- mudança no dashboard React;
- mudança no app Android antigo;
- mudança no app Escala ICI KMP/PWA;
- mudança em parser de planilha SOC, N1 ou Plantão COSI;
- mudança em Gradle, CI, script de release, APK ou PWA;
- mudança em MSAL, autenticação ou permissões reais;
- migração de dados já publicados;
- commit Git.

Tudo que segue é documentação de schema e contrato futuro.

## 6. Hierarquia organizacional

As duas árvores abaixo são paralelas e separadas. Ambas descem do mesmo
Diretor de Infraestrutura e Operações, mas não há relação de hierarquia entre
GEDSI/COSI/SOC e GST/CCS/SD/N1.

Ramo SOC:

```text
Diretor de Infraestrutura e Operações
└─ Gerente de Data Center e Segurança da Informação (GEDSI)
   └─ Coordenador de Segurança da Informação (COSI)
      └─ Analista de SOC (equipe "SOC")
```

Ramo N1/Service Desk:

```text
Diretor de Infraestrutura e Operações
└─ Gerente de Suporte Técnico (GST)
   └─ Coordenador de Central de Serviços (CCS)
      └─ Supervisor de Service Desk (SD)
         └─ Técnico de TI (equipe "N1"/"Técnicos de TI N1")
```

Regra obrigatória: N1/Service Desk **não** faz parte de GEDSI, COSI ou SOC.
No Firestore, isso aparece por `org_units.parentId`: GEDSI e GST são irmãos,
ambos com o mesmo pai `diretoria-infra-operacoes`.

## 7. Ramo SOC/GEDSI/COSI

O ramo SOC representa a estrutura já existente:

- `org_units/diretoria-infra-operacoes`: diretoria comum.
- `org_units/gerencia-data-center-seguranca`: GEDSI.
- `org_units/coordenacao-seguranca-informacao`: COSI.
- `teams/soc`: equipe de Analistas de SOC, subordinada à COSI.

O SOC usa o perfil `profile-soc-6x1-turnos`, com tipo `ROTATING_6X1` e
período `DAY_26_TO_25`. Sua escala é baseada em turnos fixos:
Madrugada, Manhã, Tarde e Noite. Esses turnos pertencem à equipe SOC e são
representados em `shift_templates` (coleção real atual:
`shift_definitions`).

O SOC não usa os códigos `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` ou
`AUS` como vocabulário de atividade. Folga, férias e ausência podem existir
como `assignmentType`, mas não como códigos N1 herdados.

O card de atividade do perfil SOC fica desabilitado:
`showActivityCodeCard = false`.

## 8. Ramo N1/Service Desk — Gerência de Suporte Técnico / Coordenação de Central de Serviços / Supervisão de Service Desk / Técnico de TI

O ramo N1/Service Desk representa uma árvore própria:

- `org_units/diretoria-infra-operacoes`: diretoria comum.
- `org_units/gerencia-suporte-tecnico`: Gerência de Suporte Técnico (GST).
- `org_units/coordenacao-central-servicos`: Coordenação de Central de
  Serviços (CCS).
- `org_units/supervisao-service-desk`: Supervisão de Service Desk (SD).
- `teams/n1-service-desk`: equipe Técnicos de TI N1.

Essa árvore não aponta para GEDSI nem para COSI. O vínculo do N1 com o SOC é
apenas institucional, por compartilharem a mesma diretoria superior. No
modelo de dados, são ramos irmãos.

O N1 usa o perfil `profile-n1-matrix`, com tipo `MATRIX_6X1` e período
`MONTHLY`. Sua escala é uma matriz mensal por colaborador e por dia, onde o
valor do dia é um código de atividade cadastrado em `activity_codes`.

Os códigos `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` e `AUS` são
exclusivos da equipe `n1-service-desk` no contexto atual. Eles só aparecem no
app quando:

- o usuário está visualizando a equipe N1;
- o período/assignment pertence ao perfil `profile-n1-matrix`;
- o código existe em `activity_codes` com o mesmo `teamId` e
  `scheduleProfileId`;
- `ScheduleUiConfig.showActivityCodeCard = true`.

Lacuna de código futura: para representar `supervisao-service-desk` com
fidelidade, `OrgUnitType` precisa ganhar `SUPERVISION` em uma fase de código,
provavelmente FASE 12d. Esta spec não implementa essa alteração.

## 9. Diferença entre `org_unit`, `team`, `role` e `member`

| Conceito | O que é | Exemplo |
|---|---|---|
| `org_unit` | Nó da árvore organizacional: diretoria, gerência, coordenação, supervisão, setor ou departamento. | GEDSI, COSI, GST, CCS, SD |
| `team` | Grupo operacional que tem escala própria e pertence a uma `org_unit`. | SOC, Técnicos de TI N1 |
| `role` | Cargo/função que uma pessoa exerce em uma equipe ou unidade. Pode ter rótulo curto e completo para UI. | Analista de SOC, Técnico de TI |
| `member` | Pessoa identificável no domínio do app, com nome, e-mail e dados de exibição. | Leonardo, João, Maria |
| `member_team_membership` | Vínculo histórico entre pessoa, equipe e função. | Leonardo é Analista na equipe SOC desde 2026-01-01 |

`org_unit` responde "onde a equipe está na organização". `team` responde
"qual grupo tem uma escala". `role` responde "qual função a pessoa exerce".
`member` responde "quem é a pessoa". O vínculo real entre pessoa, equipe e
função fica em `member_team_memberships`.

## 10. Coleções universais

| # | Coleção | Categoria | Descrição |
|---|---|---|---|
| 1 | `organizations` | **nova** | Cadastro da organização raiz, inicialmente ICI. |
| 2 | `org_units` | **nova** | Árvore de diretorias, gerências, coordenações, supervisões e setores. |
| 3 | `teams` | **estendida** | Já existe; ganha vínculo com `org_units` e perfil de escala. |
| 4 | `members` | **estendida** | Já existe; `teamId` fica legado/atalho e memberships viram fonte de verdade. |
| 5 | `member_team_memberships` | **nova** | Vínculo pessoa-equipe-função com vigência. |
| 6 | `roles` | **nova** | Catálogo de cargos/funções exibíveis no app. |
| 7 | `schedule_profiles` | **nova** | Tipo estrutural de escala e configuração de UI por equipe. |
| 8 | `shift_templates` | **preservada** | Nome universal para os turnos; corresponde à coleção real `shift_definitions`. |
| 9 | `activity_codes` | **nova** | Códigos por equipe/perfil, como os códigos do N1. |
| 10 | `schedule_periods` | **estendida** | Já existe; pode ganhar `scheduleProfileId` opcional. |
| 11 | `schedule_assignments` | **estendida** | Já existe; pode ganhar `activityCodeId` opcional. |
| 12 | `oncall_periods` | **preservada** | Já existe; representa períodos de plantão por intervalo. |
| 13 | `oncall_assignments` | **preservada** | Já existe; representa intervalos de sobreaviso. |
| 14 | `source_files` | **preservada** | Já existe; registra arquivos de origem/importação. |
| 15 | `import_jobs` | **estendida** | Já existe; pode ganhar metadados opcionais de perfil/layout. |
| 16 | `schedule_change_events` | **futura** | Auditoria de alterações pós-publicação. |
| 17 | `dashboard_permissions` | **nova** | Permissões do dashboard futuro por organização, unidade ou equipe. |
| 18 | `app_user_preferences` | **nova** | Preferências do usuário no app, como equipe preferida, tema e notificações. |

Observação sobre `shift_templates`: esta spec usa o nome universal pedido
para o modelo futuro. A coleção real existente no app antigo é
`shift_definitions`. A FASE 12c não autoriza renomear coleção; uma fase
futura deve manter compatibilidade, seja preservando `shift_definitions`,
seja criando uma camada de mapeamento controlada.

## 11. Campos sugeridos por coleção

### 11.1 `organizations` (**nova**)

Campos:

- `id`: identificador estável, normalmente igual ao ID do documento.
- `name`: nome completo.
- `acronym`: sigla.
- `active`: se a organização está ativa.
- `createdAt`, `updatedAt`: opcionais em escrita real futura.

### 11.2 `org_units` (**nova**)

Campos:

- `id`: identificador estável.
- `organizationId`: FK para `organizations`.
- `parentId`: FK opcional para outro `org_unit`.
- `name`: nome completo da unidade.
- `acronym`: sigla.
- `type`: `PRESIDENCY`, `DIRECTORATE`, `MANAGEMENT`, `COORDINATION`,
  `SUPERVISION`, `SECTOR`, `DEPARTMENT` ou `TEAM_GROUP`.
- `active`: se a unidade está ativa.
- `createdAt`, `updatedAt`: opcionais em escrita real futura.

`SUPERVISION` ainda é lacuna no enum Kotlin da FASE 12b.

### 11.3 `teams` (**estendida**)

Campos:

- `id` ou `teamId`: identificador da equipe.
- `orgUnitId`: FK para `org_units`.
- `name` ou `teamName`: nome da equipe.
- `displayName`: nome de exibição, quando diferente do nome interno.
- `acronym`: sigla.
- `scheduleProfileId`: perfil principal da equipe.
- `plantaoLabel`: rótulo de plantão já usado pelo app antigo.
- `active`: se a equipe está ativa.
- `approverEmails`, `adminEmails`: campos existentes de administração.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

### 11.4 `members` (**estendida**)

Campos:

- `id` ou `memberId`: identificador da pessoa.
- `displayName`: nome de exibição.
- `scaleName`: nome como aparece na escala/planilha.
- `email`: e-mail, quando conhecido.
- `teamId`: legado/atalho para compatibilidade com app antigo.
- `active`: se o membro está ativo.
- `roles`: lista legada de papéis textuais.
- `defaultWorkPatternId`: campo existente no app antigo.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

A fonte de verdade universal de equipe/função passa a ser
`member_team_memberships`.

### 11.5 `member_team_memberships` (**nova**)

Campos:

- `id`: identificador do vínculo.
- `memberId`: FK para `members`.
- `teamId`: FK para `teams`.
- `roleId`: FK opcional para `roles`.
- `roleShortName`: snapshot opcional do rótulo curto.
- `roleDisplayName`: snapshot opcional do rótulo completo.
- `startDate`: início da vigência.
- `endDate`: fim da vigência, ou `null` se ativo.
- `active`: se o vínculo está ativo.
- `isPrimary`: equipe principal quando há mais de um vínculo ativo.
- `createdAt`, `updatedAt`: opcionais em escrita real futura.

### 11.6 `roles` (**nova**)

Campos:

- `id`: identificador do cargo/função.
- `name`: nome completo.
- `acronym`: sigla ou código.
- `orgUnitId`: FK opcional para `org_units`.
- `teamId`: FK opcional para `teams`, quando a função for específica de uma equipe.
- `scope`: `GLOBAL`, `ORG_UNIT` ou `TEAM`.
- `roleShortName`: rótulo curto para UI.
- `roleDisplayName`: rótulo completo para UI.
- `active`: se o cargo/função está ativo.

### 11.7 `schedule_profiles` (**nova**)

Campos:

- `id`: identificador do perfil.
- `teamId`: FK para `teams`.
- `name`: nome do perfil.
- `type`: `ROTATING_6X1`, `MATRIX_6X1`, `TWELVE_BY_THIRTY_SIX`,
  `BUSINESS_HOURS`, `ON_CALL_INTERVAL` ou `CUSTOM`.
- `periodMode`: `DAY_26_TO_25`, `MONTHLY`, `WEEKLY`, `FIXED_RANGE` ou
  `CONTINUOUS`.
- `description`: descrição opcional.
- `uiConfig.showActivityCodeCard`: se o card de atividade aparece.
- `uiConfig.showRoleLabel`: se o cargo/função aparece antes do nome.
- `uiConfig.activityCardTitle`: título do card de atividade.
- `active`: se o perfil está ativo.

### 11.8 `shift_templates` (**preservada**, coleção real `shift_definitions`)

Campos:

- `id` ou `shiftId`: identificador do turno.
- `teamId`: FK para `teams`.
- `scheduleProfileId`: FK opcional para `schedule_profiles`.
- `name`: nome do turno.
- `shortLabel`: rótulo curto.
- `startTime`: horário de início.
- `endTime`: horário de fim.
- `crossesMidnight`: se atravessa meia-noite.
- `colorKey`: chave visual.
- `active`: se o turno está ativo.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

### 11.9 `activity_codes` (**nova**)

Campos:

- `id`: identificador do código.
- `teamId`: FK para `teams`.
- `scheduleProfileId`: FK para `schedule_profiles`.
- `code`: código curto da planilha ou do dashboard.
- `label`: rótulo de exibição.
- `type`: `WORK`, `REST`, `VACATION`, `ABSENCE`, `MONITORING`, `EMAIL`,
  `WARRANTY`, `MIXED`, `ON_CALL` ou `CUSTOM`.
- `countsAsWork`: se conta como dia trabalhado.
- `colorHex`: cor opcional.
- `visibleInApp`: se pode aparecer no app.
- `cardTitle`: título sugerido quando mostrado em card.
- `sortOrder`: ordenação no dashboard/app.
- `active`: se o código está ativo.

### 11.10 `schedule_periods` (**estendida**)

Campos:

- `id` ou `periodId`: identificador do período.
- `teamId`: FK para `teams`.
- `scheduleProfileId`: FK opcional para `schedule_profiles`.
- `name`: nome do período.
- `startDate`: data inicial.
- `endDate`: data final.
- `sourceType`: `MANUAL_IMPORT`, `FIREBASE_DASHBOARD`, `DEMO`, `ONEDRIVE`
  ou `DROPBOX`.
- `sourceFileId`: FK opcional para `source_files`.
- `active`: se o período está ativo.
- `publishedAt`, `publishedBy`: publicação.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

### 11.11 `schedule_assignments` (**estendida**)

Campos:

- `id` ou `assignmentId`: identificador da atribuição.
- `teamId`: FK para `teams`.
- `periodId`: FK para `schedule_periods`.
- `scheduleProfileId`: FK opcional para `schedule_profiles`.
- `memberId`: FK opcional para `members`.
- `memberEmail`: e-mail opcional.
- `scaleName`: nome como aparece na escala.
- `date`: data da atribuição.
- `assignmentType`: `WORK_SHIFT`, `BUSINESS_DAY`, `ON_CALL`, `OFF`,
  `VACATION`, `ABSENCE`, `HOLIDAY` ou `NOTE_ONLY`.
- `shiftId`, `shiftName`: usados por escalas de turno.
- `activityCodeId`, `activityCode`: usados por escalas de códigos.
- `startDateTime`, `endDateTime`: horários quando aplicável.
- `breakStartDateTime`, `breakEndDateTime`: intervalo quando aplicável.
- `locationMode`: `PRESENTIAL`, `REMOTE`, `HYBRID` ou `NOT_APPLICABLE`.
- `dailyHours`: carga diária quando aplicável.
- `reason`, `note`: motivo/observação.
- `sourceFileId`: FK opcional para `source_files`.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

### 11.12 `oncall_periods` (**preservada**)

Campos:

- `id` ou `periodId`: identificador do período de plantão.
- `teamId`: FK para `teams`.
- `name`: nome do período.
- `startDate`: data inicial.
- `endDate`: data final.
- `sourceType`: origem.
- `sourceFileId`: FK opcional para `source_files`.
- `active`: se está ativo.
- `publishedAt`, `publishedBy`: publicação.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

### 11.13 `oncall_assignments` (**preservada**)

Campos:

- `id` ou `onCallId`: identificador do plantão.
- `teamId`: FK para `teams`.
- `periodId`: FK opcional para `oncall_periods`.
- `memberId`: FK opcional para `members`.
- `memberEmail`: e-mail opcional.
- `scaleName`: nome de escala.
- `startDateTime`: início do intervalo.
- `endDateTime`: fim do intervalo.
- `label`: rótulo de exibição.
- `sourceFileId`: FK opcional para `source_files`.
- `active`: se o plantão está ativo.
- `notes`: observações.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

### 11.14 `source_files` (**preservada**)

Campos:

- `id` ou `sourceFileId`: identificador do arquivo.
- `teamId`: FK para `teams`.
- `fileName`: nome do arquivo.
- `fileType`: `SCALE`, `ON_CALL`, `MEMBERS` ou `OTHER`.
- `storagePath`: caminho de armazenamento, quando houver.
- `importedAt`, `importedBy`: importação.
- `parserVersion`: versão do parser.
- `checksum`: hash do arquivo.
- `status`: `PENDING`, `PREVIEW_READY`, `PUBLISHED`, `FAILED` ou
  `CANCELLED`.
- `errors`, `warnings`: mensagens da leitura.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

### 11.15 `import_jobs` (**estendida**)

Campos:

- `id` ou `jobId`: identificador da importação.
- `teamId`: FK para `teams`.
- `scheduleProfileId`: FK opcional para `schedule_profiles`.
- `sourceFileId`: FK opcional para `source_files`.
- `importType`: `SCALE`, `ON_CALL`, `MEMBERS` ou `OTHER`.
- `layoutType`: opcional, por exemplo `SOC_SHIFT_6X1` ou `N1_CODE_MATRIX`.
- `startedAt`, `finishedAt`: início e fim.
- `status`: `PENDING`, `PREVIEW_READY`, `PUBLISHED`, `FAILED` ou
  `CANCELLED`.
- `warnings`, `errors`: mensagens.
- `createdAssignmentsCount`: total gerado.
- `createdBy`: usuário responsável.
- `createdAt`, `updatedAt`: timestamps existentes no app antigo.

### 11.16 `schedule_change_events` (**futura**)

Campos:

- `id`: identificador do evento.
- `teamId`: FK para `teams`.
- `scheduleProfileId`: FK opcional para `schedule_profiles`.
- `periodId`: FK opcional para `schedule_periods`.
- `assignmentId`: FK opcional para `schedule_assignments`.
- `eventType`: `CREATED`, `UPDATED`, `SWAPPED`, `CANCELLED`, `PUBLISHED` ou
  `REIMPORTED`.
- `before`: snapshot anterior.
- `after`: snapshot posterior.
- `actorEmail`: usuário que executou.
- `reason`: motivo.
- `occurredAt`: data/hora do evento.

### 11.17 `dashboard_permissions` (**nova**)

Campos:

- `id`: identificador da permissão.
- `principalEmail`: e-mail autorizado.
- `principalMemberId`: FK opcional para `members`.
- `scopeType`: `ORGANIZATION`, `ORG_UNIT` ou `TEAM`.
- `organizationId`: FK opcional para `organizations`.
- `orgUnitId`: FK opcional para `org_units`.
- `teamId`: FK opcional para `teams`.
- `permissions`: lista de permissões, por exemplo `READ`, `EDIT_MEMBERS`,
  `EDIT_PROFILES`, `IMPORT`, `PUBLISH`, `ADMIN`.
- `active`: se a permissão está ativa.
- `grantedBy`: usuário que concedeu.
- `validFrom`, `validUntil`: vigência opcional.
- `createdAt`, `updatedAt`: timestamps futuros.

### 11.18 `app_user_preferences` (**nova**)

Campos:

- `id`: identificador da preferência, normalmente por usuário.
- `userEmail`: e-mail do usuário.
- `memberId`: FK opcional para `members`.
- `preferredTeamId`: equipe preferida quando houver mais de uma.
- `theme`: `SYSTEM`, `LIGHT` ou `DARK`.
- `notificationsEnabled`: se notificações estão habilitadas.
- `notifyBeforeShiftMinutes`: antecedência de notificação de escala.
- `notifyBeforeOnCallMinutes`: antecedência de notificação de plantão.
- `lastSelectedScheduleProfileId`: último perfil selecionado.
- `updatedAt`: última atualização.

## 12. Exemplo de documento Firestore para cada uma das 18 coleções

### 12.1 `organizations`

```json
{
  "id": "ici",
  "name": "Instituto das Cidades Inteligentes",
  "acronym": "ICI",
  "active": true
}
```

### 12.2 `org_units`

```json
{
  "id": "diretoria-infra-operacoes",
  "organizationId": "ici",
  "parentId": null,
  "name": "Diretoria de Infraestrutura e Operações",
  "acronym": "DIO",
  "type": "DIRECTORATE",
  "active": true
}
```

```json
{
  "id": "gerencia-data-center-seguranca",
  "organizationId": "ici",
  "parentId": "diretoria-infra-operacoes",
  "name": "Gerência de Data Center e Segurança da Informação",
  "acronym": "GEDSI",
  "type": "MANAGEMENT",
  "active": true
}
```

```json
{
  "id": "coordenacao-seguranca-informacao",
  "organizationId": "ici",
  "parentId": "gerencia-data-center-seguranca",
  "name": "Coordenação de Segurança da Informação",
  "acronym": "COSI",
  "type": "COORDINATION",
  "active": true
}
```

```json
{
  "id": "gerencia-suporte-tecnico",
  "organizationId": "ici",
  "parentId": "diretoria-infra-operacoes",
  "name": "Gerência de Suporte Técnico",
  "acronym": "GST",
  "type": "MANAGEMENT",
  "active": true
}
```

```json
{
  "id": "coordenacao-central-servicos",
  "organizationId": "ici",
  "parentId": "gerencia-suporte-tecnico",
  "name": "Coordenação de Central de Serviços",
  "acronym": "CCS",
  "type": "COORDINATION",
  "active": true
}
```

```json
{
  "id": "supervisao-service-desk",
  "organizationId": "ici",
  "parentId": "coordenacao-central-servicos",
  "name": "Supervisão de Service Desk",
  "acronym": "SD",
  "type": "SUPERVISION",
  "active": true
}
```

### 12.3 `teams`

```json
{
  "id": "soc",
  "orgUnitId": "coordenacao-seguranca-informacao",
  "name": "Analistas de SOC",
  "acronym": "SOC",
  "scheduleProfileId": "profile-soc-6x1-turnos",
  "active": true
}
```

```json
{
  "id": "n1-service-desk",
  "orgUnitId": "supervisao-service-desk",
  "name": "Técnicos de TI N1",
  "acronym": "N1",
  "scheduleProfileId": "profile-n1-matrix",
  "active": true
}
```

### 12.4 `members`

```json
{
  "id": "lvergani",
  "email": "leonardo.vergani@ici.curitiba.org.br",
  "scaleName": "Leonardo",
  "displayName": "Leonardo Vergani",
  "teamId": "soc",
  "role": "ANALYST",
  "active": true
}
```

### 12.5 `member_team_memberships`

```json
{
  "id": "membership-lvergani-soc",
  "memberId": "lvergani",
  "teamId": "soc",
  "roleId": "role-analista-soc",
  "roleShortName": "Analista",
  "roleDisplayName": "Analista de SOC",
  "startDate": "2026-01-01",
  "endDate": null,
  "active": true,
  "isPrimary": true
}
```

```json
{
  "id": "membership-tecnico-n1",
  "memberId": "tecnico-n1",
  "teamId": "n1-service-desk",
  "roleId": "role-tecnico-ti",
  "roleShortName": "Técnico",
  "roleDisplayName": "Técnico de TI",
  "startDate": "2026-01-01",
  "endDate": null,
  "active": true,
  "isPrimary": true
}
```

### 12.6 `roles`

```json
{
  "id": "role-analista-soc",
  "name": "Analista de SOC",
  "acronym": "SOC-AN",
  "teamId": "soc",
  "scope": "TEAM",
  "roleShortName": "Analista",
  "roleDisplayName": "Analista de SOC",
  "active": true
}
```

```json
{
  "id": "role-tecnico-ti",
  "name": "Técnico de TI",
  "acronym": "TEC-TI",
  "teamId": "n1-service-desk",
  "scope": "TEAM",
  "roleShortName": "Técnico",
  "roleDisplayName": "Técnico de TI",
  "active": true
}
```

### 12.7 `schedule_profiles`

```json
{
  "id": "profile-soc-6x1-turnos",
  "teamId": "soc",
  "name": "SOC 6x1 por turnos",
  "type": "ROTATING_6X1",
  "periodMode": "DAY_26_TO_25",
  "uiConfig": {
    "showActivityCodeCard": false,
    "showRoleLabel": true,
    "activityCardTitle": "Turno do dia"
  },
  "active": true
}
```

```json
{
  "id": "profile-n1-matrix",
  "teamId": "n1-service-desk",
  "name": "N1 6x1 por códigos",
  "type": "MATRIX_6X1",
  "periodMode": "MONTHLY",
  "uiConfig": {
    "showActivityCodeCard": true,
    "showRoleLabel": true,
    "activityCardTitle": "Atividade do dia"
  },
  "active": true
}
```

### 12.8 `shift_templates`

```json
{
  "id": "shift-soc-manha",
  "teamId": "soc",
  "scheduleProfileId": "profile-soc-6x1-turnos",
  "name": "Manhã",
  "shortLabel": "M",
  "startTime": "07:00",
  "endTime": "13:00",
  "crossesMidnight": false,
  "colorKey": "manha",
  "active": true
}
```

### 12.9 `activity_codes`

```json
{
  "id": "n1-m1",
  "teamId": "n1-service-desk",
  "scheduleProfileId": "profile-n1-matrix",
  "code": "M1",
  "label": "Monitoramento M1",
  "type": "MONITORING",
  "countsAsWork": true,
  "visibleInApp": true,
  "cardTitle": "Atividade do dia",
  "sortOrder": 10,
  "active": true
}
```

`teamId` é N1, `scheduleProfileId` é N1, esse código não aparece no SOC, SOC
não herda códigos N1, e se outro setor quiser códigos próprios o dashboard
cadastra códigos daquele setor especificamente.

### 12.10 `schedule_periods`

```json
{
  "id": "period-soc-2026-07-26-2026-08-25",
  "teamId": "soc",
  "scheduleProfileId": "profile-soc-6x1-turnos",
  "name": "SOC - 26/07/2026 a 25/08/2026",
  "startDate": "2026-07-26",
  "endDate": "2026-08-25",
  "sourceType": "FIREBASE_DASHBOARD",
  "sourceFileId": "source-soc-julho-2026",
  "active": true,
  "publishedAt": "2026-07-25T18:00:00Z",
  "publishedBy": "coordenador.cosi@ici.curitiba.org.br",
  "createdAt": "2026-07-25T17:30:00Z",
  "updatedAt": "2026-07-25T18:00:00Z"
}
```

### 12.11 `schedule_assignments`

```json
{
  "id": "assignment-lvergani-2026-08-01",
  "teamId": "soc",
  "periodId": "period-soc-2026-07-26-2026-08-25",
  "scheduleProfileId": "profile-soc-6x1-turnos",
  "memberId": "lvergani",
  "memberEmail": "leonardo.vergani@ici.curitiba.org.br",
  "scaleName": "Leonardo",
  "date": "2026-08-01",
  "assignmentType": "WORK_SHIFT",
  "shiftId": "shift-soc-manha",
  "shiftName": "Manhã",
  "activityCodeId": null,
  "activityCode": null,
  "startDateTime": "2026-08-01T07:00:00",
  "endDateTime": "2026-08-01T13:00:00",
  "locationMode": "NOT_APPLICABLE",
  "dailyHours": 6.0,
  "note": null,
  "sourceFileId": "source-soc-julho-2026",
  "createdAt": "2026-07-25T17:40:00Z",
  "updatedAt": "2026-07-25T17:40:00Z"
}
```

```json
{
  "id": "assignment-tecnico-n1-2026-08-01",
  "teamId": "n1-service-desk",
  "periodId": "period-n1-2026-08",
  "scheduleProfileId": "profile-n1-matrix",
  "memberId": "tecnico-n1",
  "memberEmail": "tecnico.n1@ici.curitiba.org.br",
  "scaleName": "João Técnico",
  "date": "2026-08-01",
  "assignmentType": "WORK_SHIFT",
  "shiftId": null,
  "shiftName": null,
  "activityCodeId": "n1-m1",
  "activityCode": "M1",
  "startDateTime": null,
  "endDateTime": null,
  "locationMode": "NOT_APPLICABLE",
  "dailyHours": null,
  "note": "Código importado da matriz mensal N1",
  "sourceFileId": "source-n1-agosto-2026",
  "createdAt": "2026-07-31T20:10:00Z",
  "updatedAt": "2026-07-31T20:10:00Z"
}
```

### 12.12 `oncall_periods`

```json
{
  "id": "oncall-period-cosi-2026-08",
  "teamId": "soc",
  "name": "Plantão COSI - Agosto 2026",
  "startDate": "2026-08-01",
  "endDate": "2026-08-31",
  "sourceType": "MANUAL_IMPORT",
  "sourceFileId": "source-plantao-cosi-agosto-2026",
  "active": true,
  "publishedAt": "2026-07-31T18:00:00Z",
  "publishedBy": "coordenador.cosi@ici.curitiba.org.br",
  "createdAt": "2026-07-31T17:00:00Z",
  "updatedAt": "2026-07-31T18:00:00Z"
}
```

### 12.13 `oncall_assignments`

```json
{
  "id": "oncall-lvergani-2026-08-03",
  "teamId": "soc",
  "periodId": "oncall-period-cosi-2026-08",
  "memberId": "lvergani",
  "memberEmail": "leonardo.vergani@ici.curitiba.org.br",
  "scaleName": "Leonardo",
  "startDateTime": "2026-08-03T18:00:00",
  "endDateTime": "2026-08-04T08:00:00",
  "label": "Plantão COSI",
  "sourceFileId": "source-plantao-cosi-agosto-2026",
  "active": true,
  "notes": null,
  "createdAt": "2026-07-31T17:10:00Z",
  "updatedAt": "2026-07-31T17:10:00Z"
}
```

### 12.14 `source_files`

```json
{
  "id": "source-n1-agosto-2026",
  "teamId": "n1-service-desk",
  "fileName": "Escalas Equipe N1 - Agosto 2026.xls",
  "fileType": "SCALE",
  "storagePath": "imports/n1-service-desk/2026-08/escalas-equipe-n1.xls",
  "importedAt": "2026-07-31T20:00:00Z",
  "importedBy": "supervisor.sd@ici.curitiba.org.br",
  "parserVersion": "n1-matrix-v1",
  "checksum": "sha256:exemplo",
  "status": "PUBLISHED",
  "errors": [],
  "warnings": [
    "Código M4 confirmado como código da equipe N1"
  ],
  "createdAt": "2026-07-31T19:55:00Z",
  "updatedAt": "2026-07-31T20:15:00Z"
}
```

### 12.15 `import_jobs`

```json
{
  "id": "import-n1-agosto-2026",
  "teamId": "n1-service-desk",
  "scheduleProfileId": "profile-n1-matrix",
  "sourceFileId": "source-n1-agosto-2026",
  "importType": "SCALE",
  "layoutType": "N1_CODE_MATRIX",
  "startedAt": "2026-07-31T20:00:00Z",
  "finishedAt": "2026-07-31T20:12:00Z",
  "status": "PUBLISHED",
  "warnings": [
    "Linhas em branco ignoradas entre subgrupos"
  ],
  "errors": [],
  "createdAssignmentsCount": 620,
  "createdBy": "supervisor.sd@ici.curitiba.org.br",
  "createdAt": "2026-07-31T20:00:00Z",
  "updatedAt": "2026-07-31T20:12:00Z"
}
```

### 12.16 `schedule_change_events`

```json
{
  "id": "event-assignment-tecnico-n1-2026-08-01",
  "teamId": "n1-service-desk",
  "scheduleProfileId": "profile-n1-matrix",
  "periodId": "period-n1-2026-08",
  "assignmentId": "assignment-tecnico-n1-2026-08-01",
  "eventType": "UPDATED",
  "before": {
    "activityCodeId": "n1-m1",
    "activityCode": "M1"
  },
  "after": {
    "activityCodeId": "n1-m2",
    "activityCode": "M2"
  },
  "actorEmail": "supervisor.sd@ici.curitiba.org.br",
  "reason": "Correção manual no dashboard futuro",
  "occurredAt": "2026-08-01T12:00:00Z"
}
```

### 12.17 `dashboard_permissions`

```json
{
  "id": "permission-supervisor-sd-n1",
  "principalEmail": "supervisor.sd@ici.curitiba.org.br",
  "principalMemberId": "supervisor-sd",
  "scopeType": "TEAM",
  "organizationId": "ici",
  "orgUnitId": "supervisao-service-desk",
  "teamId": "n1-service-desk",
  "permissions": [
    "READ",
    "EDIT_MEMBERS",
    "EDIT_PROFILES",
    "IMPORT",
    "PUBLISH"
  ],
  "active": true,
  "grantedBy": "admin@ici.curitiba.org.br",
  "validFrom": "2026-01-01",
  "validUntil": null,
  "createdAt": "2026-01-01T09:00:00Z",
  "updatedAt": "2026-01-01T09:00:00Z"
}
```

### 12.18 `app_user_preferences`

```json
{
  "id": "preferences-lvergani",
  "userEmail": "leonardo.vergani@ici.curitiba.org.br",
  "memberId": "lvergani",
  "preferredTeamId": "soc",
  "theme": "SYSTEM",
  "notificationsEnabled": true,
  "notifyBeforeShiftMinutes": 60,
  "notifyBeforeOnCallMinutes": 120,
  "lastSelectedScheduleProfileId": "profile-soc-6x1-turnos",
  "updatedAt": "2026-08-01T09:00:00Z"
}
```

## 13. Relacionamento entre coleções

| Origem | Campo | Destino | Observação |
|---|---|---|---|
| `org_units` | `organizationId` | `organizations.id` | Toda unidade pertence a uma organização. |
| `org_units` | `parentId` | `org_units.id` | Forma a árvore organizacional. |
| `teams` | `orgUnitId` | `org_units.id` | Equipe pertence a uma unidade. |
| `teams` | `scheduleProfileId` | `schedule_profiles.id` | Perfil principal da equipe. |
| `members` | `teamId` | `teams.id` | Legado/atalho, não fonte universal. |
| `member_team_memberships` | `memberId` | `members.id` | Pessoa vinculada à equipe. |
| `member_team_memberships` | `teamId` | `teams.id` | Equipe do vínculo. |
| `member_team_memberships` | `roleId` | `roles.id` | Cargo/função do vínculo. |
| `roles` | `orgUnitId` | `org_units.id` | Opcional, para função de unidade. |
| `roles` | `teamId` | `teams.id` | Opcional, para função de equipe. |
| `schedule_profiles` | `teamId` | `teams.id` | Perfil é sempre de uma equipe. |
| `shift_templates` | `teamId` | `teams.id` | Turno pertence a uma equipe. |
| `shift_templates` | `scheduleProfileId` | `schedule_profiles.id` | Opcional, amarra turno ao perfil. |
| `activity_codes` | `teamId` | `teams.id` | Código pertence a uma equipe. |
| `activity_codes` | `scheduleProfileId` | `schedule_profiles.id` | Código pertence a um perfil. |
| `schedule_periods` | `teamId` | `teams.id` | Período publicado de uma equipe. |
| `schedule_periods` | `scheduleProfileId` | `schedule_profiles.id` | Opcional, perfil do período. |
| `schedule_assignments` | `periodId` | `schedule_periods.id` | Assignment pertence a um período. |
| `schedule_assignments` | `memberId` | `members.id` | Pessoa escalada. |
| `schedule_assignments` | `shiftId` | `shift_templates.id` | Usado por escala de turnos. |
| `schedule_assignments` | `activityCodeId` | `activity_codes.id` | Usado por escala de códigos. |
| `oncall_periods` | `teamId` | `teams.id` | Plantão por equipe. |
| `oncall_assignments` | `periodId` | `oncall_periods.id` | Plantão dentro de período. |
| `oncall_assignments` | `memberId` | `members.id` | Pessoa plantonista. |
| `source_files` | `teamId` | `teams.id` | Arquivo importado para uma equipe. |
| `import_jobs` | `sourceFileId` | `source_files.id` | Execução de importação. |
| `schedule_change_events` | `assignmentId` | `schedule_assignments.id` | Auditoria de mudança. |
| `dashboard_permissions` | `teamId` | `teams.id` | Escopo de permissão por equipe. |
| `app_user_preferences` | `preferredTeamId` | `teams.id` | Equipe preferida do usuário. |

## 14. Regras para `activity_codes` por equipe/perfil

`activity_codes` nunca é vocabulário global sem controle. Todo código deve
ter `teamId` e `scheduleProfileId` coerentes com uma equipe e um perfil.

Regras obrigatórias:

- `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` e `AUS` são códigos do
  N1/Técnicos de TI no contexto atual.
- Esses códigos devem ter `teamId = "n1-service-desk"` e
  `scheduleProfileId = "profile-n1-matrix"`.
- SOC não herda códigos N1.
- COSI e GEDSI não herdam códigos N1.
- Outro setor só pode usar códigos próprios se cadastrar seus próprios
  documentos em `activity_codes` com `teamId` e `scheduleProfileId` daquele
  setor.
- A chave lógica recomendada é `(teamId, scheduleProfileId, code)`.
- `countsAsWork` define se o código conta como trabalho sem o app precisar
  conhecer semanticamente o código.
- `visibleInApp` controla se o código pode ser mostrado, mas não substitui
  `ScheduleUiConfig.showActivityCodeCard`.
- `ActivityCode.type` é semântico e pode ser mapeado para
  `schedule_assignments.assignmentType`, mas não deve substituir o código
  original importado.

Para o N1, `schedule_assignments.activityCodeId` guarda a referência ao
documento de `activity_codes`, e `schedule_assignments.activityCode` pode
guardar o snapshot textual importado da planilha.

## 15. Regras para `ScheduleUiConfig`

`ScheduleUiConfig` vive dentro de `schedule_profiles.uiConfig` e controla a
renderização do app por perfil/equipe.

Campos:

- `showActivityCodeCard`: mostra ou esconde o card de atividade.
- `showRoleLabel`: mostra ou esconde o cargo/função antes do nome.
- `activityCardTitle`: título do card quando ele aparece.

Regras:

- O app não deve decidir por `teamId == "n1-service-desk"`.
- O app deve ler o `schedule_profile` da equipe e respeitar `uiConfig`.
- SOC usa `showActivityCodeCard = false`.
- N1 usa `showActivityCodeCard = true`.
- Perfil Administrativo ou segunda a sexta pode usar
  `showActivityCodeCard = false`, salvo configuração explícita futura.
- Se `showActivityCodeCard = false`, `activity_codes` daquela equipe não
  devem gerar card na tela principal.
- Se `showActivityCodeCard = true`, o app busca códigos apenas pelo
  `teamId` e `scheduleProfileId` ativos.
- `activityCardTitle` deve vir do perfil, não de texto fixo no app.

## 16. Regras para cargo/função visível no app

O app pode exibir textos como:

- `Analista: Leonardo`
- `Técnico: João`
- `Desenvolvedor: Maria`

A fonte de dados é:

- `roles.roleShortName` para o prefixo curto.
- `roles.roleDisplayName` para telas detalhadas.
- `member_team_memberships.roleShortName` e
  `member_team_memberships.roleDisplayName` como snapshot opcional do vínculo.
- `ScheduleUiConfig.showRoleLabel` para decidir se o prefixo aparece.

A função pura `formatMemberWithRole(memberDisplayName, role, showRoleLabel)`
já criada na FASE 12b-2 valida a regra de exibição. A regra é:

- se `showRoleLabel = false`, mostrar apenas o nome;
- se `showRoleLabel = true` e houver função, mostrar
  `<roleShortName>: <memberDisplayName>`;
- se não houver função configurada, cair para o nome sem quebrar a UI.

O cargo/função não deve ser inferido pelo nome da equipe. Um membro da equipe
N1 pode ter a função `Técnico`, e um membro do SOC pode ter a função
`Analista`, mas isso vem de `roles`/`member_team_memberships`.

## 17. Como representar SOC 6x1 por turnos

SOC 6x1 por turnos usa:

- `teams/soc`, vinculado a COSI.
- `schedule_profiles/profile-soc-6x1-turnos`.
- `shift_templates` correspondentes aos turnos do SOC.
- `schedule_periods` com `periodMode = DAY_26_TO_25`.
- `schedule_assignments` com `shiftId` preenchido e `activityCodeId = null`.

Perfil:

```json
{
  "id": "profile-soc-6x1-turnos",
  "teamId": "soc",
  "name": "SOC 6x1 por turnos",
  "type": "ROTATING_6X1",
  "periodMode": "DAY_26_TO_25",
  "uiConfig": {
    "showActivityCodeCard": false,
    "showRoleLabel": true,
    "activityCardTitle": "Turno do dia"
  },
  "active": true
}
```

Exemplo de assignment:

```json
{
  "id": "assignment-lvergani-2026-08-01",
  "teamId": "soc",
  "periodId": "period-soc-2026-07-26-2026-08-25",
  "scheduleProfileId": "profile-soc-6x1-turnos",
  "memberId": "lvergani",
  "scaleName": "Leonardo",
  "date": "2026-08-01",
  "assignmentType": "WORK_SHIFT",
  "shiftId": "shift-soc-manha",
  "shiftName": "Manhã",
  "activityCodeId": null,
  "activityCode": null,
  "startDateTime": "2026-08-01T07:00:00",
  "endDateTime": "2026-08-01T13:00:00"
}
```

SOC não usa `M1`/`M2`/`M3`/`M4`. O app exibe turno do dia, não código de
atividade N1.

## 18. Como representar N1 6x1 por códigos (matriz mensal)

N1 6x1 por códigos usa:

- `teams/n1-service-desk`, vinculado à Supervisão de Service Desk.
- `schedule_profiles/profile-n1-matrix`.
- `activity_codes` por equipe/perfil.
- `schedule_periods` mensais.
- `schedule_assignments` por pessoa/data com `activityCodeId` preenchido.

Perfil:

```json
{
  "id": "profile-n1-matrix",
  "teamId": "n1-service-desk",
  "name": "N1 6x1 por códigos",
  "type": "MATRIX_6X1",
  "periodMode": "MONTHLY",
  "uiConfig": {
    "showActivityCodeCard": true,
    "showRoleLabel": true,
    "activityCardTitle": "Atividade do dia"
  },
  "active": true
}
```

Código:

```json
{
  "id": "n1-m1",
  "teamId": "n1-service-desk",
  "scheduleProfileId": "profile-n1-matrix",
  "code": "M1",
  "label": "Monitoramento M1",
  "type": "MONITORING",
  "countsAsWork": true,
  "visibleInApp": true,
  "cardTitle": "Atividade do dia",
  "sortOrder": 10,
  "active": true
}
```

Assignment:

```json
{
  "id": "assignment-tecnico-n1-2026-08-01",
  "teamId": "n1-service-desk",
  "periodId": "period-n1-2026-08",
  "scheduleProfileId": "profile-n1-matrix",
  "memberId": "tecnico-n1",
  "scaleName": "João Técnico",
  "date": "2026-08-01",
  "assignmentType": "WORK_SHIFT",
  "shiftId": null,
  "activityCodeId": "n1-m1",
  "activityCode": "M1"
}
```

A matriz mensal do N1 não cria um documento mensal gigante. Cada célula
relevante da matriz vira um `schedule_assignment` por pessoa/data. O código
original da célula é preservado por `activityCode` e normalizado por
`activityCodeId`.

## 19. Como representar Plantão COSI (por intervalo, `oncall_periods`/`oncall_assignments`)

Plantão COSI continua separado da escala diária normal. Ele usa:

- `oncall_periods` para o período publicado.
- `oncall_assignments` para cada intervalo de sobreaviso.
- `source_files` e `import_jobs` quando vier de relatório/planilha.

Período:

```json
{
  "id": "oncall-period-cosi-2026-08",
  "teamId": "soc",
  "name": "Plantão COSI - Agosto 2026",
  "startDate": "2026-08-01",
  "endDate": "2026-08-31",
  "sourceType": "MANUAL_IMPORT",
  "sourceFileId": "source-plantao-cosi-agosto-2026",
  "active": true,
  "publishedAt": "2026-07-31T18:00:00Z",
  "publishedBy": "coordenador.cosi@ici.curitiba.org.br"
}
```

Assignment:

```json
{
  "id": "oncall-lvergani-2026-08-03",
  "teamId": "soc",
  "periodId": "oncall-period-cosi-2026-08",
  "memberId": "lvergani",
  "scaleName": "Leonardo",
  "startDateTime": "2026-08-03T18:00:00",
  "endDateTime": "2026-08-04T08:00:00",
  "label": "Plantão COSI",
  "sourceFileId": "source-plantao-cosi-agosto-2026",
  "active": true
}
```

O Plantão COSI pode aparecer para pessoas do ramo SOC/COSI, mas não muda a
hierarquia organizacional. Plantão é tipo de escala/atribuição por intervalo,
não unidade organizacional.

## 20. Como representar 12x36

12x36 deve ser representado como perfil de escala, não como coleção nova.

Campos principais:

- `schedule_profiles.type = "TWELVE_BY_THIRTY_SIX"`.
- `schedule_profiles.periodMode` conforme a publicação da equipe:
  `MONTHLY`, `FIXED_RANGE` ou outro modo adequado.
- `shift_templates` define o bloco de 12 horas.
- regra 12 trabalhadas / 36 de descanso pode ficar em configuração do
  perfil ou em regra auxiliar futura, como `TwelveByThirtySixRule`.
- `schedule_assignments.assignmentType` alterna dias trabalhados e folgas.

Exemplo:

```json
{
  "id": "profile-equipe-12x36",
  "teamId": "equipe-exemplo-12x36",
  "name": "Escala 12x36",
  "type": "TWELVE_BY_THIRTY_SIX",
  "periodMode": "MONTHLY",
  "uiConfig": {
    "showActivityCodeCard": false,
    "showRoleLabel": true,
    "activityCardTitle": "Turno do dia"
  },
  "active": true
}
```

Não há necessidade de `activity_codes` se a equipe só precisa de turno e
folga. Se um setor 12x36 também tiver códigos próprios, eles devem ser
cadastrados em `activity_codes` daquele setor, nunca reutilizando códigos N1.

## 21. Como representar segunda a sexta / horário comercial (08:00–18:00 com 2h de almoço)

Segunda a sexta em horário comercial também deve ser perfil de escala, não
coleção nova.

Campos principais:

- `schedule_profiles.type = "BUSINESS_HOURS"`.
- `periodMode = "MONTHLY"` ou `FIXED_RANGE`.
- regra de dias úteis: segunda a sexta.
- horário: `08:00` a `18:00`.
- intervalo: 2 horas de almoço.
- `schedule_assignments.assignmentType = "BUSINESS_DAY"`.
- `breakStartDateTime` e `breakEndDateTime` registram o intervalo quando o
  dia é materializado em assignment.

Exemplo:

```json
{
  "id": "profile-administrativo-08-18",
  "teamId": "administrativo-exemplo",
  "name": "Administrativo 08:00-18:00",
  "type": "BUSINESS_HOURS",
  "periodMode": "MONTHLY",
  "description": "Segunda a sexta, 08:00-18:00, com 2h de almoço",
  "uiConfig": {
    "showActivityCodeCard": false,
    "showRoleLabel": true,
    "activityCardTitle": "Atividade do dia"
  },
  "active": true
}
```

Assignment de um dia útil:

```json
{
  "id": "assignment-admin-2026-08-03",
  "teamId": "administrativo-exemplo",
  "periodId": "period-admin-2026-08",
  "scheduleProfileId": "profile-administrativo-08-18",
  "memberId": "maria-admin",
  "scaleName": "Maria",
  "date": "2026-08-03",
  "assignmentType": "BUSINESS_DAY",
  "startDateTime": "2026-08-03T08:00:00",
  "endDateTime": "2026-08-03T18:00:00",
  "breakStartDateTime": "2026-08-03T12:00:00",
  "breakEndDateTime": "2026-08-03T14:00:00",
  "dailyHours": 8.0
}
```

## 22. Como o dashboard deve gravar no futuro

O dashboard universal futuro deve ser capaz de:

1. Cadastrar organização.
2. Cadastrar unidade organizacional.
3. Cadastrar equipe.
4. Cadastrar membro.
5. Vincular membro à equipe.
6. Definir cargo/função visível no app.
7. Definir tipo de escala da equipe.
8. Definir se o card de atividade aparece.
9. Cadastrar códigos de atividade por equipe/perfil.
10. Importar Excel conforme layout da equipe.
11. Pré-visualizar antes de publicar.
12. Publicar período de escala.
13. Registrar import_job.
14. Registrar source_file.
15. Registrar schedule_change_events.

Gravação futura recomendada:

- criar ou atualizar `organizations`, `org_units`, `teams`, `members`,
  `member_team_memberships`, `roles`, `schedule_profiles`,
  `shift_templates` e `activity_codes` como dados de cadastro;
- ao importar, criar `source_files` e `import_jobs`;
- ao publicar, criar `schedule_periods` e `schedule_assignments` ou
  `oncall_periods` e `oncall_assignments`;
- ao corrigir depois de publicado, registrar `schedule_change_events`.

## 23. Como o app Escala ICI deve ler no futuro

O app futuro deve ser capaz de:

1. Identificar o usuário logado.
2. Buscar os memberships ativos.
3. Ver quais equipes o usuário pertence.
4. Se houver mais de uma equipe, permitir selecionar equipe.
5. Buscar o scheduleProfile da equipe.
6. Buscar o período ativo.
7. Buscar assignments do membro.
8. Buscar activity_codes apenas daquela equipe/perfil.
9. Renderizar cards conforme ScheduleUiConfig.
10. Não mostrar M1/M2/M3/M4 fora do N1.
11. Mostrar cargo/função se habilitado (ex.: "Analista: Leonardo", "Técnico: João").
12. Manter fallback local/importado enquanto Firebase universal não estiver conectado.

Fluxo de leitura recomendado:

```text
usuário logado
-> members por e-mail
-> member_team_memberships ativos
-> equipe selecionada/preferida
-> schedule_profiles da equipe
-> schedule_periods ativo
-> schedule_assignments do membro/período
-> shift_templates ou activity_codes conforme perfil
-> renderização controlada por ScheduleUiConfig
```

## 24. Estratégia de migração

A migração deve ser incremental:

1. **Documentar schema universal**: esta FASE 12c, sem deploy.
2. **Modelos e lacunas Kotlin**: alinhar valores faltantes como
   `OrgUnitType.SUPERVISION` em fase futura de código.
3. **Dashboard de cadastro**: FASE 12d, criando organização, unidades,
   equipes e membros sem mexer na publicação real.
4. **Dashboard de perfis/códigos**: FASE 12e, criando tipos de escala,
   `ScheduleUiConfig` e `activity_codes` por equipe/perfil.
5. **Parser/importador por layout**: fase futura para N1 e outros layouts,
   sem alterar parsers existentes do SOC/Plantão COSI sem aprovação.
6. **Publicação controlada**: criar períodos e assignments em ambiente
   validado antes de ligar o app.
7. **Leitura no app**: app passa a ler Firestore universal com fallback
   local/importado.
8. **Auditoria e permissões reais**: endurecer regras e registrar eventos
   quando dashboard editar dados publicados.

Durante toda a migração:

- manter coleções antigas;
- manter campos antigos;
- preencher campos legados quando necessário;
- validar dados por equipe/perfil;
- nunca fazer o app antigo depender de coleção nova sem fallback.

## 25. Compatibilidade com EscalaSOC

O app Android antigo continua funcionando sem mudança nesta fase.

Compatibilidade obrigatória:

- `teams` continua existindo.
- `members` continua existindo.
- `work_patterns` continua existindo.
- `shift_definitions` continua existindo.
- `schedule_periods` continua existindo.
- `schedule_assignments` continua existindo.
- `oncall_periods` continua existindo.
- `oncall_assignments` continua existindo.
- `source_files` continua existindo.
- `import_jobs` continua existindo.
- `members.teamId` não é removido.
- `schedule_assignments.shiftId` não é removido.
- `shift_definitions` não é renomeada nesta fase.
- Firebase Rules não são alteradas nesta fase.
- Nenhuma tela passa a depender de `organizations`, `org_units`,
  `schedule_profiles` ou `activity_codes` nesta fase.

Os campos universais devem ser vistos como aditivos. O app antigo pode
ignorá-los até que uma fase futura implemente leitura explícita.

## 26. Compatibilidade com Escala ICI KMP/PWA

O app novo KMP/PWA já tem modelos Kotlin puros da FASE 12b/12b-2 que
espelham esta direção:

- `Organization` e `OrgUnit` para organização e árvore.
- `Role` e `formatMemberWithRole()` para cargo/função visível.
- `MemberTeamMembership` para vínculo pessoa-equipe.
- `ScheduleProfile` e `ScheduleUiConfig` para tipo de escala e UI.
- `ActivityCode` para códigos por equipe/perfil.
- `BusinessHoursRule` e `TwelveByThirtySixRule` para tipos futuros.

Também existem modelos de domínio e importação (`SchedulePeriod`,
`ScheduleAssignment`, `OnCallPeriod`, `OnCallAssignment`,
`SourceFileRecord`, `ImportJob`) que servem como base para os exemplos JSON.

A compatibilidade ainda não significa conexão real com Firestore universal.
O KMP/PWA deve continuar usando seus dados locais/importados enquanto a fase
de leitura Firebase universal não existir.

Lacuna para fase futura: adicionar `SUPERVISION` em `OrgUnitType` para
representar a Supervisão de Service Desk sem usar um tipo aproximado.

## 27. O que fica para a FASE 12d

FASE 12d deve tratar do dashboard universal de cadastro básico:

- cadastrar organização;
- cadastrar unidades organizacionais;
- cadastrar siglas;
- representar a árvore correta SOC e N1;
- adicionar suporte de código a `OrgUnitType.SUPERVISION`, se a fase de
  código for executada junto;
- cadastrar equipes;
- vincular equipe a `orgUnitId`;
- cadastrar membros;
- criar `member_team_memberships`;
- cadastrar funções/cargos visíveis;
- validar que N1 não fica sob GEDSI/COSI;
- validar que SOC continua sob COSI.

FASE 12d ainda não precisa resolver importação de planilhas nem publicação de
escala.

## 28. O que fica para a FASE 12e

FASE 12e deve tratar do dashboard de tipos de escala e códigos:

- cadastrar `schedule_profiles`;
- escolher `type` e `periodMode` por equipe;
- configurar `ScheduleUiConfig`;
- definir se o card de atividade aparece;
- cadastrar `shift_templates`/`shift_definitions` por equipe quando o perfil
  for de turnos;
- cadastrar `activity_codes` por equipe/perfil quando o perfil for de
  códigos;
- impedir códigos N1 em SOC/COSI/GEDSI;
- validar unicidade de `(teamId, scheduleProfileId, code)`;
- preparar perfis para 12x36 e horário comercial;
- não publicar escala real ainda, salvo fase futura aprovada.

## 29. Checklist de validação

- [ ] O documento tem exatamente 29 seções `##` na ordem solicitada.
- [ ] O objetivo deixa claro que a FASE 12c é só documentação/schema.
- [ ] O estado atual lista as coleções reais já existentes em produção.
- [ ] O texto afirma que a regra é estender, não substituir.
- [ ] A hierarquia SOC/GEDSI/COSI está completa.
- [ ] A hierarquia N1/GST/CCS/SD está completa.
- [ ] O N1 não aparece como filho de GEDSI, COSI ou SOC.
- [ ] A lacuna `OrgUnitType.SUPERVISION` está documentada.
- [ ] As 18 coleções universais estão listadas.
- [ ] Cada coleção tem categoria: preservada, estendida, nova ou futura.
- [ ] Cada coleção tem campos sugeridos.
- [ ] Cada coleção tem exemplo JSON.
- [ ] `organizations` contém o exemplo do ICI.
- [ ] `org_units` contém GEDSI, COSI, GST, CCS e SD.
- [ ] `teams` contém SOC e N1.
- [ ] `schedule_profiles` contém SOC e N1.
- [ ] `activity_codes` contém o exemplo `n1-m1`.
- [ ] Memberships SOC e N1 contêm cargo/função.
- [ ] As regras deixam claro que códigos N1 não aparecem no SOC.
- [ ] `ScheduleUiConfig.showActivityCodeCard` controla o card.
- [ ] Cargo/função visível usa `Role.roleShortName`/`roleDisplayName` e
  `formatMemberWithRole()`.
- [ ] SOC 6x1 por turnos está representado por `shift_templates`.
- [ ] N1 6x1 por códigos está representado por `activity_codes`.
- [ ] Plantão COSI está representado por `oncall_periods` e
  `oncall_assignments`.
- [ ] 12x36 não exige coleção nova.
- [ ] Segunda a sexta 08:00-18:00 com 2h de almoço não exige coleção nova.
- [ ] O dashboard futuro tem as 15 capacidades pedidas.
- [ ] O app futuro tem as 12 capacidades pedidas.
- [ ] A compatibilidade com EscalaSOC e Escala ICI KMP/PWA está explícita.

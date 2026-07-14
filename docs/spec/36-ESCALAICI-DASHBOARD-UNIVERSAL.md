# 36 — EscalaICI Dashboard Universal

**Fase:** 12d/12e — spec-only, planejamento de dashboard.
**Status:** PROPOSTA. Nenhum código React, Kotlin, Gradle, Firebase Rules,
dashboard real, script de release ou dado de produção é alterado por este
documento.

> Este documento continua as specs
> `34-ESCALAICI-UNIVERSAL-SETORES-E-TIPOS-DE-ESCALA.md` e
> `35-ESCALAICI-FIRESTORE-UNIVERSAL.md`. A regra é a mesma: o modelo
> universal é aditivo, preserva o app Android antigo e não transforma proposta
> futura em implementação já existente.

## 1. Objetivo

Definir como um dashboard web universal deve administrar organização,
unidades organizacionais, equipes, membros, vínculos, cargos/funções, perfis
de escala, códigos de atividade, importações, pré-visualização, publicação e
histórico de alterações usando o schema Firestore universal da spec 35.

O dashboard React citado nas specs 24 e 25 já existe, mas hoje ele é limitado:
foi criado para editar/importar uma escala em formato próprio e ainda não usa
as 18 coleções universais. Esta spec descreve como generalizar esse dashboard
no futuro, sem afirmar que essa generalização já foi implementada.

## 2. Estado real hoje

O que existe hoje, conforme `24-DASHBOARD-ESCALA-ICI-SIMPLES-FREE.md` e
`25-DASHBOARD-EXISTENTE-AUDITORIA-ADAPTACAO.md`:

| Área | Estado real atual |
|---|---|
| Stack | React/Vite/TypeScript, Tailwind/shadcn, Firebase SDK Web, SheetJS. |
| Modo demo | Funciona sem `.env`, com dados em `localStorage`. |
| Login | Existe login Microsoft via Firebase Auth, mas o fluxo auditado dependia de `confirmCoordinatorAccess`, uma Cloud Function antiga. |
| Dados | Usa coleção legada `escalas`, não `schedule_periods`/`schedule_assignments`. |
| Import/export | Lê e grava `.xls` no layout SOC com abas `Escala` e `Escalistas`. |
| Editor | Tem lista de escalas, grid mensal, drag-and-drop e alertas. |
| Cadastros universais | Não há CRUD real de `organizations`, `org_units`, `member_team_memberships`, `roles`, `schedule_profiles` ou `activity_codes`. |

O que já existe no app Android oficial, mas não é o dashboard universal desta
spec: o app tem modelos reais para `teams`, `members`, `schedule_periods`,
`schedule_assignments`, `oncall_periods`, `oncall_assignments`,
`source_files` e `import_jobs`, além de preview de importação com
`PREVIEW_READY` e publicação posterior. Esta spec reaproveita esse contrato
como referência, mas não muda o app nem o dashboard real.

## 3. Base de dados-alvo

O dashboard universal deve ler e escrever o schema da spec 35:

| Categoria | Coleções |
|---|---|
| Organização | `organizations`, `org_units`, `teams` |
| Pessoas e funções | `members`, `member_team_memberships`, `roles` |
| Configuração de escala | `schedule_profiles`, `shift_templates`, `activity_codes` |
| Escala publicada | `schedule_periods`, `schedule_assignments` |
| Plantão | `oncall_periods`, `oncall_assignments` |
| Importação | `source_files`, `import_jobs` |
| Auditoria e acesso | `schedule_change_events`, `dashboard_permissions`, `app_user_preferences` |

Observação de compatibilidade: `shift_templates` é o nome universal usado na
spec 35. A coleção real atual do app antigo é `shift_definitions`. Uma fase
de implementação deve decidir se mantém uma camada de mapeamento ou preserva
o nome real, sem renomear dados em produção silenciosamente.

## 4. Cadastro organizacional

O dashboard deve permitir cadastrar a organização e a árvore de
`org_units`. Para o cenário atual, existe uma organização principal:

```json
{
  "id": "ici",
  "name": "Instituto das Cidades Inteligentes",
  "acronym": "ICI",
  "active": true
}
```

As duas árvores obrigatórias são paralelas e separadas. Ambas descem da
Diretoria de Infraestrutura e Operações, mas uma não é filha da outra.

### 4.1 Ramo SOC/GEDSI/COSI

```text
Diretor de Infraestrutura e Operações
└─ Gerente de Data Center e Segurança da Informação (GEDSI)
   └─ Coordenador de Segurança da Informação (COSI)
      └─ Analista de SOC (equipe "SOC")
```

Exemplo de equipe:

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

### 4.2 Ramo N1/GST/CCS/SD

```text
Diretor de Infraestrutura e Operações
└─ Gerente de Suporte Técnico (GST)
   └─ Coordenador de Central de Serviços (CCS)
      └─ Supervisor de Service Desk (SD)
         └─ Técnico de TI (equipe "N1"/"Técnicos de TI N1")
```

Exemplo de equipe:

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

Regra obrigatória: o dashboard não pode permitir que `n1-service-desk` seja
cadastrado sob GEDSI, COSI ou SOC. O N1 pertence ao ramo
GST/CCS/SD.

## 5. Cadastro de equipes, membros e vínculos

No modelo universal, `members.teamId` continua existindo como legado/atalho,
mas a fonte de verdade é `member_team_memberships`.

Fluxo de cadastro recomendado:

1. Criar ou selecionar a `org_unit`.
2. Criar a `team` ligada a `orgUnitId`.
3. Criar ou localizar o `member`.
4. Criar o `role` quando a função ainda não existir.
5. Criar `member_team_memberships` com `memberId`, `teamId`, `roleId`,
   vigência e `isPrimary`.

Exemplo de vínculo SOC:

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

Exemplo de vínculo N1:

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

O dashboard deve mostrar quando uma pessoa possui mais de uma membership
ativa, mas não deve inventar uma hierarquia entre as equipes. Equipes múltiplas
são múltiplos vínculos, não herança organizacional.

## 6. Perfis de escala

Cada equipe deve ter pelo menos um `schedule_profile` ativo. O perfil define
o tipo estrutural da escala, o modo de período e a configuração de UI.

| Perfil | Equipe | `type` | `periodMode` | Card de atividade |
|---|---|---|---|---|
| `profile-soc-6x1-turnos` | `soc` | `ROTATING_6X1` | `DAY_26_TO_25` | Não |
| `profile-n1-matrix` | `n1-service-desk` | `MATRIX_6X1` | `MONTHLY` | Sim |
| Futuro 12x36 | Equipe futura | `TWELVE_BY_THIRTY_SIX` | `MONTHLY` ou `FIXED_RANGE` | Conforme perfil |
| Futuro comercial | Equipe futura | `BUSINESS_HOURS` | `MONTHLY` ou `FIXED_RANGE` | Conforme perfil |

Exemplo SOC:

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

Exemplo N1:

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

## 7. Turnos e códigos de atividade

Perfis de turnos usam `shift_templates`/`shift_definitions`. O SOC usa turnos
como Madrugada, Manhã, Tarde e Noite, com horários e `crossesMidnight`.

Perfis de matriz por códigos usam `activity_codes`. O N1 usa códigos próprios
como `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` e `AUS`. Esses códigos
são exclusivos da equipe N1 no contexto atual.

Exemplo de código N1:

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

Não deve existir exemplo, seed, tela ou validação que cadastre `M1`, `M2`,
`M3`, `M4`, `E`, `G`, `T`, `F`, `X` ou `AUS` para `teamId = "soc"` ou para
qualquer unidade GEDSI/COSI.

## 8. Validações obrigatórias

O dashboard precisa validar antes de gravar e a camada de escrita precisa
validar de novo. Validação só de UI não é suficiente.

| Regra | Momento | Resultado esperado |
|---|---|---|
| `org_units.parentId` mantém N1 sob GST/CCS/SD | Cadastro de unidade/equipe | Impedir N1 sob GEDSI/COSI/SOC. |
| `activity_codes.teamId` e `scheduleProfileId` são obrigatórios | Cadastro de código | Impedir vocabulário global solto. |
| `(teamId, scheduleProfileId, code)` é único | Cadastro/edição de código | Impedir duplicidade no mesmo perfil. |
| Códigos N1 não são aceitos fora do N1 | Cadastro/importação | Bloquear `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X`, `AUS` fora de `n1-service-desk`. |
| Perfil `MATRIX_6X1` exige códigos cadastrados | Publicação | Impedir publicar assignment com `activityCodeId` inexistente. |
| Perfil `ROTATING_6X1` usa turno | Publicação | Impedir assignment SOC com `activityCodeId` N1. |
| Membership ativa exige `memberId` e `teamId` válidos | Cadastro de vínculo | Evitar membro órfão ou equipe inexistente. |
| Publicação exige preview sem erros críticos | Publicação | Manter período como rascunho se houver erro. |

Regra de unicidade lógica recomendada para `activity_codes`:

```text
unique(teamId, scheduleProfileId, code)
```

No Firestore, essa unicidade pode exigir documento com ID derivado, consulta
prévia transacional, Cloud Function ou regra equivalente na fase de
implementação. Esta spec não escolhe a técnica.

## 9. Importação, preview e publicação

A importação de Excel por layout é detalhada na spec 37. O dashboard universal
só precisa seguir o contrato:

1. Selecionar equipe e `schedule_profile`.
2. Escolher o layout de parser associado ao perfil.
3. Enviar arquivo `.xls`/`.xlsx` para leitura.
4. Gerar preview em memória com `schedule_periods`/`schedule_assignments` ou
   `oncall_periods`/`oncall_assignments`.
5. Registrar `source_files` e `import_jobs`.
6. Gravar preview com `active = false` e `status = "PREVIEW_READY"`.
7. Exibir diferenças, erros, avisos e contagens.
8. Publicar manualmente, desativando outros períodos ativos da mesma equipe
   quando aplicável.

O app Android oficial já tem conceito real de preview: `ScheduleImportPreviewWriter`
salva período e assignments como rascunho (`active = false`,
`publishedAt = null`) e marca `import_jobs.status = PREVIEW_READY`. A
publicação real é feita depois por `SchedulePublishService`, que ativa o
período e marca `PUBLISHED`. O dashboard universal deve preservar esse padrão.

Exemplo de job futuro para N1:

```json
{
  "id": "import-n1-agosto-2026",
  "teamId": "n1-service-desk",
  "scheduleProfileId": "profile-n1-matrix",
  "sourceFileId": "source-n1-agosto-2026",
  "importType": "SCALE",
  "layoutType": "N1_CODE_MATRIX",
  "status": "PREVIEW_READY",
  "warnings": [],
  "errors": [],
  "createdAssignmentsCount": 620,
  "createdBy": "supervisor.sd@ici.curitiba.org.br"
}
```

## 10. Histórico de alterações

Toda alteração pós-publicação deve gerar `schedule_change_events`. O objetivo
é responder quem mudou, quando mudou e qual era o valor anterior.

Eventos mínimos:

| `eventType` | Quando gerar |
|---|---|
| `PUBLISHED` | Ao publicar um período de escala ou plantão. |
| `UPDATED` | Ao corrigir manualmente um assignment publicado. |
| `SWAPPED` | Ao aprovar troca entre pessoas, quando o fluxo existir para a equipe. |
| `CANCELLED` | Ao cancelar um assignment ou plantão publicado. |
| `REIMPORTED` | Ao substituir dados por nova importação. |

Exemplo:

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

## 11. Permissões do dashboard

Permissões devem usar `dashboard_permissions`, com escopo por organização,
unidade organizacional ou equipe. O catálogo detalhado de papéis será
especificado na futura spec 39; este documento só fixa as visões necessárias.

| Visão | Escopo típico | Pode fazer |
|---|---|---|
| Admin | `ORGANIZATION` | Ver e administrar todas as unidades/equipes autorizadas, conceder permissões, configurar perfis e publicar. |
| Coordenador/Gestor | `ORG_UNIT` | Ver unidades/equipes sob seu escopo, administrar membros/perfis e importar/publicar quando permitido. |
| Visão por setor/equipe | `TEAM` | Ver e editar apenas a equipe autorizada, conforme permissões explícitas. |

Exemplo N1:

```json
{
  "id": "permission-supervisor-sd-n1",
  "principalEmail": "supervisor.sd@ici.curitiba.org.br",
  "scopeType": "TEAM",
  "organizationId": "ici",
  "orgUnitId": "supervisao-service-desk",
  "teamId": "n1-service-desk",
  "permissions": ["READ", "EDIT_MEMBERS", "EDIT_PROFILES", "IMPORT", "PUBLISH"],
  "active": true
}
```

O dashboard não deve reutilizar a regra antiga de coordenador global via
Cloud Function `confirmCoordinatorAccess`. O acesso universal é por escopo e
por permissão explícita.

## 12. Como impedir códigos N1 fora do N1

A proteção deve existir em três camadas:

1. **UI:** quando a equipe selecionada não é `n1-service-desk` com perfil
   `profile-n1-matrix`, a tela não oferece os códigos `M1`, `M2`, `M3`,
   `M4`, `E`, `G`, `T`, `F`, `X` ou `AUS`.
2. **Serviço/repositório de escrita:** qualquer tentativa de gravar esses
   códigos com outro `teamId` ou outro `scheduleProfileId` falha.
3. **Consulta e renderização:** telas do app e do dashboard sempre buscam
   `activity_codes` por `teamId` + `scheduleProfileId`, nunca por `code`
   isolado.

Consulta correta:

```text
activity_codes
where teamId == equipeSelecionada
where scheduleProfileId == perfilSelecionado
where active == true
```

Consulta incorreta:

```text
activity_codes
where code == "M1"
```

A segunda forma é proibida porque permite que um código N1 vaze para outra
equipe só por ter o mesmo texto.

## 13. Configuração do card de atividade e cargo

O dashboard deve editar `schedule_profiles.uiConfig`, não hardcodar a UI por
equipe.

Campos:

| Campo | Efeito |
|---|---|
| `showActivityCodeCard` | Mostra ou oculta o card de atividade/código. |
| `showRoleLabel` | Mostra ou oculta o cargo/função antes do nome. |
| `activityCardTitle` | Título do card quando ele aparece. |

Regra de exibição de cargo/função:

```kotlin
formatMemberWithRole(
    memberDisplayName = "Leonardo",
    role = roleAnalistaSoc,
    showRoleLabel = true
) // "Analista: Leonardo"
```

Para N1:

```kotlin
formatMemberWithRole(
    memberDisplayName = "João",
    role = roleTecnicoTi,
    showRoleLabel = true
) // "Técnico: João"
```

A função pura `formatMemberWithRole()` já existe no KMP lab. O dashboard
futuro deve apenas permitir cadastrar `Role.roleShortName` e
`Role.roleDisplayName` e configurar `showRoleLabel`.

## 14. Dado real hoje vs. proposta futura

| Item | Real hoje | Proposta futura nesta spec |
|---|---|---|
| Dashboard React/Vite | Existe, auditado nas specs 24/25. | Adaptar para schema universal. |
| Coleção `escalas` | Existe no dashboard auditado. | Substituir por `schedule_periods`/`schedule_assignments` no dashboard universal. |
| `teams`/`members` no app Android | Existem em produção. | Estender com `orgUnitId` e memberships. |
| `member_team_memberships` | Não implementado no app antigo. | Fonte universal de pessoa-equipe-função. |
| `schedule_profiles` | Existe como modelo puro no KMP lab. | Persistir no Firestore e editar no dashboard. |
| `activity_codes` | Existe como modelo puro no KMP lab. | Persistir por equipe/perfil, especialmente N1. |
| Preview/import jobs | Existe no app Android oficial. | Reutilizar o padrão no dashboard universal. |
| `schedule_change_events` | Proposta futura. | Registrar histórico de alterações. |
| `dashboard_permissions` | Proposta futura. | Controlar visão de admin, coordenador e setor. |

## 15. Lacunas e inconsistências conhecidas

- `OrgUnitType.SUPERVISION` é exigido pela spec 35 para representar a
  Supervisão de Service Desk, mas ainda não existe no enum Kotlin do KMP lab
  lido nesta fase. A implementação futura precisa corrigir isso.
- `shift_templates` é o vocabulário universal, mas o app antigo usa
  `shift_definitions`. Não renomear coleção real sem fase específica.
- O dashboard auditado usa coleção `escalas` e vocabulário próprio. Ele não
  deve ser tratado como já compatível com o schema universal.
- A futura spec 39 deve detalhar o catálogo final de papéis e permissões. Esta
  spec só reserva `dashboard_permissions` e as visões necessárias.
- O significado operacional exato de `M1`/`M2`/`M3`/`M4` ainda precisa ser
  confirmado com o responsável do N1 antes de cadastrar labels reais.

## 16. Checklist de validação

- [ ] O dashboard cadastra `organizations` e `org_units`.
- [ ] GEDSI/COSI/SOC está no ramo de Segurança da Informação.
- [ ] GST/CCS/SD/N1 está em ramo separado, fora de GEDSI/COSI/SOC.
- [ ] Equipes usam `teams.orgUnitId`.
- [ ] Pessoas usam `members` e `member_team_memberships`.
- [ ] Cargos/funções usam `roles.roleShortName` e `roleDisplayName`.
- [ ] Perfis usam `schedule_profiles.type`, `periodMode` e `uiConfig`.
- [ ] Códigos N1 são cadastrados apenas em `activity_codes` do N1.
- [ ] A chave lógica `(teamId, scheduleProfileId, code)` é única.
- [ ] Importação de Excel é delegada à spec 37.
- [ ] Preview usa `active = false` e `PREVIEW_READY`.
- [ ] Publicação ativa o período e registra `publishedAt`/`publishedBy`.
- [ ] Alterações pós-publicação geram `schedule_change_events`.
- [ ] Permissões usam `dashboard_permissions` e aguardam detalhamento da spec 39.
- [ ] O texto não afirma que o dashboard universal já está implementado.
- [ ] Nenhum exemplo mostra `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X`
  ou `AUS` em SOC, COSI ou GEDSI.

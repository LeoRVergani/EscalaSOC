# 34 — EscalaICI Universal: Setores, Equipes e Tipos de Escala

**Fase:** 12a — spec-only, sem nenhuma mudança de código.
**Status:** PROPOSTA. Nenhuma linha de Kotlin, Gradle, Firebase, dashboard
ou script de release foi tocada para escrever este documento.

> Este documento é **spec-only**, no mesmo espírito de
> `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md` e
> `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`. Nenhuma fase aqui
> descrita autoriza mudança de código, remoção de fluxo existente,
> alteração de Firebase Rules ou publicação de build. As fases de execução
> (12b em diante) precisam ser combinadas e aprovadas uma a uma antes de
> qualquer código ser escrito.

## 0. Contexto e por que este spec existe

O app nasceu como **"Escala SOC"**: uma ferramenta para o time de Analistas
de SOC (Security Operations Center) ver a própria escala 6x1. Com o tempo o
escopo cresceu:

1. **Escala SOC** (analistas de SOC, turnos Madrugada/Manhã/Tarde/Noite).
2. **Segurança da Informação** (SOC + Analistas de Segurança da Informação
   + Plantão COSI, todos dentro da mesma coordenação).
3. **COSI/GEDSI** (o app passou a modelar times dentro da Coordenação de
   Segurança da Informação, subordinada à Gerência de Data Center e
   Segurança da Informação).

Agora existe demanda para o app atender **outros setores do ICI** que não
têm nenhuma relação hierárquica com COSI/GEDSI — o primeiro caso concreto é
o **N1 Service Desk** (Técnicos de TI), e a expectativa é que mais setores
apareçam no futuro. O modelo atual, mesmo já sendo mais genérico do que a
v1 monolítica (ver seção 5), ainda assume implicitamente "existe um único
time, ele é do SOC, os turnos são Madrugada/Manhã/Tarde/Noite". Este spec
propõe como generalizar isso para **organização → setor → equipe →
membro**, com tipos de escala e códigos de atividade configuráveis por
equipe, **sem reescrever o app do zero** e **sem quebrar o que já
funciona** para SOC/COSI hoje.

## 1. Regras desta fase (FASE 12a) — não renegociar

- **Só documentação.** Nenhum arquivo `.kt`, `.gradle`, `.gradle.kts`,
  regra do Firebase, código do dashboard React ou script de
  release/update foi criado ou alterado.
- **Não gerar APK.** Não rodar build, não rodar
  `gerar_update_escalaici_local.sh`, não tocar em nada de
  `dropbox_update_scripts`.
- **Não subir nada ao Dropbox.**
- **Não implementar MSAL.** Login Microsoft real fica fora deste spec por
  completo (é rastreado em `docs/spec/23-FIREBASE-AUTH-MSAL-VIABILIDADE.md`
  e em `EscalaICI-KMP-Lab/docs/PENDENCIAS-EXTERNAS.md`, item 1 — não
  relacionado a este spec).
- **Não alterar `ScaleWorkbookParser.kt`/`PlantaoWorkbookParser.kt`** (app
  real) nem `LabWorkbookParser.kt`/`PlantaoWorkbookParser.kt` (KMP lab) —
  este spec só **descreve** como um parser universal futuro (FASE 12f)
  deveria se encaixar ao lado deles, não implementa nada agora.
- **Não alterar Firebase Rules** — isso é FASE 12c, ainda não autorizada.
- **Não alterar o dashboard** — isso é FASE 12d/12e, ainda não autorizada.
- Único artefato de código-fonte deste spec: este próprio arquivo
  Markdown, mais uma nota curta (link, sem conteúdo novo) em
  `EscalaICI-KMP-Lab/README.md` e `EscalaICI-KMP-Lab/docs/ROADMAP.md` — os
  únicos README/ROADMAP que existem hoje entre os dois repositórios (o
  repositório `EscalaSOC` não tem `README.md` nem `docs/ROADMAP.md` na
  raiz — confirmado por `ls` antes de escrever este spec).

## 2. Hierarquia organizacional do ICI (estado real, informado pelo usuário)

```
Diretor Presidente em Exercício
└─ Diretor de Infraestrutura e Operações
   └─ GEDSI — Gerente de Data Center e Segurança da Informação
      └─ COSI — Coordenador de Segurança da Informação
         ├─ Analistas de SOC              (equipe "SOC")
         ├─ Analistas de Segurança da Informação  (equipe "Segurança da Informação")
         └─ Plantão COSI                  (escala de sobreaviso, não é uma equipe fixa
                                            de pessoas, é um tipo de escala aplicado
                                            a pessoas de uma ou mais equipes acima)
```

E, fora da cadeia GEDSI/COSI, outros setores do ICI com suas próprias
equipes:

```
ICI (organização)
└─ ... (outras diretorias/gerências, não mapeadas neste spec)
   └─ N1 / Service Desk
      └─ Técnicos de TI N1        (equipe "N1")
```

O ponto central: **COSI e N1 não têm relação hierárquica entre si** — as
duas são "folhas" dentro da árvore do ICI, cada uma com sua gerência/
coordenação própria. O modelo de dados não pode assumir que toda equipe
está "dentro do SOC" ou "dentro do COSI" — precisa modelar essa árvore de
forma genérica (ver `org_units` na seção 6).

## 3. Padrões de escala identificados nos arquivos de referência

Arquivos inspecionados (todos em `/home/lvergani/Downloads/`, cópias
também em `EscalaSOC/referencias/escala-real/`): `Escala-SOC-Controle-
Maio.xls`, `Escala-SOC-Controle-Junho.xls`, `Escala-SOC-Controle-Julho.xls`
(+ variante), `Relatorio-PlantaoCOSI.xls`, `Escalas Equipe N1.xls`. Leitura
feita com `xlrd` (os arquivos são `.xls` binário/BIFF, não `.xlsx` —
`openpyxl` não consegue abrir).

### 3.1 SOC — 6x1 por turnos (já suportado hoje)

- Planilha com abas "Escala" e "Escalistas".
- Período de corte **dia 26 até dia 25** do mês seguinte (não é mês
  calendário).
- Turnos fixos: Madrugada, Manhã, Tarde, Noite.
- Nomes de pessoas separados por `/` quando mais de uma pessoa está no
  mesmo turno/dia.
- Notas de férias/folga embutidas nas células.
- Já mapeado por `ScaleWorkbookParser.kt` / `LabWorkbookParser.kt` e pelo
  modelo `WorkPattern(type = SHIFT_6X1)` + `ShiftDefinition` (ver seção 5).

### 3.2 N1 Service Desk — matriz mensal por códigos (novo, ainda não suportado)

Estrutura bem diferente do SOC, encontrada em `Escalas Equipe N1.xls`:

- **Uma aba por mês** (`Janeiro_25`, `Fevereiro_25`, ..., `Janeiro_26`),
  mais abas auxiliares: `On the Job - ATH`, `Controle Feriados`, `Avisos,
  Comunicação e Férias`, `Troca de Pausa`, **`Máscara`** (o gabarito/
  legenda oficial da planilha), `Verif. ago_set_out`, `Cronograma de
  Treinamento`.
- Cada aba de mês é uma **matriz completa do mês**: colunas = dias do mês
  (uma coluna por dia, valor = número serial de data do Excel), linhas =
  colaboradores. Não é uma janela fixa de N linhas como o parser do SOC
  assume — o número de linhas varia por mês/grupo.
- **Múltiplos subgrupos de colaboradores empilhados na mesma aba**,
  separados por linhas em branco (por exemplo: um grupo de horário
  diferenciado "Madrugada", outro "Noite", outro grupo padrão) — cada
  colaborador tem: sequência, matrícula (ex.: `4232`), nome completo, e uma
  **pausa individual** (fração de horário do Excel, ex.: `0.2083...` ≈
  05:00) antes das colunas de dias.
- **Códigos de atividade por dia**, confirmados na aba `Máscara`
  (linhas 40-44, a legenda oficial):
  - `X` = Férias
  - números (`1`–`6` observados) = "Trabalha (dias normais de trabalho)" —
    o número é a sequência/grupo de rodízio, não um turno fixo
  - `AUS` = Ausência (atestado, declaração, falta)
  - `F` = Folga (Cockpit, DSR, banco de horas, aniversário)
  - **`M1`/`M2`/`M3`/`M4`** = atividades específicas da equipe N1
    (observadas nas abas de mês, não documentadas na legenda com esse
    detalhe — precisam ser confirmadas com o responsável da equipe N1
    antes da FASE 12f, mas o padrão já deixa claro que **são códigos que a
    própria equipe define**, não turnos universais como
    Madrugada/Manhã/Tarde/Noite do SOC).
  - Horários diferenciados citados na legenda: "Madrugada (1h às 7h)" e
    "Noite (19h à 1h)" — aplicados a técnicos específicos, não à equipe
    inteira.
  - Pausas coletivas documentadas por horário (ex.: "12:00 - 12:15",
    "12:15 - 12:30", "18:30 - 18:45" — Ginástica Laboral).
- Linhas de resumo ao final de cada mês: "Total escalado", "Total em
  folga", "Total em férias", "Total em monitoramento".
- **Conclusão**: este é o padrão "matriz por códigos" citado pelo usuário
  como tópico de explicação 8 — precisa de `activity_codes` configurável
  por equipe (seção 6.3) e de um `shift_template`/`work_pattern` do tipo
  matriz-de-códigos, distinto do tipo turno-fixo do SOC.

### 3.3 Plantão COSI — intervalos (já suportado hoje)

- Não é uma escala diária normal — é uma lista de **intervalos** de
  sobreaviso.
- Colunas principais: Plantonista Segurança, Data Início, Data Fim.
- Já mapeado por `PlantaoWorkbookParser.kt` e pelo modelo
  `OnCallPeriod`/`OnCallAssignment` (seção 5) — **deve continuar separado**
  de `schedule_periods`/`schedule_assignments`, exatamente como já é hoje.
  O modelo universal (seção 6) não funde plantão com escala normal, só
  generaliza os dois para funcionar com qualquer equipe/setor.

### 3.4 Tipos futuros a prever (ainda sem arquivo de referência real)

Citados pelo usuário como cenários que o modelo precisa suportar sem
mudança de schema, só com novos dados de configuração:

- **12x36**: 12 horas trabalhadas, 36 horas de folga, alternando.
- **Segunda a sexta, fixo**: dias úteis, sem rodízio de fim de semana.
- **8h diárias com intervalo**, ex.: 08:00–18:00 com 2h de almoço.
- Outros modelos de planilha que outros setores possam trazer no futuro,
  ainda desconhecidos hoje.

## 4. Estado atual do modelo de dados (o que já existe em produção)

Antes de propor tabelas novas, é importante deixar registrado que **o app
real já não é totalmente hardcoded em "SOC"** — a FASE 7 (ver
`docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md` §11 e
`docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`) já implementou boa
parte de um modelo genérico, hoje em produção em
`app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/`
(`ScheduleModels.kt`, `ScheduleEnums.kt`, `TeamModels.kt`), com estas
coleções Firestore reais:

`teams`, `members`, `work_patterns`, `shift_definitions`,
`schedule_periods`, `schedule_assignments`, `oncall_periods`,
`oncall_assignments`, `source_files`, `import_jobs`,
`shift_swap_requests`.

Campos relevantes já existentes (não reinventar nomes ao implementar
12b+):

- `Member(memberId, teamId, displayName, scaleName, email, active, roles,
  defaultWorkPatternId, ...)` — note que `teamId` é **singular** hoje
  (um membro pertence a **uma** equipe só). Isso é exatamente a limitação
  que o tópico de explicação 3/6 pede para resolver (seção 6.2,
  `member_team_memberships`).
- `WorkPattern(patternId, teamId, name, type: WorkPatternType, weekdays,
  startTime, endTime, breakStart, breakEnd, dailyHours, locationMode,
  allowedShiftIds, restRules, active, ...)`, com
  `WorkPatternType { SHIFT_6X1, BUSINESS_DAYS_FIXED, HYBRID_BUSINESS_DAYS,
  ON_CALL_ONLY, CUSTOM }` — já prevê `CUSTOM`, mas não prevê "matriz por
  código configurável por equipe" como tipo próprio (o N1 provavelmente
  cai em `CUSTOM` hoje, sem estrutura para os códigos M1-M4).
- `ShiftDefinition(shiftId, teamId, name, shortLabel, startTime, endTime,
  crossesMidnight, colorKey, active, ...)`.
- `SchedulePeriod`/`ScheduleAssignment` com `AssignmentType { WORK_SHIFT,
  BUSINESS_DAY, ON_CALL, OFF, VACATION, ABSENCE, HOLIDAY, NOTE_ONLY }` —
  já cobre Férias/Ausência/Folga do N1 conceitualmene (`VACATION`,
  `ABSENCE`, `OFF`), mas não tem onde guardar "qual código exato da
  planilha original" (`X`, `AUS`, `M1`...) de forma rastreável e
  configurável por equipe.
- `OnCallPeriod`/`OnCallAssignment` — já modela o Plantão COSI como
  intervalo, separado de escala normal.
- `SourceFileRecord`/`ImportJob` — já rastreiam de qual arquivo/importação
  cada dado veio.
- `TeamConfig(teamId, teamName, plantaoLabel, active, approverEmails,
  adminEmails, ...)` — o rótulo do plantão já é configurável por equipe
  (`plantaoLabel`), prova de que o princípio "não hardcodar nome de
  time/rótulo" já existe parcialmente e deve ser seguido no resto do
  modelo.

**Implicação prática**: a FASE 12b (próxima fase de código, fora do escopo
deste spec) não vai "substituir" esse modelo — vai **estender** com as
tabelas/campos que faltam para múltiplos setores e códigos configuráveis,
mantendo os nomes de coleção e campo acima como estão. O KMP lab tem uma
cópia simplificada e um pouco divergente desses modelos em
`DomainModels.kt` (datas como `String`, sem `java.time`, nomes de campo
levemente diferentes, ex. `SchedulePeriod.id` em vez de `periodId`) — a
FASE 12b precisa decidir se alinha o lab ao modelo real ou documenta a
divergência; este spec não decide isso agora.

## 5. Modelo de dados universal proposto

Extensão do modelo da seção 4, não substituição. Tabelas **novas** em
negrito, tabelas **existentes** apenas com o que precisa ser adicionado.

### 5.1 Camada organizacional (nova)

- **`organizations`** — hoje só existiria uma linha: "ICI". Existe para
  não hardcodar o nome da empresa em lugar nenhum, e para o dia (talvez
  nunca) em que o app precise separar dados de mais de uma organização.
  Campos: `orgId, name, acronym ("ICI"), active, createdAt, updatedAt`.
- **`org_units`** — árvore de setores/gerências/coordenações. Cada
  registro aponta pro pai (`parentOrgUnitId`, nulo na raiz), permitindo
  representar a hierarquia da seção 2 sem limite de profundidade fixo.
  Campos: `orgUnitId, orgId, parentOrgUnitId (nullable), name
  ("Gerência de Data Center e Segurança da Informação"), acronym
  ("GEDSI"), kind (ex.: "diretoria" | "gerencia" | "coordenacao" |
  "setor"), active, createdAt, updatedAt`.
  - Exemplo de registros: `GEDSI` (pai: Diretoria de Infra), `COSI` (pai:
    GEDSI), `N1/Service Desk` (pai: outra diretoria, fora do escopo
    mapeado hoje).
- **`teams`** (já existe) — ganha um campo novo `orgUnitId` (FK para
  `org_units`), para saber a qual setor a equipe pertence (ex.: equipe
  "SOC" → `orgUnitId = COSI`; equipe "Técnicos N1" → `orgUnitId =
  N1/Service Desk`). Hoje a equipe já tem `teamId`/`teamName`, só falta
  a referência de setor.

### 5.2 Camada de pessoas e papéis

- **`members`** (já existe) — o campo `teamId` singular passa a ser
  **derivado/legado**: a fonte de verdade de "a quais equipes esta pessoa
  pertence" passa a ser `member_team_memberships` (abaixo). Mantido por
  compatibilidade (apps antigos que só leem `member.teamId` continuam
  funcionando lendo a membership "principal"/ativa mais recente).
- **`member_team_memberships`** (nova) — resolve os tópicos de explicação
  3 e 6 (pessoa vinculada a equipe via vínculo, não presa numa "coleção
  SOC fixa"; suporte a múltiplas equipes por pessoa no futuro). Campos:
  `membershipId, memberId, teamId, role (ver roles abaixo), startDate,
  endDate (nullable = ainda ativo), isPrimary (bool, para saber qual
  equipe mostrar por padrão quando a pessoa tem mais de uma), createdAt,
  updatedAt`.
  - Uma pessoa pode ter N linhas aqui (uma por equipe/período), mas hoje o
    app só precisa que **pelo menos uma** exista e seja `isPrimary`.
- **`roles`** (nova, formaliza o que já é usado como string solta em
  `Member.roles`/`TeamConfig.approverEmails`/`adminEmails`) — catálogo dos
  papéis possíveis, hoje já em uso de fato como
  `system_admin | team_admin | responsible | member` (specs 24/25).
  Campos: `roleKey, name, scope ("global" | "org_unit" | "team"),
  description`. Não é uma mudança de comportamento — é só dar um lugar
  para esses valores existirem como dado, em vez de espalhados em
  `approverEmails`/`adminEmails` de cada `TeamConfig`.

### 5.3 Camada de tipos de escala e códigos (a mais nova, resolve o caso N1)

- **`schedule_profiles`** (nova) — o "tipo de escala" de uma equipe, um
  nível acima de `work_patterns`. Um `schedule_profile` diz **qual
  categoria estrutural** a equipe usa: turno fixo (SOC), matriz por
  código (N1), 12x36, segunda-a-sexta fixo, etc. Campos: `profileId,
  teamId, kind (SHIFT_6X1 | CODE_MATRIX | SHIFT_12X36 |
  BUSINESS_DAYS_FIXED | ON_CALL_INTERVAL | CUSTOM), name, active`.
  - `WorkPatternType` (seção 4) continua existindo para o detalhe fino
    dentro de cada perfil (horários, pausas) — `schedule_profiles.kind`
    só adiciona a categoria de mais alto nível que faltava
    (`CODE_MATRIX`, que hoje cairia genericamente em `CUSTOM`).
- **`shift_templates`** (já existe como `shift_definitions` — só
  renomeado no vocabulário deste spec para bater com o pedido do usuário;
  **não implica renomear a coleção real**, é a mesma coisa) — turnos com
  horário fixo (Madrugada/Manhã/Tarde/Noite do SOC).
- **`activity_codes`** (nova) — resolve diretamente o tópico de
  explicação 12 (códigos por equipe tipo M1-M4). Cada equipe define seus
  próprios códigos, em vez de o app ter um enum fixo. Campos: `codeId,
  teamId, code ("M1", "X", "AUS", "F", "1".."6", ...), label
  ("Monitoramento 1", "Férias", "Ausência", "Folga", ...), assignmentType
  (mapeia para o `AssignmentType` já existente: VACATION, ABSENCE, OFF,
  WORK_SHIFT, NOTE_ONLY...), color, active`.
  - Isso permite a equipe N1 cadastrar `M1`/`M2`/`M3`/`M4` como atividades
    próprias (com nome de verdade, ex. "Monitoramento fila A") sem o app
    precisar saber o que M1-M4 significam de antemão — e o app consegue
    mostrar "fulano está em M1 hoje" só resolvendo `activity_codes` pelo
    `teamId` + código gravado no `schedule_assignments` daquele dia.
  - **Importante**: `M1`/`M2`/`M3`/`M4`/`E`/`G`/`T`/`F`/`X`/`AUS` são
    **exemplos concretos, exclusivos da equipe N1/Service Desk** no
    contexto atual — não pertencem a SOC/COSI/GEDSI. Servem para validar
    que o modelo suporta códigos livres por equipe, não como um vocabulário
    universal que toda equipe deveria usar.
- **Card de atividade configurável por perfil** (detalhado na FASE 12b-2 do
  KMP lab, `ScheduleUiConfig` em `commonMain`) — o app não deve mostrar um
  card fixo de "código de atividade" pra qualquer equipe. Cada
  `schedule_profile` carrega uma configuração de UI própria (equivalente a
  `showActivityCodeCard`, `showRoleLabel`, `activityCardTitle`) que decide,
  por equipe, se esse card aparece e com qual título. SOC (turnos fixos) e
  o perfil Administrativo não habilitam o card; N1 (matriz por código)
  habilita. Essa configuração é dado, não código — nenhuma tela do app
  deveria ter um `if (teamId == "n1")` para decidir mostrar o card.

- **Cargo/função exibido antes do nome** — `roles` (seção 5.2) ganha
  rótulos de exibição (curto e completo, ex. "Técnico"/"Técnico de TI",
  "Analista"/"Analista de Segurança da Informação") para compor um texto
  tipo "Técnico: Fulano" no card, quando o perfil da equipe habilitar
  (`showRoleLabel`). Sem rótulo próprio cadastrado, cai para o
  nome/sigla padrão do papel — nunca quebra por falta de configuração.

### 5.4 Camada de escala publicada (já existe, ganha campos de rastreio de código)

- **`schedule_periods`** (já existe) — sem mudança estrutural, só passa a
  referenciar `schedule_profiles.profileId` opcionalmente.
- **`schedule_assignments`** (já existe) — ganha um campo novo opcional
  `activityCodeId` (FK para `activity_codes`), para gravar exatamente qual
  código da planilha original gerou aquele dia (`M1`, `X`, `3`, ...),
  além do `assignmentType` genérico que já existe. Isso é o que permite
  "o app mostrar se o técnico está em M1/M2/M3/M4" (tópico 12) sem
  hardcoding.
- **`oncall_periods` / `oncall_assignments`** (já existem) — sem mudança,
  continuam representando o Plantão COSI (e qualquer futuro plantão de
  outro setor) como intervalos, separado de escala normal, exatamente
  como o usuário pediu para preservar.

### 5.5 Camada de importação e auditoria

- **`source_files` / `import_jobs`** (já existem) — sem mudança
  estrutural; um `import_job` de N1 vai gerar `schedule_assignments` com
  `activityCodeId` preenchido, um `import_job` de SOC continua gerando
  `schedule_assignments` com `shiftId` preenchido — o mesmo pipeline serve
  para os dois formatos porque o "formato de origem" (planilha SOC vs.
  planilha N1) é resolvido no **parser** (FASE 12f), não no schema.
- **`schedule_change_events`** (nova) — log de auditoria de mudanças
  manuais/trocas em cima de um `schedule_assignment` já publicado (hoje
  isso existe parcialmente só para trocas de escala do SOC, em
  `shift_swap_requests` — spec 10-19). Generaliza esse conceito para
  qualquer equipe/setor: toda alteração pós-publicação (troca, correção,
  cancelamento) vira um evento aqui, com `eventId, teamId, assignmentId,
  eventType (CREATED | EDITED | SWAPPED | CANCELLED), before, after,
  actorEmail, occurredAt, note`. `shift_swap_requests` continua existindo
  como está (é um fluxo de aprovação específico do SOC, spec 10-19) — este
  spec não mexe nele, só propõe que fluxos de troca de outras equipes no
  futuro também alimentem `schedule_change_events` para haver um único
  histórico consultável.

### 5.6 Resumo — tabelas citadas na tarefa e onde cada uma cai

| Tabela pedida pelo usuário | Situação |
|---|---|
| `organizations` | nova (seção 5.1) |
| `org_units` | nova (seção 5.1) |
| `teams` | já existe, ganha `orgUnitId` |
| `members` | já existe, `teamId` vira legado/derivado |
| `member_team_memberships` | nova (seção 5.2) |
| `roles` | nova, formaliza valores já usados como string |
| `schedule_profiles` | nova (seção 5.3), acima de `work_patterns` |
| `shift_templates` | já existe (`shift_definitions`) |
| `activity_codes` | nova (seção 5.3) |
| `schedule_periods` | já existe |
| `schedule_assignments` | já existe, ganha `activityCodeId` |
| `oncall_periods` | já existe |
| `oncall_assignments` | já existe |
| `import_jobs` | já existe |
| `source_files` | já existe |
| `schedule_change_events` | nova (seção 5.5) |

## 6. Os 15 tópicos de explicação

1. **Diferença entre organização, unidade, setor, equipe e membro.**
   `organizations` é o nível mais alto (ICI). `org_units` é a árvore de
   diretorias/gerências/coordenações/setores (GEDSI, COSI, N1/Service
   Desk) — "setor" e "unidade" são o mesmo conceito neste modelo,
   representado por `org_units`, só variando o campo `kind`. `teams` é o
   grupo de pessoas que efetivamente tem uma escala (SOC, Segurança da
   Informação, Técnicos N1) — sempre pertence a um `org_unit`. `members`
   são as pessoas, que se ligam a uma ou mais `teams` via
   `member_team_memberships`.

2. **Como cadastrar siglas como ICI, GEDSI, COSI, SOC, N1.** Cada sigla
   vira o campo `acronym` de um registro em `organizations` (ICI) ou
   `org_units` (GEDSI, COSI, N1) — nunca uma string fixa no código. "SOC"
   não é uma sigla de setor neste modelo, é o `name`/`teamId` de uma
   `team` dentro do `org_unit` COSI.

3. **Por que uma pessoa deve se ligar a uma equipe via membership, e não
   ficar presa numa "coleção SOC fixa".** Porque a mesma pessoa pode mudar
   de equipe, ter passagem por mais de uma, ou (no futuro) atuar em duas
   equipes ao mesmo tempo — um vínculo (`member_team_memberships`) com
   `startDate`/`endDate` representa isso; um campo fixo `member.teamId`
   travado não representa. `member.teamId` continua existindo só como
   atalho de leitura para o caso comum (uma pessoa, uma equipe).

4. **Como o dashboard deve cadastrar setores, equipes, membros e tipos de
   escala.** (Não implementado nesta fase — FASE 12d/12e.) O fluxo
   proposto: cadastrar `org_units` primeiro (com pai, se houver),
   cadastrar `teams` apontando para um `org_unit`, cadastrar `members` e
   suas `member_team_memberships`, e por fim cadastrar o
   `schedule_profile` da equipe (que tipo estrutural de escala ela usa) e
   seus `activity_codes` (se for do tipo `CODE_MATRIX`) ou
   `shift_templates` (se for do tipo `SHIFT_6X1`/turno fixo).

5. **Como o app deve descobrir a escala do usuário logado.** Resolver
   `memberId` pelo e-mail logado → buscar `member_team_memberships` ativas
   (`endDate` nulo) → se houver mais de uma, usar a marcada `isPrimary`
   (ou perguntar, ver tópico 6/15) → com o `teamId` resolvido, buscar
   `schedule_assignments`/`oncall_assignments` do período atual para
   aquele `teamId` + `memberId`.

6. **Como suportar múltiplas equipes por usuário no futuro.** O schema já
   suporta (múltiplas linhas em `member_team_memberships`) desde a FASE
   12b. O que falta é **UX** (FASE 12l): uma tela de seleção de equipe
   quando `member_team_memberships` ativas > 1, com a opção de trocar o
   `isPrimary` ou só visualizar temporariamente a escala de outra equipe.

7. **Como representar 6x1 por turnos.** `schedule_profile.kind =
   SHIFT_6X1` → `work_pattern` do mesmo tipo → `shift_templates` fixos
   (Madrugada/Manhã/Tarde/Noite) → `schedule_assignments.shiftId`
   preenchido por dia. Exatamente o modelo já em produção para o SOC hoje
   (seção 4), sem mudança.

8. **Como representar 6x1 tipo matriz por códigos.** `schedule_profile.kind
   = CODE_MATRIX` → a equipe cadastra seus próprios `activity_codes`
   (números 1-6 para rodízio, `X`/`F`/`AUS`/`M1`-`M4` para o resto, como
   no caso real do N1, seção 3.2) → `schedule_assignments.activityCodeId`
   preenchido por dia, em vez de `shiftId`. O `assignmentType` genérico
   (`WORK_SHIFT`/`VACATION`/`ABSENCE`/`OFF`) continua sendo preenchido em
   paralelo (derivado do `activity_code.assignmentType`), para que telas
   que só entendem o tipo genérico continuem funcionando sem saber o que
   é "M1".

9. **Como representar 12x36.** Novo `schedule_profile.kind =
   SHIFT_12X36`. Modelado como um `work_pattern` cujo `restRules` (campo
   já existente) descreve o rodízio 12 trabalhadas / 36 de folga —
   estruturalmente é um caso particular de turno fixo (tópico 7), só com
   uma regra de alternância diferente do 6x1. Não precisa de tabela nova,
   só de um novo valor de enum e do preenchimento correto de
   `restRules`.

10. **Como representar segunda-a-sexta 08h-18h com 2h de almoço.**
    `schedule_profile.kind = BUSINESS_DAYS_FIXED` (já existe como
    `WorkPatternType.BUSINESS_DAYS_FIXED`) — `work_pattern.weekdays =
    [SEG..SEX]`, `startTime = 08:00`, `endTime = 18:00`, `breakStart`/
    `breakEnd` = intervalo de almoço. Já suportado pelo modelo atual, sem
    mudança nenhuma — só precisa de dado cadastrado, não de schema novo.

11. **Como representar plantão por intervalo.** Sem mudança:
    `oncall_periods`/`oncall_assignments` já modelam isso como intervalos
    `startDateTime`/`endDateTime`, separados de `schedule_assignments`.
    Qualquer setor novo com plantão (não só COSI) usa a mesma tabela, só
    com `teamId` diferente.

12. **Como lidar com códigos de atividade por equipe (M1, M2, M3, M4).**
    Ver `activity_codes` (seção 5.3/6.8) — cadastrados por `teamId`, nunca
    hardcoded no app. A tela do app resolve o rótulo de exibição
    ("Monitoramento fila A") buscando `activity_codes` pelo
    `teamId`+`code` gravado no `schedule_assignment` do dia.

13. **Como evitar hardcoding de SOC/COSI/N1 dentro do app.** Todo texto
    hoje fixo (nome de time, rótulo de plantão, turnos, códigos) precisa
    vir de `teams`/`org_units`/`schedule_profiles`/`shift_templates`/
    `activity_codes`, nunca de uma string literal no código Kotlin/
    Compose. O precedente já existe (`TeamConfig.plantaoLabel`, seção 4) —
    a FASE 12b generaliza esse mesmo princípio para turnos e códigos.

14. **Como preservar compatibilidade com o que já existe.** Nenhuma
    coleção/campo real listado na seção 4 é removido ou renomeado. Os
    campos novos (`orgUnitId`, `activityCodeId`, etc.) são opcionais/
    aditivos. `member.teamId` continua sendo escrito (derivado da
    membership primária) para qualquer código antigo que ainda leia
    direto dali. O app real (`EscalaSOC`) e o KMP lab continuam
    funcionando durante toda a migração porque cada fase (12b-12l) é
    aditiva — nenhuma fase remove uma coluna/coleção usada por uma tela já
    existente.

15. **Como migrar em fases sem quebrar o app atual.** Ver plano completo
    na seção 7 — a ideia geral é: schema novo primeiro (aditivo, sem
    remover nada) → Firebase/Firestore → dashboard para cadastro →
    dashboard para tipos de escala/códigos → parser do N1 → publicação →
    leitura no app → tipos adicionais (12x36, seg-sex) → seleção de
    equipe. Cada fase é testável e reversível isoladamente antes da
    próxima começar.

## 7. Plano de fases (FASE 12b em diante — nenhuma autorizada ainda)

- **FASE 12b** — criar os modelos universais novos
  (`organizations`, `org_units`, `member_team_memberships`, `roles`,
  `schedule_profiles`, `activity_codes`, `schedule_change_events`) em
  Kotlin `commonMain` do KMP lab (e/ou app real, a decidir na hora),
  aditivos, sem tocar nos modelos existentes.
- **FASE 12c** — estrutura universal correspondente no Firebase/
  Firestore (novas coleções + campos novos opcionais nas coleções
  existentes) e ajuste de Firebase Rules para as novas coleções.
- **FASE 12d** — dashboard: cadastro de setores/`org_units`, siglas,
  equipes e membros (com membership).
- **FASE 12e** — dashboard: cadastro de tipos de escala
  (`schedule_profiles`) e códigos de atividade (`activity_codes`) por
  equipe.
- **FASE 12f** — parser universal de escala tipo N1 (matriz por códigos),
  com preview antes de publicar — parser novo, não altera os existentes.
- **FASE 12g** — publicar escala universal (N1) no banco, gerando
  `schedule_assignments` com `activityCodeId`.
- **FASE 12h** — app lê escala universal por usuário/equipe (resolve
  `member_team_memberships` → `teamId` → assignments).
- **FASE 12i** — suporte a 12x36.
- **FASE 12j** — suporte a segunda-a-sexta 08h-18h com almoço.
- **FASE 12k** — plantão por intervalo no modelo universal (generalizar
  Plantão COSI para qualquer equipe que precise de sobreaviso).
- **FASE 12l** — tela do app para trocar/selecionar equipe quando o
  usuário tem mais de uma `member_team_membership` ativa.

Cada uma dessas fases precisa ser combinada e aprovada individualmente
antes de começar — este spec só documenta a visão de conjunto, não
autoriza a execução de nenhuma delas.

## 8. O que este spec explicitamente NÃO faz

- Não decide se o KMP lab (`DomainModels.kt`) e o app real convergem para
  um único módulo de modelos compartilhado — fica para a FASE 12b decidir.
- Não confirma o significado exato de `M1`/`M2`/`M3`/`M4` da equipe N1 —
  a legenda da aba `Máscara` não detalha esses quatro códigos
  especificamente; isso precisa ser confirmado com o responsável da
  equipe N1 antes da FASE 12f (cadastro real dos `activity_codes`).
- Não modela outros setores além de COSI (SOC, Segurança da Informação,
  Plantão) e N1/Service Desk — os "tipos futuros" (seção 3.4) são
  antecipados no modelo, mas nenhum arquivo real de referência deles foi
  fornecido ainda.

---

**Regras desta tarefa (FASE 12a):** só documentação; nenhum código
Kotlin/Gradle/Firebase/dashboard alterado; nenhum script de release/update
tocado; nenhum APK gerado; nenhum upload ao Dropbox; MSAL não
implementado; nenhum commit fora de documentação.

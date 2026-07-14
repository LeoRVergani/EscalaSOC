# 38 — EscalaICI App: Leitura Universal

**Fase:** 12h — spec-only, planejamento de leitura no app KMP/PWA.
**Status:** PROPOSTA. Nenhum código Kotlin, Compose, Web/Wasm, Firebase,
MSAL, Gradle, dashboard, parser ou script de release é alterado por este
documento.

> Este documento descreve como o app Escala ICI KMP/PWA deve ler o Firestore
> universal no futuro. Hoje esse fluxo universal ainda não está implementado no
> KMP/PWA: o app/lab usa dados mock, importação local de XLS e integrações
> locais/remotas já existentes, como Dropbox. A transição para Firestore
> universal deve ser aditiva e não pode quebrar esses fluxos.

## 1. Objetivo

Definir o fluxo de leitura do app quando o schema universal da spec 35 estiver
disponível:

1. autenticar o usuário;
2. resolver `memberId`;
3. buscar memberships ativas;
4. selecionar equipe quando houver mais de uma;
5. buscar `schedule_profile`, período ativo e assignments;
6. buscar `activity_codes` apenas da equipe/perfil selecionados;
7. renderizar os cards conforme `ScheduleUiConfig`;
8. manter fallback local/importado enquanto a leitura universal não estiver
   ligada.

## 2. Estado real hoje

No KMP lab já existem modelos puros criados em fases anteriores:

| Modelo/função | Estado |
|---|---|
| `Organization`, `OrgUnit` | Existem como modelos puros. |
| `Role` | Existe com `roleShortName` e `roleDisplayName`. |
| `formatMemberWithRole()` | Existe como função pura. |
| `MemberTeamMembership` | Existe como modelo puro. |
| `ScheduleProfile`, `ScheduleUiConfig` | Existem como modelos puros. |
| `ActivityCode` | Existe como modelo puro. |
| `SchedulePeriod`, `ScheduleAssignment` | Existem em modelos de domínio/lab. |
| `OnCallPeriod`, `OnCallAssignment` | Existem em modelos de domínio/lab. |

Isso não significa que o KMP/PWA já leia o Firestore universal. A leitura real
universal por login, membership, equipe, perfil e assignments ainda é proposta
futura.

Lacuna conhecida herdada da spec 35: o enum Kotlin `OrgUnitType` ainda não tem
`SUPERVISION`, necessário para representar a Supervisão de Service Desk no
ramo N1/GST/CCS/SD.

## 3. Fluxo universal de leitura

Fluxo recomendado:

```text
login
-> resolver e-mail/identidade
-> members por e-mail
-> member_team_memberships ativas
-> selecionar equipe
-> teams/{teamId}
-> schedule_profiles/{scheduleProfileId}
-> schedule_periods ativo
-> schedule_assignments do membro/período
-> shift_templates ou activity_codes do teamId + scheduleProfileId
-> renderização por ScheduleUiConfig
```

O app não deve começar buscando códigos, turnos ou períodos globais. A equipe
selecionada é o filtro de segurança e de domínio para todo o resto.

## 4. Login e resolução de `memberId`

Depois do login, o app deve obter a identidade corporativa do usuário. O campo
mais importante para a primeira resolução é o e-mail.

Consulta conceitual:

```text
members
where email == emailDoUsuarioLogado
where active == true
limit 1
```

Resultado esperado:

```json
{
  "id": "lvergani",
  "email": "leonardo.vergani@ici.curitiba.org.br",
  "scaleName": "Leonardo",
  "displayName": "Leonardo Vergani",
  "teamId": "soc",
  "active": true
}
```

`members.teamId` pode ser usado como compatibilidade/atalho, mas não deve ser
a fonte universal de equipe. A fonte de verdade é
`member_team_memberships`.

Se não houver `member` para o e-mail logado, o app deve cair para um estado
controlado: informar que não há cadastro ativo e manter acesso aos dados locais
já disponíveis, quando isso fizer sentido para o ambiente.

## 5. Memberships ativas

Com `memberId` resolvido, o app busca vínculos ativos:

```text
member_team_memberships
where memberId == memberId
where active == true
where endDate == null ou endDate >= hoje
```

Exemplo SOC:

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

Exemplo N1:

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

O app não deve inferir que uma pessoa do N1 está em COSI/GEDSI/SOC. O vínculo
define a equipe; a equipe aponta para sua `org_unit`; e a árvore N1 é separada
do ramo SOC.

## 6. Seleção de equipe

Se existir uma única membership ativa, o app pode selecionar essa equipe
automaticamente.

Se houver mais de uma membership ativa, o app deve mostrar uma UI de seleção
de equipe. Conceito de tela:

| Informação | Fonte |
|---|---|
| Nome da equipe | `teams.displayName` ou `teams.name`. |
| Sigla | `teams.acronym`. |
| Cargo/função | `member_team_memberships.roleShortName` ou `roles.roleShortName`. |
| Ramo organizacional | `teams.orgUnitId` + ancestralidade em `org_units`. |
| Preferência | `app_user_preferences.preferredTeamId`. |

A seleção pode ser temporária ou gravada como preferência:

```json
{
  "id": "preferences-lvergani",
  "userEmail": "leonardo.vergani@ici.curitiba.org.br",
  "memberId": "lvergani",
  "preferredTeamId": "soc",
  "lastSelectedScheduleProfileId": "profile-soc-6x1-turnos",
  "updatedAt": "2026-08-01T09:00:00Z"
}
```

Esta spec não implementa a UI. Ela só define que o fluxo deve existir antes
de o app assumir uma equipe quando houver múltiplas memberships.

## 7. Buscar equipe e perfil de escala

Depois da seleção, o app carrega a equipe:

```text
teams/{teamId}
```

E então o perfil principal:

```text
schedule_profiles/{teams.scheduleProfileId}
```

ou, se o schema final permitir múltiplos perfis ativos por equipe:

```text
schedule_profiles
where teamId == teamId
where active == true
```

Exemplo SOC:

```json
{
  "id": "profile-soc-6x1-turnos",
  "teamId": "soc",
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

O app não deve ter `if (teamId == "n1-service-desk")` para decidir UI. A
decisão vem de `ScheduleUiConfig`.

## 8. Buscar período ativo

Para escala diária:

```text
schedule_periods
where teamId == teamId
where scheduleProfileId == scheduleProfileId
where active == true
```

O app deve escolher o período que contém a data atual ou, se houver mais de um
período ativo por erro de dados, aplicar uma política visível e segura:

1. preferir período que contém hoje;
2. se houver empate, preferir o mais recente por `publishedAt`;
3. registrar warning local;
4. não misturar assignments de períodos diferentes.

Para Plantão COSI ou plantões futuros:

```text
oncall_periods
where teamId == teamId
where active == true
```

Plantão por intervalo continua separado de escala diária. O app pode mostrar
os dois tipos na experiência do usuário, mas não deve fundir
`schedule_assignments` com `oncall_assignments`.

## 9. Buscar assignments do membro

Com período ativo:

```text
schedule_assignments
where teamId == teamId
where periodId == periodId
where memberId == memberId
```

Fallback de compatibilidade quando `memberId` ainda não estiver preenchido em
dados legados:

```text
schedule_assignments
where teamId == teamId
where periodId == periodId
where memberEmail == emailDoUsuarioLogado
```

ou, em último caso controlado:

```text
schedule_assignments
where teamId == teamId
where periodId == periodId
where scaleName == members.scaleName
```

Esse fallback não deve ignorar `teamId` e `periodId`. Mesmo por `scaleName`, a
busca continua restrita à equipe selecionada.

## 10. Buscar `activity_codes` com escopo correto

O app só busca `activity_codes` quando o perfil selecionado usa códigos ou
quando os assignments daquele perfil carregam `activityCodeId`.

Consulta correta:

```text
activity_codes
where teamId == teamId
where scheduleProfileId == scheduleProfileId
where active == true
```

Consulta proibida:

```text
activity_codes
where code in ["M1", "M2", "M3", "M4"]
```

O motivo é simples: o texto do código não é global. `M1` no contexto atual é
N1. SOC, COSI e GEDSI não herdam esse código.

## 11. Renderização por `ScheduleUiConfig`

O app deve renderizar a tela principal a partir de `schedule_profile.uiConfig`.

| Configuração | Comportamento |
|---|---|
| `showActivityCodeCard = false` | Não mostrar card de atividade/código. |
| `showActivityCodeCard = true` | Mostrar card com o código resolvido da equipe/perfil. |
| `showRoleLabel = false` | Mostrar apenas o nome. |
| `showRoleLabel = true` | Mostrar cargo/função antes do nome quando disponível. |
| `activityCardTitle` | Título do card de atividade. |

Regra de cargo/função:

```kotlin
val label = formatMemberWithRole(
    memberDisplayName = member.displayName,
    role = role,
    showRoleLabel = scheduleProfile.uiConfig.showRoleLabel
)
```

Exemplos esperados:

| Equipe | Função | Configuração | Saída |
|---|---|---|---|
| SOC | `Analista` | `showRoleLabel = true` | `Analista: Leonardo` |
| N1 | `Técnico` | `showRoleLabel = true` | `Técnico: João` |
| Qualquer | função ausente | `showRoleLabel = true` | Nome sem quebrar a UI |
| Qualquer | qualquer função | `showRoleLabel = false` | Apenas nome |

`formatMemberWithRole()` já existe no KMP lab como função pura. A leitura
universal futura deve alimentar essa função com dados de `roles` ou snapshots
de `member_team_memberships`.

## 12. Nunca mostrar M1/M2/M3/M4 fora do N1

Regra de renderização:

```text
mostrar código no card somente se:
  assignment.teamId == equipeSelecionada
  assignment.scheduleProfileId == perfilSelecionado
  activityCode.teamId == equipeSelecionada
  activityCode.scheduleProfileId == perfilSelecionado
  scheduleProfile.uiConfig.showActivityCodeCard == true
```

Portanto:

- usuário SOC não busca `activity_codes` do N1;
- usuário SOC não vê `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` ou `AUS`;
- usuário N1 vê códigos N1 apenas quando está visualizando a equipe N1;
- se uma pessoa tiver membership em SOC e N1 no futuro, a troca de equipe muda
  o escopo da consulta; os dados não são misturados.

O card de atividade não deve ser chamado de "card do N1" no código. Ele é um
card genérico controlado por `ScheduleUiConfig`.

## 13. Turnos, códigos e plantões

O app deve diferenciar três leituras:

| Caso | Fonte principal | Renderização |
|---|---|---|
| SOC 6x1 por turnos | `schedule_assignments.shiftId` + `shift_templates`/`shift_definitions` | Turno do dia, horários e descanso. |
| N1 matriz por códigos | `schedule_assignments.activityCodeId` + `activity_codes` | Atividade do dia, se `showActivityCodeCard = true`. |
| Plantão COSI | `oncall_assignments` | Intervalo de sobreaviso com início/fim. |

Um assignment SOC pode ter `activityCodeId = null`; isso é normal. Um
assignment N1 pode ter `shiftId = null`; isso também é normal.

## 14. Offline, cache e fallback

A transição para Firestore universal deve ser aditiva. Enquanto a leitura
universal não estiver conectada ou quando ela falhar, o app deve manter os
fluxos atuais:

- dados mock para demonstração/laboratório;
- XLS local importado;
- cache local da última escala carregada;
- integrações remotas já existentes, como Dropbox, quando disponíveis no app;
- mensagens claras de origem dos dados.

Ordem conceitual de fonte, a ser confirmada em implementação:

```text
Firestore universal válido
-> cache universal da última leitura
-> XLS local/importado
-> Dropbox/remoto legado, quando configurado
-> mock/lab
```

O cache universal deve ser separado por:

- `memberId`;
- `teamId`;
- `scheduleProfileId`;
- `periodId`;
- data de atualização.

Não armazenar uma escala N1 em uma chave só por `memberId`, porque a mesma
pessoa pode ter mais de uma equipe no futuro.

## 15. Estados de erro e fallback

| Falha | Comportamento esperado |
|---|---|
| Sem login | Mostrar fluxo local/mock/importado quando permitido. |
| Login sem `member` | Avisar cadastro não encontrado e preservar dados locais. |
| `member` sem membership ativa | Avisar ausência de vínculo ativo. |
| Múltiplas memberships | Exigir seleção de equipe ou usar preferência válida. |
| Sem período ativo | Mostrar estado vazio da equipe selecionada, sem buscar outra equipe. |
| Código desconhecido | Mostrar fallback textual do `assignment.activityCode` e warning, sem buscar código global. |
| Firestore indisponível | Usar cache ou origem local já existente. |

Nenhum fallback deve trocar SOC por N1, ou N1 por SOC, para "achar dados".

## 16. Android vs. PWA

A lógica de domínio deve ser a mesma, mas há diferenças de plataforma.

| Tema | Android | PWA/Web/Wasm |
|---|---|---|
| Login Microsoft | Tendência a usar MSAL Android/broker ou fluxo nativo. | Tendência a usar MSAL Web, popup ou redirect. |
| Persistência local | Storage local do app, banco/local files conforme implementação. | IndexedDB/localStorage/cache do navegador conforme implementação. |
| Importação XLS | File picker Android e permissões de documento. | `<input type=file>`/File System Access quando disponível. |
| Offline | Cache do app instalado. | Cache do navegador/PWA, sujeito a políticas do browser. |
| Notificações | Pode usar canais Android no futuro. | Depende de suporte PWA e permissão do navegador. |

MSAL Android vs. Web, claims e permissões finas serão detalhados na spec 39.
Esta spec só exige que a identidade resultante seja suficiente para resolver
`members.email` e aplicar `dashboard_permissions`/regras futuras quando
necessário.

## 17. Segurança de leitura

Mesmo sendo leitura no app, o escopo deve ser restrito:

- usuário comum lê apenas suas memberships e seus assignments;
- leituras de equipe inteira exigem papel/permissão futura;
- `activity_codes` só são lidos no escopo da equipe/perfil selecionados;
- rascunhos (`active = false`) não devem aparecer para usuário comum;
- períodos de outra equipe não devem ser buscados como fallback.

As regras finais de acesso e papéis serão detalhadas na spec 39. O fluxo de
leitura desta spec já prepara os filtros necessários.

## 18. Exemplo completo SOC

```text
login: leonardo.vergani@ici.curitiba.org.br
-> members/lvergani
-> membership-lvergani-soc
-> team soc
-> profile-soc-6x1-turnos
-> period-soc-2026-07-26-2026-08-25
-> assignments de lvergani no período
-> shift_templates do SOC
-> showActivityCodeCard = false
-> formatMemberWithRole = "Analista: Leonardo"
```

Resultado: o app mostra turno, horários, próximos eventos e alertas do SOC.
Não busca nem mostra `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` ou
`AUS`.

## 19. Exemplo completo N1

```text
login: tecnico.n1@ici.curitiba.org.br
-> members/tecnico-n1
-> membership-tecnico-n1
-> team n1-service-desk
-> profile-n1-matrix
-> period-n1-2026-08
-> assignments do tecnico-n1 no período
-> activity_codes do n1-service-desk + profile-n1-matrix
-> showActivityCodeCard = true
-> formatMemberWithRole = "Técnico: João"
```

Resultado: o app mostra o card "Atividade do dia" com o código N1 resolvido
para aquele técnico. Esses códigos continuam restritos ao contexto N1.

## 20. Lacunas conhecidas

- Leitura Firestore universal ainda não está implementada no KMP/PWA.
- Seleção de equipe para múltiplas memberships ainda é conceito de UX.
- `OrgUnitType.SUPERVISION` precisa ser adicionado em fase futura para
  representar corretamente SD.
- O catálogo final de papéis/permissões fica para a spec 39.
- MSAL Android vs. Web fica para a spec 39.
- Estratégia exata de cache local por plataforma depende da implementação.
- O app antigo e o KMP/PWA podem ter modelos com nomes levemente diferentes
  (`periodId` vs. `id`, `shift_definitions` vs. `shift_templates`); a fase de
  código precisa mapear isso explicitamente.

## 21. Regras desta tarefa

- [ ] Este documento é apenas planejamento.
- [ ] O fluxo começa por login e resolução de `memberId`.
- [ ] `member_team_memberships` é a fonte de verdade de equipe.
- [ ] Usuário com múltiplas equipes tem seleção de equipe.
- [ ] `schedule_profiles` controla tipo de escala e UI.
- [ ] `schedule_periods` e `schedule_assignments` são filtrados por equipe,
  perfil, período e membro.
- [ ] `activity_codes` são buscados apenas por `teamId` e `scheduleProfileId`.
- [ ] `ScheduleUiConfig.showActivityCodeCard` controla o card de atividade.
- [ ] `ScheduleUiConfig.showRoleLabel` controla cargo/função visível.
- [ ] `formatMemberWithRole()` é usado para textos como `Analista: Leonardo`
  e `Técnico: João`.
- [ ] `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` e `AUS` nunca aparecem
  fora do contexto N1.
- [ ] O fallback local/importado é preservado.
- [ ] Android e PWA compartilham domínio, mas diferem em login, storage,
  importação de arquivo e offline.
- [ ] A separação SOC/GEDSI/COSI vs. N1/GST/CCS/SD está preservada.

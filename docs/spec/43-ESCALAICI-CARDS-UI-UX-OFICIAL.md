# 43 — EscalaICI: cards, UI e UX oficial

**Fase:** planejamento de UI/UX — spec-only.
**Status:** PROPOSTA. Nenhuma tela Compose, Kotlin, Gradle, Firestore,
dashboard, parser, MSAL, PWA ou release é alterado por este documento.

Este spec consolida a experiência oficial de cards do **Escala ICI** e
documenta como os cards futuros devem respeitar `ScheduleUiConfig`,
`activity_codes`, `roles` e `member_team_memberships`, sem hardcode por setor.

## 1. Objetivo

Definir o comportamento esperado dos cards atuais e futuros do Escala ICI,
principalmente:

- inventário dos cards já existentes hoje no KMP lab;
- card futuro **Atividade do Dia**;
- exibição futura de **Cargo/Função**;
- adaptação por `schedule_profile`;
- nomenclatura oficial de UI;
- comportamento esperado para SOC, N1 e setores futuros.

Este documento não implementa UI. Ele registra o contrato para fases futuras,
especialmente 12i.

## 2. Nomenclatura oficial obrigatória

Em texto visível para o usuário:

| Nome | Uso correto |
|---|---|
| `EscalaSOC` | App Android antigo/oficial do SOC. |
| `Escala ICI` | App novo em Kotlin Multiplatform + Compose + PWA. |

Regra da FASE 12b-3, já implementada: a UI do app novo não deve exibir
termos como "KMP", "mock", "lab", "laboratório" ou "POC" para o usuário
final.

Esses termos podem aparecer em documentação técnica, nome de repositório,
pacote ou caminho de arquivo, porque são histórico de engenharia. Não podem
ser o vocabulário do produto na tela.

## 3. Inventário de cards existentes hoje

Inventário funcional do app atual no KMP lab:

| Tela | Cards/áreas principais |
|---|---|
| Hoje | Próximo turno, resumo da semana, eventos da escala, pausa, resumo do período. |
| Escala | Calendário mensal, quem trabalha nesse dia. |
| Plantão | Hero de plantão, calendário de plantão, detalhe do dia selecionado. |
| Perfil | Identidade da escala, resumo do perfil, armazenamento local, aplicativo/update. |

Existem cards auxiliares de importação, alertas, administração, login de teste
e notificações visuais já portados em outras fases, mas o conjunto acima é o
inventário oficial desta spec para a experiência principal de escala.

## 4. Regra geral de cards por equipe

O mesmo conjunto de telas deve se adaptar conforme a equipe e o
`schedule_profile` do usuário.

Regra obrigatória:

```text
usuário -> membership ativa -> team -> schedule_profile -> uiConfig -> cards
```

O app não deve ter lógica como:

```text
if teamId == "n1-service-desk" então mostrar card X
if teamId == "soc" então esconder card Y
```

A decisão deve vir de dados:

- `schedule_profiles.type`;
- `schedule_profiles.uiConfig`;
- `activity_codes` da equipe/perfil;
- `roles` e `member_team_memberships` para cargo/função.

## 5. `ScheduleUiConfig`

`ScheduleUiConfig` já existe como modelo Kotlin puro no KMP lab.

Campos oficiais:

| Campo | Tipo | Efeito esperado |
|---|---|---|
| `showActivityCodeCard` | Boolean | Mostra ou oculta o card **Atividade do Dia**. |
| `showRoleLabel` | Boolean | Mostra ou oculta cargo/função antes do nome. |
| `activityCardTitle` | String | Título do card de atividade quando ele aparece. |

Valores conceituais:

```kotlin
ScheduleUiConfig(
    showActivityCodeCard = true,
    showRoleLabel = true,
    activityCardTitle = "Atividade do dia"
)
```

Esses campos ainda não significam UI real conectada ao Firestore universal.
Hoje eles existem como modelo/função pura e mocks/testes.

## 6. Card futuro: Atividade do Dia

O card **Atividade do Dia** deve aparecer somente quando:

```text
scheduleProfile.uiConfig.showActivityCodeCard == true
```

Fonte de dados:

- assignment do dia selecionado ou do dia atual;
- `assignment.activityCodeId` ou `assignment.activityCode`;
- `activity_codes` filtrado por `teamId` + `scheduleProfileId`;
- `activityCode.label`, `activityCode.code`, `activityCode.colorHex`;
- título vindo de `scheduleProfile.uiConfig.activityCardTitle`.

Comportamento esperado:

| Situação | Resultado |
|---|---|
| Código resolvido | Mostrar título configurado, código e rótulo da atividade. |
| `colorHex` preenchido | Usar a cor do código como destaque visual do card/chip. |
| Código sem `colorHex` | Usar cor neutra do tema, sem quebrar layout. |
| Código desconhecido | Mostrar fallback textual de `assignment.activityCode` e warning discreto. |
| `showActivityCodeCard = false` | Não renderizar o card, mesmo que existam `activity_codes`. |

Exemplo conceitual de card:

```text
Atividade do dia
M1 · Monitoramento 1
```

Se o dashboard/app listar os códigos possíveis do perfil, a ordenação deve
usar:

```text
activity_codes.sortBy(sortOrder).thenBy(code)
```

O card não deve ser chamado de "card do N1" em código ou UI. Ele é genérico,
controlado por perfil.

## 7. Card futuro: Cargo/Função

Cargo/função visível deve usar a função pura já existente:

```kotlin
formatMemberWithRole(
    memberDisplayName = "Leonardo",
    role = analista,
    showRoleLabel = true
) // "Analista: Leonardo"
```

Exemplos oficiais:

| Equipe | Cargo/função | Texto esperado |
|---|---|---|
| SOC | Analista | `Analista: Leonardo` |
| N1 | Técnico | `Técnico: João` |
| Qualquer | Sem cargo configurado | Nome puro, sem erro. |
| Qualquer | `showRoleLabel = false` | Nome puro. |

A fonte do cargo/função é `roles` ou o snapshot em
`member_team_memberships`, não o nome da equipe.

## 8. SOC

Para SOC, o comportamento esperado é:

| Item | Valor esperado |
|---|---|
| Ramo organizacional | SOC sob COSI/GEDSI. |
| Perfil | 6x1 por turnos. |
| Fonte de escala | `shift_definitions`/`shift_templates` + `schedule_assignments.shiftId`. |
| Card Atividade do Dia | Oculto (`showActivityCodeCard = false`). |
| Cargo/função | Visível quando `showRoleLabel = true`; exemplo `Analista: Leonardo`. |
| Códigos N1 | Nunca exibidos. |

SOC vê turnos, horários, eventos, descanso, pausa e plantão aplicável. SOC não
vê `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` ou `AUS` como vocabulário
de atividade.

## 9. N1 Service Desk

Para N1, o comportamento esperado é:

| Item | Valor esperado |
|---|---|
| Ramo organizacional | GST → CCS → SD → N1, separado de GEDSI/COSI. |
| Perfil | Matriz mensal por códigos. |
| Fonte de escala | `activity_codes` + `schedule_assignments.activityCodeId`. |
| Card Atividade do Dia | Visível (`showActivityCodeCard = true`). |
| Título padrão | `Atividade do dia`, vindo de `activityCardTitle`. |
| Cargo/função | Visível quando `showRoleLabel = true`; exemplo `Técnico: João`. |

Os códigos `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` e `AUS` são
exclusivos do N1 no contexto atual. A UI só pode mostrá-los quando o usuário
está visualizando a equipe/perfil N1 correspondente.

## 10. Setores futuros

Setores futuros devem ser configuráveis:

| Perfil futuro | Card Atividade do Dia | Cargo/função | Observação |
|---|---|---|---|
| 12x36 por turno | Normalmente oculto, salvo configuração explícita. | Configurável. | Usa turnos e regra 12x36. |
| Horário comercial | Normalmente oculto, salvo configuração explícita. | Configurável. | Usa dias úteis e intervalo. |
| Outro perfil por códigos | Visível se `showActivityCodeCard = true`. | Configurável. | Usa códigos próprios daquela equipe, nunca códigos N1 por herança. |
| Plantão por intervalo | Não depende do card de atividade diário. | Configurável nos contextos de pessoa/equipe. | Usa `oncall_periods`/`oncall_assignments`. |

Nada deve ser hardcoded para "um setor específico". O dashboard universal
deve cadastrar os dados; o app deve renderizar conforme configuração.

## 11. Regras de cor e ordenação

Para códigos de atividade:

- `activityCode.colorHex` define destaque visual quando existir;
- `activityCode.visibleInApp` controla se o código pode aparecer;
- `activityCode.sortOrder` define ordenação em listas;
- código sem cor não pode quebrar contraste;
- código invisível no app não deve aparecer em lista de seleção ou legenda
  para usuário final.

Para turnos:

- SOC continua usando cores de turno já portadas;
- a cor de turno não deve ser reaproveitada automaticamente para código N1;
- cada equipe/perfil deve ter sua própria configuração visual quando
  necessário.

## 12. Estados vazios e fallback

Estados vazios devem ser claros, mas sem linguagem de laboratório:

| Situação | Texto/estado esperado |
|---|---|
| Sem escala importada | Indicar que não há escala importada/sincronizada. |
| Sem período ativo | Mostrar estado vazio da equipe selecionada. |
| Sem código resolvido | Mostrar código textual original e aviso discreto. |
| Sem função | Mostrar apenas o nome. |
| Firestore indisponível | Usar cache/local/importado quando existir. |

Não usar "mock", "KMP", "lab" ou "demo" como justificativa na tela final.

## 13. O que esta spec não implementa

- Não cria o card **Atividade do Dia** em Compose.
- Não altera `TodayTab.kt`, `ScheduleTab.kt`, `ProfileTab.kt` ou qualquer UI.
- Não conecta `ScheduleUiConfig` ao Firestore universal.
- Não altera mocks.
- Não altera parser SOC, parser Plantão ou parser futuro N1.
- Não altera `applicationId`, ícone, nome de pacote ou release.

## 14. Checklist de validação

- [ ] O inventário lista os cards atuais de Hoje, Escala, Plantão e Perfil.
- [ ] O card **Atividade do Dia** é descrito como futuro, não implementado hoje.
- [ ] `showActivityCodeCard` controla a existência do card de atividade.
- [ ] `activityCardTitle` controla o título do card.
- [ ] `showRoleLabel` controla a exibição de cargo/função.
- [ ] `formatMemberWithRole()` aparece com exemplos `Analista: Leonardo` e `Técnico: João`.
- [ ] N1 mostra card de atividade e cargo Técnico quando configurado.
- [ ] SOC não mostra card de atividade e pode mostrar cargo Analista.
- [ ] Códigos N1 não aparecem fora do perfil/equipe N1.
- [ ] Setores futuros são configuráveis e não hardcoded.
- [ ] A nomenclatura de UI usa `EscalaSOC` e `Escala ICI` corretamente.
- [ ] O documento não afirma que há UI real conectada ao Firestore universal.

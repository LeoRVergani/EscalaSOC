# 24 — Dashboard Escala ICI: Spec Simples e Gratuita (Times + Responsável por Aprovação)

**Fase:** 8a — Spec (docs-only)
**Status:** Documentação apenas. Nenhum código, app Android, dashboard, Firebase Console, Cloud Function, Firestore Rule ou versão foi alterado nesta fase.

---

## 1. Objetivo do dashboard

O dashboard deve permitir administrar escalas por time.

Exemplos de times: SOC, NOC, REDES, SEGURANÇA, outros.

Cada time possui:
- vários técnicos/analistas;
- exatamente 1 responsável pela aprovação de trocas.

Esse responsável pode ter cargo de Coordenador, Líder ou Supervisor — mas para o sistema ele é simplesmente `responsibleEmail`.

## 2. Modelo simples de dados

### Coleção `teams`

`teams/{teamId}`

| Campo | Tipo |
|---|---|
| teamId | String |
| teamName | String |
| active | Boolean |
| responsibleName | String |
| responsibleEmail | String |
| responsibleTitle | String (`Coordenador`, `Líder` ou `Supervisor`) |
| adminEmails | List<String> |
| createdAt / updatedAt | Timestamp |
| createdBy / updatedBy | String |

Compatibilidade: se já existir `approverEmails` no código atual, manter `approverEmails = [responsibleEmail]`. Mas a regra de negócio nova é **1 time = 1 `responsibleEmail`**.

### Coleção `members`

`members/{memberId}`

| Campo | Tipo |
|---|---|
| memberId | String |
| teamId | String |
| email | String |
| scaleName | String |
| displayName | String |
| title | String |
| active | Boolean |
| role | `member` \| `responsible` \| `team_admin` \| `system_admin` |

Não criar RBAC complexo agora — só esses 4 papéis.

## 3. Quem pode cadastrar times

Versão inicial simples: lista de `system_admins` no Firestore.

```
system_admins/lvergani_ici_tec_br
  email: "lvergani@ici.tec.br"
  active: true
```

- **system_admin**: cria/edita time, cadastra responsável e técnicos, importa/publica escala, vê todos os times.
- **team_admin**: gerencia apenas o próprio time.
- **responsible**: vê o próprio time, aprova/recusa trocas do próprio time, visualiza escala.
- **member**: usa apenas o app — vê a própria escala, solicita troca.

## 4. Fluxo simples para criar time

Exemplo: Ana vai criar o time REDES.

1. Ana acessa o dashboard e faz login com conta Microsoft corporativa.
2. Dashboard verifica se Ana é `system_admin` ou tem permissão para criar time.
3. Ana cria `teamId: redes`, `teamName: REDES`.
4. Ana cadastra técnicos (email corporativo, `scaleName` da planilha, nome exibido, cargo).
5. Ana define o responsável (nome, e-mail, cargo: Líder/Coordenador/Supervisor).
6. Dashboard grava em `teams` e `members`.
7. Quando o técnico logar no app, o app encontra o `member` pelo e-mail e baixa a escala do `teamId` correto.

## 5. Fluxo do app para técnico comum

1. Login Microsoft.
2. App pega o e-mail (ex.: `jlucas@ici.tec.br`).
3. App busca em `members`: `email == jlucas@ici.tec.br`.
4. Encontra `teamId = redes`, `scaleName = jlucas`.
5. App busca `schedule_periods` com `teamId == redes` e `active == true`.
6. App busca `schedule_assignments` do período.
7. App mostra apenas a escala daquele técnico.
8. Login fica salvo; escala pode ficar em cache/local para abrir rápido e funcionar offline.

*(Este fluxo já existe hoje no app Android — ver `LoggedMemberResolver` e leitura de escala ativa via Firebase com fallback local.)*

## 6. Fluxo de troca de escala

1. Técnico A solicita troca.
2. Técnico B aceita ou recusa.
3. Se B aceitar: `status = AGUARDANDO_RESPONSAVEL`.
4. Sistema busca o `teamId` da troca e lê `teams/{teamId}.responsibleEmail`.
5. Grava na solicitação: `responsibleEmail`, `responsibleName`, `responsibleTitle`.
6. O responsável abre o app ou dashboard.
7. Sistema mostra trocas pendentes onde `responsibleEmail == email logado`.
8. Responsável aprova ou recusa.

Não enviar para e-mail do time nem para lista — é sempre o responsável cadastrado no time.

## 7. Alertas no app/dashboard

Sem Cloud Functions nesta fase. Alerta inicial é local, dentro do app/dashboard:

- responsável abre app/dashboard;
- sistema consulta trocas pendentes;
- mostra badge/card "Você tem X trocas pendentes";
- botão "Atualizar" busca novamente no Firebase.

Push notification real, e-mail automático e Cloud Functions ficam para o futuro (exigem plano Blaze/pago).

## 8. Importar escala no dashboard

- Importar `.xls`;
- ler abas **Escala** e **Escalistas**;
- converter para o mesmo modelo do app;
- validar nomes contra `members.scaleName`;
- gerar avisos para nomes não cadastrados;
- gerar preview;
- salvar como `active=false`;
- permitir publicar manualmente depois.

## 9. Exportar XLS

- Exportar a escala atual para `.xls`;
- gerar abas compatíveis com o parser atual (**Escala**, **Escalistas**);
- usar `scaleName` dos membros;
- preservar folgas, férias, BH, afastamento e observações;
- não publicar nada ao exportar.

## 10. Segurança simples e gratuita

Versão inicial:
- Firebase/Firestore Spark (free);
- login Microsoft no dashboard, se possível via Firebase Auth com provider Microsoft;
- app Android continua com MSAL atual, sem mudanças;
- permissões controladas no dashboard/app consultando Firestore diretamente (sem Cloud Function);
- sem backend pago.

**Observação:** essa segurança é suficiente para teste interno inicial, mas não é blindada contra APK adulterado ou acesso indevido ao projeto Firebase. O plano Spark tem cota grátis suficiente para iniciar os testes internos. Cloud Functions ficam fora desta fase porque exigem plano Blaze (pay-as-you-go).

## 11. Login do dashboard

Dashboard deve ter login Microsoft.

Opção preferida: **Firebase Auth com Microsoft provider** — integra melhor com Firebase Web, permite saber o e-mail logado e facilita o controle de acesso no dashboard direto via Firestore.

Não usar: usuário/senha local, cadastro aberto, senha própria, login social genérico.

## 12. Telas do dashboard

1. Login
2. Home
3. Times
4. Criar/Editar Time
5. Membros do Time
6. Responsável do Time
7. Escalas
8. Importar XLS
9. Editor de Escala
10. Exportar XLS
11. Publicar Escala
12. Plantões
13. Trocas Pendentes
14. Configurações

## 13. Adaptação do dashboard pré-pronto

Já existe um dashboard pré-pronto em React/Vite/Firebase (`coordinator-dashboard-functional-v4-dragdrop-main`), auditado na **Fase 8b** (ver [25-DASHBOARD-EXISTENTE-AUDITORIA-ADAPTACAO.md](25-DASHBOARD-EXISTENTE-AUDITORIA-ADAPTACAO.md)). Resumo relevante para esta spec:

**O que ele já tem (reaproveitável):**
- Visual completo (Tailwind + shadcn/ui), layout, tema, estrutura Vite/React 19.
- Editor de escala com drag-and-drop (`DragDropScheduleEditor`), grid mensal (`MonthEditingGrid`), listagem (`SchedulesList`) e alertas (`AlertsPage`, regras de 7 dias seguidos e descanso <11h).
- Import/export `.xls` (`lib/xls.ts`) já lê/grava as abas **Escala** e **Escalistas** — formato de planilha já pensado para o parser Android.
- Login Microsoft via Firebase Auth (`OAuthProvider("microsoft.com")`).

**O que precisa trocar:**
- Coleção `escalas` (hoje hardcoded em `dashboardRepository.ts`) → `schedule_periods` + `schedule_assignments`, associados a `teams`/`members` (modelo desta spec e da Fase 8c, ver [12-TROCA-DE-ESCALA-MODELO-DE-DADOS.md](12-TROCA-DE-ESCALA-MODELO-DE-DADOS.md) e tipos em `client/src/types/escalaIci.ts` já criados na Fase 8c).
- Dependência da Cloud Function `confirmCoordinatorAccess` (regra antiga de **coordenador único global**, exige plano Blaze) → remover completamente. Permissão passa a ser resolvida direto no Firestore: `system_admins` com `active=true` **OU** `teams.adminEmails` **OU** `teams.responsibleEmail` **OU** `members.role` em `team_admin`/`system_admin`/`responsible`.
- `firestore.rules` atuais protegem só `escalas/**` e negam todo o resto — precisam ser reescritas do zero para as coleções oficiais (fica para a Fase 8j, "Firestore Rules simples").
- Cadastro de `teams`/`members`: não existe hoje no dashboard (só 12 tokens hardcoded em `scheduleFactory.ts`) — precisa ser criado (telas 3–6 da seção 12).
- Tela de "Trocas Pendentes" (`shift_swap_requests` filtradas por `responsibleEmail == email logado`): não existe hoje — precisa ser criada (Fase 8i).

**Como usar `responsibleEmail` por time em vez da regra antiga:**
A regra antiga era um único `COORDINATOR_EMAILS` global (env var da Cloud Function), válido para o dashboard inteiro. A regra nova é por documento: cada `teams/{teamId}` carrega seu próprio `responsibleEmail`, e toda checagem de permissão/aprovação de troca passa a filtrar por esse campo do time específico, não por uma lista global.

## 14. Plano de fases

| Fase | Escopo |
|---|---|
| 8a | Criar esta spec simples do dashboard *(esta fase)* |
| 8b | Auditar o ZIP do dashboard e documentar estrutura real *(já concluída)* |
| 8c | Rodar dashboard localmente *(nota: já rodado durante a auditoria 8b; tipos TS oficiais também já criados)* |
| 8d | Conectar dashboard ao Firebase `escalaici` em modo leitura |
| 8e | Listar times e membros |
| 8f | Criar/editar time e responsável |
| 8g | Importar/exportar XLS |
| 8h | Publicar/desativar escala |
| 8i | Aprovar/recusar trocas |
| 8j | Melhorar segurança sem custo, com Firestore Rules simples se possível |

*Nota: a numeração de fases desta spec (8b=auditoria, 8c=rodar local) foi definida antes da execução real da Fase 8b/8c, que já cobriu tanto a auditoria quanto a validação local (`npm run dev`) e a criação dos tipos TS oficiais (`escalaIci.ts`) no mesmo lote de trabalho. As fases seguintes (8d em diante) permanecem como próximos passos.*

## 15. Regras desta tarefa

- docs-only;
- criar apenas `docs/spec/24-DASHBOARD-ESCALA-ICI-SIMPLES-FREE.md`;
- não alterar código, app Android, dashboard ou Firebase Console;
- não criar Cloud Functions nem Firestore Rules finais;
- não mudar versão nem rodar build.

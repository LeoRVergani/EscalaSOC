# 25 — Auditoria e Plano de Adaptação do Dashboard Web (Coordinator Dashboard)

**Fase:** 8b — Auditoria (não migração)
**Status:** Concluída (documentação apenas, nenhuma migração de dados/lógica foi feita)
**Origem do código:** `/home/lvergani/Downloads/coordinator-dashboard-functional-v4-dragdrop-main`
**Backup feito antes de qualquer ação:** `/home/lvergani/Downloads/_backups/coordinator-dashboard-functional-v4-dragdrop-main.backup-20260706/` (cópia sem `node_modules`/`.git`; o `.zip` original também foi preservado intacto em Downloads)

---

## 1. Como rodar o dashboard localmente

```bash
cd /home/lvergani/Downloads/coordinator-dashboard-functional-v4-dragdrop-main
npm install       # pnpm não está instalado na máquina; npm funcionou normalmente sobre o node_modules existente
npm run dev       # sobe Vite em http://localhost:3000/
npm run check     # tsc --noEmit — passou sem erros
```

Sem um arquivo `.env` na raiz, o dashboard roda em **modo demo** (dados em `localStorage`, sem Firebase real, sem login). Validado nesta fase: o servidor sobe (`http://localhost:3000/`, HTTP 200) e o type-check passa limpo.

Para sair do modo demo é preciso copiar `.env.example` → `.env` e preencher as chaves do Firebase Web App (ver seção 9).

## 2. Stack usada

- **Build/dev:** Vite 7 + `vite-plugin-manus-runtime`, esbuild para bundle do server.
- **Framework:** React 19 + TypeScript 5.6.
- **Roteamento:** `wouter` (só 3 rotas reais — ver seção 4).
- **UI:** Tailwind CSS 4 + shadcn/ui (componentes Radix em `client/src/components/ui/*`), `lucide-react`, `framer-motion`.
- **Planilha:** `xlsx` (SheetJS).
- **Backend próprio:** `server/index.ts` (Express) — usado apenas para servir o build em produção, não tem lógica de negócio.
- **Firebase:** SDK client (`firebase@12`) — Auth, Firestore, Functions. `firebase-tools` como devDependency para deploy de rules/functions.
- **Gerenciador de pacotes:** `pnpm` é o oficial do projeto (lockfile `pnpm-lock.yaml`, patch em `wouter`), mas não está instalado nesta máquina; `npm install` funcionou por cima do `node_modules` já existente sem quebrar nada.

## 3. Estrutura de pastas (resumo)

```
client/src/
  App.tsx                 # 3 rotas via wouter
  components/
    AuthGate.tsx           # gate de login + checagem de permissão
    DashboardLayout.tsx
    DragDropScheduleEditor.tsx (+ .bak morto, ignorar)
    ShiftCell.tsx
    ui/*                    # shadcn/ui — reaproveitável 100%
  lib/
    firebase.ts             # init Firebase + login Microsoft + confirmCoordinatorAccess
    dashboardRepository.ts  # CRUD sobre a coleção "escalas" (+ fallback localStorage)
    xls.ts                  # import/export .xls (independente do Firestore)
    scheduleFactory.ts       # normalização de tokens, status, clone de mês
    period.ts                # regra de período de negócio (26→25) — própria do dashboard
    scheduleAlerts.ts         # validações (7 dias seguidos, descanso <11h)
  pages/
    Home.tsx                 # shell — controla navegação entre "páginas" via estado local
    SchedulesList.tsx
    MonthEditingGrid.tsx
    AlertsPage.tsx
    NotFound.tsx
  types/schedule.ts          # tipos legados em pt-BR (ScheduleDocument, EmployeeSchedule, etc.)
functions/index.js           # 1 única Cloud Function: confirmCoordinatorAccess
firestore.rules              # protege só a coleção "escalas"
```

## 4. Telas existentes

Do ponto de vista de **URL/rota** (`App.tsx`), existem apenas 3 rotas: `/` (App autenticado), `/404` e catch-all. A navegação real entre telas acontece **dentro de `Home.tsx`**, via estado local (`currentPage`), não pelo router — ou seja, é uma SPA de tela única com "sub-telas" internas:

1. **SchedulesList** — lista de escalas por mês (rascunho/publicada), contagem de alertas, criar nova escala.
2. **MonthEditingGrid** — editor do mês: grid tabular ou calendário drag-and-drop, importar/exportar `.xls`, salvar rascunho, publicar.
3. **AlertsPage** — visão consolidada de alertas (7 dias seguidos trabalhados, descanso <11h) de todas as escalas.

## 5. Arquivos principais (o que cada um faz)

| Arquivo | Papel |
|---|---|
| `client/src/lib/firebase.ts` | Inicializa Firebase (Auth/Firestore/Functions) a partir de `VITE_FIREBASE_*`. Login via `OAuthProvider("microsoft.com")` (Azure AD/Entra), sempre seguido de chamada a `confirmCoordinatorAccess`. |
| `client/src/components/AuthGate.tsx` | Escuta `onAuthStateChanged`; se logado, exige que `confirmCoordinatorAccess` valide a claim `coordenador`; se Firebase não configurado, libera acesso direto (modo demo). |
| `client/src/lib/dashboardRepository.ts` | Único ponto que fala com a coleção `escalas` no Firestore, com fallback completo em `localStorage`. |
| `client/src/lib/xls.ts` | Import/export `.xls` — opera 100% sobre `ScheduleDocument` em memória, sem tocar Firestore diretamente. |
| `client/src/types/schedule.ts` | Vocabulário legado (`ScheduleDocument`, `EmployeeSchedule`, `StatusCode`) — nenhuma correspondência direta com o modelo oficial do app. |
| `functions/index.js` | `confirmCoordinatorAccess` — única Cloud Function do projeto. |
| `firestore.rules` | Libera `escalas/**` só para quem tem claim `coordenador == true`; nega tudo o mais. |

## 6. Como o login funciona hoje

1. Usuário clica em entrar → `signInWithPopup` com `OAuthProvider("microsoft.com")` (`client/src/lib/firebase.ts`), escopo `User.Read`, tenant opcional via `VITE_MICROSOFT_TENANT_ID`.
2. Imediatamente após o popup — e também em todo `onAuthStateChanged` subsequente — o app chama a Cloud Function **`confirmCoordinatorAccess`** (`functions/index.js`), que:
   - Exige usuário autenticado.
   - Compara o e-mail do usuário contra a lista `COORDINATOR_EMAILS` (env/param da function).
   - Seta a custom claim `coordenador: true/false` via `admin.auth().setCustomUserClaims`.
3. `AuthGate.tsx` só libera a UI se essa claim vier `true`. Sem a function deployada (o que **exige plano Blaze**, pois é Functions v2 `onCall`), **nenhum login real funciona** — só resta o modo demo sem Firebase configurado, que pula toda checagem.

➡️ Este fluxo é exatamente o que a Fase Atual pede para eliminar: hoje é 100% dependente de Cloud Function paga.

## 7. Como o import de XLS funciona hoje

`importScheduleFromXls(file, baseSchedule)` (`client/src/lib/xls.ts`):
- Exige duas abas na planilha: **"Escala"** e **"Escalistas"**.
- Faz parsing de datas (formato Excel serial, `Date` ou texto `dd/mm/aaaa`).
- Extrai tokens de colaborador por regex e reconstrói a lista de `EmployeeSchedule[]` (turno por dia + código de status).
- O próprio `DASHBOARD_README.md` confirma que esse `.xls` foi desenhado para casar com o parser Android `ScaleWorkbookParser` — ou seja, o **formato de planilha** já é próximo do que o app usa, mesmo que o **destino dos dados** (Firestore) ainda não seja.
- Não toca Firestore diretamente — o resultado fica em memória (`ScheduleDocument`), quem grava é `dashboardRepository`.

## 8. Como o export de XLS funciona hoje

`exportScheduleToXls(schedule)` (`client/src/lib/xls.ts`):
- Gera `.xls` (formato biff8) com as mesmas duas abas do import ("Escala" e "Escalistas").
- Nome do arquivo: `Escala-SOC-Controle-{Mês}.xls`.
- Códigos de status usados: `1`–`6`, `DF`, `DU`, `X`, `BH`, `AN`, `HE`, `#`.
- Também independente do Firestore — opera sobre `ScheduleDocument` em memória.

## 9. Quais coleções Firestore ele usa hoje

Apenas **uma**: `escalas/{anoMes}` (+ subcoleção `escalas/{anoMes}/dias/{dataISO}`), hardcoded em `dashboardRepository.ts` (sem variável de ambiente para o nome). É referenciada também em `firestore.rules` e no texto de confirmação do botão "Publicar" em `MonthEditingGrid.tsx`. Nenhuma outra coleção é usada — não há noção de `teams`, `members`, `schedule_periods`, `schedule_assignments`, etc.

**Variáveis de `.env` necessárias para sair do modo demo:**
```
VITE_FIREBASE_API_KEY=
VITE_FIREBASE_AUTH_DOMAIN=
VITE_FIREBASE_PROJECT_ID=
VITE_FIREBASE_STORAGE_BUCKET=
VITE_FIREBASE_MESSAGING_SENDER_ID=
VITE_FIREBASE_APP_ID=
VITE_FIREBASE_FUNCTIONS_REGION=us-central1   # opcional
VITE_MICROSOFT_TENANT_ID=                     # opcional
```
Além disso, `functions/.env` precisaria de `COORDINATOR_EMAILS` — mas essa function **não deve ser usada** no modelo novo (ver seção 10).

## 10. O que precisa mudar para usar o modelo do app Android

| Área | Hoje | Precisa virar |
|---|---|---|
| **Login/permissão** | `signInWithPopup` → `confirmCoordinatorAccess` (Cloud Function, Blaze) → custom claim `coordenador` | Login Microsoft continua igual, **mas sem Cloud Function**: após login, o dashboard lê o Firestore diretamente (`system_admins`, `teams.adminEmails`, `teams.responsibleEmail`, `members.role`) para decidir acesso, conforme regras descritas na Fase 8b. |
| **Coleção de dados** | `escalas/{anoMes}` + `escalas/{anoMes}/dias/{dataISO}` | `schedule_periods` + `schedule_assignments`, associados a `teams`/`members` |
| **Cadastro de time/responsável** | Não existe (sem noção de time) | Novo: telas/CRUD de `teams` (com `responsibleEmail`, `adminEmails`, `approverEmails` = `[responsibleEmail]`) |
| **Cadastro de membros** | Não existe (12 tokens hardcoded em `scheduleFactory.ts`) | Novo: CRUD de `members` (email, scaleName, teamId, role, active) |
| **Import/export XLS** | Opera sobre `ScheduleDocument` (vocabulário "colaboradores"/"escalistas") | Reaproveitar o parser/writer, adaptando apenas o mapeamento de campos de saída para `schedule_assignments` (por `memberId`/`scaleName`) em vez de `ScheduleDocument` local |
| **Troca de escala** | Não existe no dashboard | Novo: tela para o `responsible` ver e aprovar/recusar `shift_swap_requests` do próprio time (`responsibleEmail == email logado`) |
| **firestore.rules** | Protege só `escalas/**`, nega o resto | Precisa ser reescrito do zero para as coleções oficiais — **não aplicar as rules atuais no projeto principal**, elas bloqueariam tudo que o app Android usa |
| **Regra de período (`period.ts`)** | Período de negócio fixo 26→25, próprio do dashboard | Avaliar se bate com a definição de `schedule_periods.active` do app ou se precisa mudar |

**O que NÃO precisa mudar** (reaproveitar como está): todo o visual (`components/ui/*`, Tailwind, tema), `DashboardLayout`, `DragDropScheduleEditor` (mecanismo de drag-and-drop em si), `scheduleAlerts.ts` (validações de 7 dias/descanso), estrutura Vite/build, e o parser/writer de `.xls` no nível de leitura/escrita de planilha (só o destino dos dados muda).

## 11. Plano de adaptação em fases (proposta, para confirmação antes de iniciar)

- **Fase 8c** — Modelagem: criar tipos TS para `Team`, `Member`, `SchedulePeriod`, `ScheduleAssignment`, `ShiftSwapRequest`, `SystemAdmin` espelhando o modelo oficial (sem tocar no código existente ainda).
- **Fase 8d** — Novo repositório Firestore (`teamsRepository.ts`, `membersRepository.ts`, `schedulePeriodsRepository.ts`, `scheduleAssignmentsRepository.ts`) ao lado do `dashboardRepository.ts` atual, sem apagar o antigo ainda.
- **Fase 8e** — Novo `AuthGate` sem Cloud Function: checagem de permissão direto no Firestore conforme regra de negócio (system_admins / adminEmails / responsibleEmail / role).
- **Fase 8f** — Adaptar `MonthEditingGrid`/`SchedulesList` para ler/gravar via os novos repositórios (`schedule_periods`/`schedule_assignments`) em vez de `escalas`.
- **Fase 8g** — Adaptar `xls.ts` para mapear import/export para `schedule_assignments` por `memberId`/`scaleName`, preservando o formato de planilha atual.
- **Fase 8h** — Telas de cadastro de `teams` e `members` (CRUD simples).
- **Fase 8i** — Tela de aprovação de `shift_swap_requests` para o `responsible`.
- **Fase 8j** — Escrever `firestore.rules` novas cobrindo todas as coleções oficiais, revisar com o usuário antes de aplicar.
- **Fase 8k** — Remover `functions/index.js` (`confirmCoordinatorAccess`) e toda referência a ela, já que não será mais usada.

Cada fase deve ser pequena, testável isoladamente e não deve apagar a coleção `escalas` nem dados existentes no Firebase até confirmação explícita.

---

## Resultado da validação nesta fase

- ✅ `npm install` rodou sem erros (sobre `node_modules` pré-existente instalado via pnpm).
- ✅ `npm run dev` subiu em `http://localhost:3000/` (HTTP 200), modo demo (sem `.env`).
- ✅ `npm run check` (`tsc --noEmit`) passou sem erros.
- ✅ Import/export XLS existem e são funcionalmente independentes da coleção `escalas`.
- ⚠️ Confirmado: dashboard usa coleção `escalas` (hardcoded em `dashboardRepository.ts`).
- ⚠️ Confirmado: depende de Cloud Function `confirmCoordinatorAccess` (plano Blaze) para todo login real.
- Nenhuma migração, alteração de código-fonte do dashboard, deploy ou alteração no Firebase/app Android foi feita nesta fase — apenas leitura, execução local e esta documentação.

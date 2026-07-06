# Segurança Firestore: Rules e Autenticação

> Este documento é **spec-only**. Nenhuma fase aqui descrita autoriza aplicar Firestore rules em produção, alterar o Firebase Console ou mudar código. Serve para auditar o estado atual e planejar o endurecimento de segurança antes de uma produção ampla.

## 1. Estado atual

### Coleções existentes e quem escreve/lê cada uma hoje

| Coleção | Quem lê hoje (no app) | Quem escreve hoje (no app) | Sensibilidade |
|---|---|---|---|
| `teams` | Qualquer código que resolva time (`FirestoreTeamRepository`) | Ninguém ainda pela UI (só seed manual) | Média — define `approverEmails`/`adminEmails` |
| `members` | `FirestoreMemberRepository` (leitura ainda não usada em tela) | Importador (`ScheduleImportPreviewWriter`) | Baixa — nomes/e-mails de colaboradores |
| `work_patterns` / `shift_definitions` | Repositórios existem, sem consumidor em tela ainda | Ninguém ainda pela UI | Baixa |
| `schedule_periods` | `ActiveScheduleGateway` (só `active == true`), `FirebaseImportScreen` (lista tudo do time) | `ScheduleImportPreviewWriter` (rascunho), `SchedulePublishService` (publicar/desativar) | **Alta** — define o que o usuário comum vê como sua escala |
| `schedule_assignments` | `ActiveScheduleGateway`, `FirebaseImportScreen` (contagem) | `ScheduleImportPreviewWriter` | **Alta** — dados de escala por pessoa/dia |
| `oncall_periods` / `oncall_assignments` | Mesma lógica de `schedule_periods`/`schedule_assignments`, para plantão | Mesma lógica | **Alta** |
| `source_files` | `FirestoreSourceFileRepository` (sem tela dedicada ainda) | `ScheduleImportPreviewWriter` | Baixa — metadados de importação, não expor a usuário comum |
| `import_jobs` | `FirebaseImportScreen` (lista) | `ScheduleImportPreviewWriter`, `SchedulePublishService` | Baixa/Média — status de importação/publicação |
| `shift_swap_requests` | Tela de Solicitações/Aprovações (`ui/swap/`) | Requester (criar/cancelar), target (aceitar/recusar), aprovador (aprovar/recusar) | **Alta** — ação bilateral entre pessoas |

### Classificação por tipo de operação

- **Somente leitura para usuário comum**: `schedule_periods`/`schedule_assignments`/`oncall_periods`/`oncall_assignments` filtrados por `active == true` e pelo próprio `teamId`; `teams` (para resolver nome do time/plantão).
- **Escrita ADM** (hoje só dentro do app, gated por `AdminConfig.ALLOWED_ADMIN_EMAILS` + `AdminStateStorage`): `source_files`, `import_jobs`, `schedule_periods`/`oncall_periods` (rascunho e publicação/desativação), `schedule_assignments`/`oncall_assignments` (rascunho).
- **Escrita de usuário comum**: só `shift_swap_requests` (criar solicitação própria, aceitar/recusar recebida, cancelar própria).
- **Escrita de aprovador** (`TeamConfig.approverEmails`, por time): transição de `shift_swap_requests` para `APROVADA_COORDENADOR`/`RECUSADA_COORDENADOR`.
- **Sensível** (qualquer erro aqui afeta pessoas de verdade, não só dados de teste): publicar/desativar período (`SchedulePublishService`), qualquer transição de `shift_swap_requests`, edição futura de `teams`/`members`/`work_patterns` via dashboard.

## 2. Matriz de permissões por papel

| Papel | Como é identificado hoje | Leitura | Escrita |
|---|---|---|---|
| Usuário comum | Login Microsoft (`UserSession.userEmail`), sem estar em nenhuma lista especial | Escala/plantão `active == true` do próprio time; suas próprias `shift_swap_requests` (enviadas/recebidas) | Criar solicitação de troca própria; aceitar/recusar solicitação recebida; cancelar solicitação própria pendente |
| Membro do time | Mesmo que usuário comum, hoje sem cadastro formal de "membro" vinculado ao login (`members.email` ainda não é preenchido pelo importador — ver spec 20, seção de riscos) | Igual a usuário comum, escopado pelo `teamId` do time a que pertence | Igual a usuário comum |
| Aprovador do time | `TeamConfig.approverEmails` (spec 19) | Solicitações de troca do(s) time(s) em que é aprovador | Aprovar/recusar solicitações do time |
| Admin do time | `TeamConfig.adminEmails` (spec 19) — hoje sem uso ativo em tela | (futuro) gestão de membros/jornadas/turnos do time | (futuro) editar `teams`/`members`/`work_patterns`/`shift_definitions` do próprio time |
| ADM da escala | `AdminConfig.ALLOWED_ADMIN_EMAILS` + login ADM próprio (`AdminStateStorage`) | Tudo (import jobs, source files, períodos, inclusive rascunhos) | Importar preview, publicar/desativar período, (fluxo OneDrive/Dropbox ADM, já existente) |
| Futuro dashboard | Ainda não existe autenticação própria — herdaria o mesmo login Microsoft/ADM do app, ou um login web equivalente | Igual ao papel do usuário logado no dashboard | Igual ao papel do usuário logado no dashboard |
| Modo Demo/Debug | `DemoUser`/`DemoTeam` (e-mails fixos, só em `BuildConfig.DEBUG`) | Dados fake do `teamId = "soc-demo"` — nunca deveria ler/escrever nas coleções do time real | Mesma coisa, escopado a `soc-demo` |

Regras de leitura/escrita esperadas, resumidas:

- usuário comum só lê escala/plantão **ativos** do **próprio time** — nunca de outro time, nunca rascunhos (`active == false`);
- usuário comum pode criar solicitação de troca em nome próprio, nunca em nome de outra pessoa;
- usuário comum pode aceitar/recusar apenas solicitação destinada ao próprio e-mail;
- aprovador só aprova/recusa solicitações do(s) time(s) em que está listado como aprovador;
- ADM importa/publica/desativa; usuário comum nunca deve conseguir fazer nenhuma das três coisas;
- ninguém — nem ADM, nem aprovador, nem dashboard futuro — apaga documentos de histórico diretamente (`schedule_assignments`, `oncall_assignments`, `import_jobs`, `source_files` antigos); só `upsert`/atualização de campos, como o código já faz hoje;
- `audit_logs` (ainda não implementado, ver spec 21) deve ser **append-only**: ninguém edita ou apaga um log já escrito, nem mesmo ADM.

## 3. Risco atual

Isto precisa estar muito claro antes de qualquer decisão de produção ampla:

- **As Firestore rules ainda não existem** (ou estão em modo teste/padrão, conforme já registrado em `docs/ai-workflow/TROCA_ESCALA_PROGRESSO.md`). Isso significa que, tecnicamente, qualquer requisição autenticada — ou até não autenticada, dependendo do modo — pode ler e escrever em qualquer coleção listada na seção 1.
- **A segurança de hoje é 100% client-side**: `AdminConfig.ALLOWED_ADMIN_EMAILS`, `AdminStateStorage`, `TeamConfig.approverEmails`/`adminEmails` controlam o que aparece e o que os botões do app fazem, mas nada impede alguém com as credenciais do projeto Firebase (ou um APK modificado, ou uma chamada direta à API do Firestore) de escrever `active = true` num período qualquer, ou aprovar uma troca sem ser aprovador.
- **Publicar/desativar período é a ação mais sensível hoje** (fase 7e-2): decide o que centenas de pessoas veem como "minha escala". Uma escrita indevida aqui afeta pessoas reais imediatamente, sem nenhuma confirmação além da do próprio app.
- **Aprovação de troca é igualmente sensível**: decide se dois técnicos trocaram de turno oficialmente. Já registrado como risco na spec 16 ("Firestore rules devem impedir alteração indevida", "Cloud Functions devem executar ações sensíveis quando possível") — continua não resolvido.
- **O app cliente nunca deve ser tratado como a única camada de segurança.** Isso já era verdade antes desta fase; a diferença é que agora há mais ações sensíveis (publicar escala/plantão) expostas do que só a troca de turno.

## 4. Estratégias possíveis

### Opção A — Firestore rules simples baseadas em Firebase Auth

Exigir `request.auth != null`, usar custom claims para papel/time, filtrar por `teamId` nas regras.

- **Vantagem**: é o caminho "padrão" do Firestore, sem depender de infraestrutura extra.
- **Problema real deste projeto**: o app usa MSAL (Microsoft) para login, não Firebase Auth. Hoje não há vínculo entre "logado no MSAL" e "autenticado no Firebase" — o Firestore SDK aqui provavelmente está rodando sem nenhum `FirebaseAuth.currentUser`, ou com um login anônimo (mencionado como hipótese na spec 14). Regras que exigem `request.auth` não funcionam sem resolver isso primeiro.

### Opção B — Integrar Firebase Auth com identidade corporativa

Trocar o token/id do MSAL por um login Firebase equivalente (ex.: Firebase Auth com provedor customizado, ou trocar o `id_token` do Azure AD por uma credencial do Firebase via um backend/Cloud Function que faz essa ponte).

- **Vantagem**: dá ao Firestore uma identidade real e verificável (`request.auth.token.email`), permitindo regras que checam "este e-mail pode publicar para este `teamId`" de forma confiável.
- **Custo**: exige estudo de viabilidade no Android (o MSAL já é usado para OneDrive/Graph; integrar mais um provedor de auth pode complicar o fluxo de login existente) e, provavelmente, uma Cloud Function fazendo a troca de token (não dá para validar um token Azure AD só no cliente sem expor segredo).
- **Não fazer isso ainda** — é a fase 7i-2 deste plano, e só como estudo, sem quebrar o MSAL atual.

### Opção C — Cloud Functions como camada segura

O app não escreve mais diretamente nas coleções sensíveis; em vez disso, chama uma Function (`publicarEscala`, `aprovarTroca`, etc.), que valida o papel do usuário (via Firebase Auth, ou validando o token Microsoft recebido) e só então escreve no Firestore com um service account de confiança.

- **Vantagem**: a validação de "quem pode fazer o quê" sai do cliente (que pode ser adulterado) e vai para um ambiente controlado.
- **Melhor opção para**: publicar/desativar período, aprovar/recusar troca, editar `teams`/`members` no dashboard futuro, gerar `audit_logs`.
- **Custo**: Cloud Functions no plano gratuito (Spark) têm limite de invocações externas/rede; dependendo do volume, pode exigir o plano Blaze (pago, com cota gratuita generosa antes de cobrar). Isso é uma decisão de custo que precisa ser tomada explicitamente, não assumida.

### Opção D — Manter app direto no Firestore, só para teste interno

Continuar como está hoje (regras em modo teste ou equivalente), mas **documentar isso como temporário**, nunca como arquitetura final.

- **Quando é aceitável**: exatamente o momento atual — validação interna, poucos usuários, dados já reais mas o impacto de um erro é administrável (o ADM sabe reverter, como já foi feito nesta sessão).
- **Quando deixa de ser aceitável**: no momento em que a escala publicada via Firebase passar a ser a fonte oficial para o time inteiro, sem supervisão constante do ADM.

### Recomendação

Nenhuma decisão de arquitetura final é tomada nesta spec. A recomendação é: **Opção D até o fim dos testes internos** → **Opção C para as ações sensíveis** (publicar, aprovar, editar cadastro) tão logo haja capacidade de implementar Cloud Functions → **Opção B como pré-requisito de B/C se as regras precisarem diferenciar usuários de forma fina** (a Opção C não estritamente exige Firebase Auth se a Function validar o token Microsoft diretamente, o que evita a integração da Opção B por mais tempo).

## 5. Rules por coleção (conceitual — não implementar ainda)

Pseudocódigo de intenção, não sintaxe final de `firestore.rules`:

```
teams:
  read: usuário autenticado (qualquer)
  write: admin do time (teams.adminEmails) ou ADM global — nunca usuário comum

members:
  read: usuário autenticado, filtrado por teamId do próprio usuário
  write: admin do time ou ADM global

work_patterns / shift_definitions:
  read: usuário autenticado, filtrado por teamId
  write: admin do time ou ADM global

schedule_periods:
  read:
    - se active == true: qualquer membro autenticado do mesmo teamId
    - se active == false (rascunho): só ADM
  write: só ADM (create/update de rascunho, publicar, desativar)
  // campo "active" é o mais sensível deste documento — tratar como escrita crítica

schedule_assignments:
  read: membro do time, só se o schedule_period correspondente tiver active == true
        (ou o próprio ADM, sempre)
  write: só ADM/importador — nunca apagar, só upsert
  delete: nunca, para ninguém

oncall_periods / oncall_assignments:
  mesma lógica de schedule_periods / schedule_assignments

source_files / import_jobs:
  read: só ADM (não expor nome de arquivo, warnings/errors de parsing para usuário comum)
  write: só ADM/importador
  delete: nunca

shift_swap_requests:
  read:
    - requester lê a própria solicitação
    - target lê a solicitação destinada a ele
    - aprovador lê solicitações do(s) time(s) em que é aprovador
  create: requester, só em nome do próprio e-mail
  update:
    - target só pode mudar para ACEITA/RECUSADA (destino), nunca para estados de aprovador
    - requester só pode cancelar enquanto PENDENTE_TECNICO_DESTINO
    - aprovador só pode mudar para APROVADA_COORDENADOR/RECUSADA_COORDENADOR, e só se listado como aprovador do time da solicitação
    - transições inválidas (fora de ShiftSwapStatus.canTransitionTo) devem ser rejeitadas
  delete: nunca

audit_logs (ainda não implementado):
  read: ADM/admin do time, restrito ao próprio teamId
  create: só via Cloud Function (nunca direto do app cliente)
  update: nunca
  delete: nunca
```

## 6. Plano de implementação em fases

- **FASE 7i-1** — esta spec (`docs/spec/22-FIREBASE-SEGURANCA-RULES-E-AUTH.md`). Só documentação.
- **FASE 7i-2** — estudar integração de autenticação Firebase com a identidade Microsoft já usada (MSAL). Só estudo/spec de viabilidade; não alterar o login MSAL existente, não quebrar OneDrive/Graph.
- **FASE 7i-3** — escrever `firestore.rules` reais, testadas **num ambiente de teste** (Firebase Emulator Suite ou projeto Firebase separado de teste) — nunca aplicadas ao projeto `escalaici` de produção nesta fase.
- **FASE 7i-4** — mover as ações mais sensíveis (publicar escala/plantão, desativar período, aprovar/recusar troca, futura edição de `teams`/`members`) para Cloud Functions, se a Opção C for confirmada como caminho. Reavaliar custo (plano Blaze) antes de decidir.
- **FASE 7i-5** — implementar `audit_logs` de fato (hoje só modelado na spec 21, sem coleção/gravação real), registrando quem publicou/desativou/aprovou o quê e quando.
- **FASE 7i-6** — aplicar as rules definitivas em produção, com checklist de validação (seção 7) rodado antes e depois, e plano de rollback (reverter para as regras anteriores, ou para modo mais permissivo temporário, se algo quebrar inesperadamente para usuários reais).

Cada fase acima é pequena e isolada, seguindo o mesmo padrão já usado nas fases 7a–7f: uma spec/prompt por fase, revisão antes de avançar para a próxima.

## 7. Checklist de segurança antes de produção

Rodar esta lista antes de aplicar qualquer rule real em produção (fase 7i-6), e de novo depois de aplicar:

- [ ] app continua lendo a escala ativa do Firebase quando existir (`ActiveScheduleGateway`);
- [ ] app continua caindo no fallback local/demo/offline quando não houver período ativo ou a leitura falhar;
- [ ] ADM continua conseguindo importar preview (`FirebaseImportScreen`);
- [ ] ADM continua conseguindo publicar período (`SchedulePublishService.publishSchedulePeriod`/`publishOnCallPeriod`);
- [ ] ADM continua conseguindo desativar período (rollback);
- [ ] usuário comum **não** consegue publicar nem desativar período (testar diretamente contra o Firestore, não só pela UI do app);
- [ ] usuário comum **não** consegue editar `schedule_assignments`/`oncall_assignments`/`schedule_periods` diretamente;
- [ ] usuário comum só vê dados do próprio `teamId` (testar com um segundo time, se existir);
- [ ] troca de escala (`shift_swap_requests`) continua funcionando para requester, target e aprovador, cada um dentro do seu próprio papel;
- [ ] dados antigos (documentos gravados antes das rules) continuam legíveis/compatíveis — nenhuma regra nova deve exigir um campo que documentos antigos não têm, sem um plano de migração.

## Regras obrigatórias desta fase

- somente documentação — nenhum código, nenhuma regra do Firestore, nenhuma configuração do Firebase Console foi alterada;
- não alterar `app/build.gradle.kts`, não mudar versão, não rodar build;
- não aplicar rules reais no projeto `escalaici`;
- não mexer no MSAL/login atual.

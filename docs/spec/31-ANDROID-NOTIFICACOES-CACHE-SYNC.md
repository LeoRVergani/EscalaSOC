# Spec: Notificações, cache e sync incremental no Android

> Este documento é **spec-only**. Nenhuma fase aqui descrita autoriza
> alterar código, Gradle, Firebase Console, versionCode/versionName, ou
> gerar APK. É complementar às specs 22/23 (segurança/auth) e 30 (decisão
> Firebase Auth) — aqui o foco é UX de notificação e eficiência de
> sincronização, não autenticação.

## 0. Correção importante antes de tudo: parte disto já existe

Antes de propor fases novas, uma auditoria de código encontrou que **duas
das cinco funcionalidades pedidas já estão implementadas**, com um padrão
diferente do que este documento originalmente cogitava (WorkManager) —
usam `AlarmManager`. Isso muda o que as fases futuras precisam
efetivamente construir:

- **Notificação de nova versão do app: já existe.**
  `data/update/AppUpdateCheckScheduler.kt` + `AppUpdateCheckReceiver.kt`
  já rechecam `version.json` a cada 24h via `AlarmManager.set(RTC_WAKEUP,
  ...)` (auto-reagendando), comparam `versionCode` remoto vs.
  `BuildConfig.VERSION_CODE`, e postam uma notificação real no canal
  `"app_updates"` ("Atualização disponível") que abre `MainActivity` ao
  tocar. **O requisito (A) da seção 2 já está resolvido em produção.**
- **Lembretes de turno já existem** (não pedido explicitamente aqui, mas
  relevante para não colidir): `data/notifications/NotificationScheduler.kt`
  + `ShiftNotificationReceiver.kt` agendam alarmes por dia (até 21 dias à
  frente, limite de 512 alarmes) no canal `"shift_reminders"`, disparados a
  cada recarga de cache (`LoggedScheduleSyncCoordinator.reschedule(scale)`).
- **`POST_NOTIFICATIONS` (Android 13+) já é solicitado** em tempo de
  execução, em `MainActivity.kt`.
- **Nenhum `WorkManager`/`PeriodicWorkRequest` existe hoje** — toda a
  infraestrutura de agendamento atual é `AlarmManager`. Adicionar
  WorkManager (seção 7) seria, portanto, uma dependência genuinamente
  nova, não uma troca de uma coisa já presente.
- **Nenhum Firebase Cloud Messaging (FCM)** existe hoje — confirmado
  ausente em `app/build.gradle.kts` e `gradle/libs.versions.toml`.

O resto deste documento assume esse estado real. O plano de fases (seção 9)
foi ajustado para não repetir o que já está pronto.

## 1. Problemas atuais

- Cache local já existe (`LoggedScheduleCacheStorage`), mas é um **snapshot
  único e inteiro** em `SharedPreferences` (uma chave, um blob JSON com
  `member`, `team`, `teamId`, `scaleName`, `scale` completo, `assignments`,
  `plantao`, `lastSyncAt`) — sem versionamento por campo/dia. Todo
  `refresh()` é sempre um **full sync**: não existe hoje o conceito de
  "buscar só o que mudou".
- O botão de atualizar (`CalendarScreen`/`PlantaoScreen`) já existe e já
  usa um `Mutex` para não disparar sincronizações simultâneas — mas sempre
  refaz a leitura completa do Firestore, mesmo se nada mudou.
- Usuário **não é avisado** quando a própria escala muda (ex.: coordenador
  move um turno de Manhã para Tarde) — hoje só descobre abrindo o app.
- Usuário **não é avisado** de eventos de troca de escala (nova
  solicitação recebida, aceite/recusa, aprovação/recusa do responsável) —
  a tela de Solicitações (`ShiftSwapScreen`) só carrega dados ao abrir
  (`LaunchedEffect(email)`), sem polling nem listener, e não há badge de
  pendências na navegação.
- App já lida bem com offline no sentido de "cair para o cache" (
  `fallbackFrom` no coordinator), mas isso não é o mesmo que sync
  incremental — é só resiliência a falha de rede, não economia de leitura.
- Notificação de versão nova **já existe** (ver seção 0) — o problema aqui
  não é "criar", é eventualmente reavaliar se deve migrar de AlarmManager
  para WorkManager junto com o resto, ou deixar como está.

## 2. Requisitos

### A) Nova versão — já implementado, ver seção 0

Nenhuma ação nova necessária aqui além de, no futuro, decidir se vale
migrar `AppUpdateCheckScheduler` de `AlarmManager` para `WorkManager` por
consistência com o resto (não obrigatório).

### B) Troca de escala

- avisar quando houver nova solicitação para o usuário (ele é o `target`);
- avisar quando outra pessoa aceitar/recusar (ele é o `requester`);
- avisar quando o responsável aprovar/recusar (ele é `requester` ou
  `target`, dependendo do fluxo já modelado em `ShiftSwapRequestStatus`);
- ao tocar, abrir a tela de Solicitações/Trocas (`ShiftSwapScreen`), já
  existente.
- **Gap real hoje**: nenhum mecanismo detecta essas mudanças fora de abrir
  a tela manualmente — precisa de uma checagem periódica (seção 7) que
  compare o estado das solicitações do usuário contra a última checagem.

### C) Alteração da escala

Exemplo do enunciado: usuário trabalharia quinta de manhã; coordenador
mudou para quinta à tarde; app deve notificar "Sua escala de quinta mudou
de Manhã para Tarde"; ao abrir, mostrar detalhe; usuário pode clicar em
"Entendi"; registrar localmente que reconheceu.

- **Gap real hoje**: `schedule_assignments` não tem histórico de mudança
  nem campo de quem/quando alterou; o app não compara "o que eu tinha em
  cache" com "o que veio agora" turno a turno — só sobrescreve tudo.
  Precisa de: (1) o dashboard gerar um registro de mudança (seção 3), e
  (2) o app comparar/exibir/reconhecer esse registro.

### D) Cache

- abrir o app deve mostrar o cache imediatamente — **já funciona assim**
  hoje (`restoreCachedOrLocal()` é chamado antes de qualquer rede, a
  partir de `AuthGate.kt`);
- Firebase atualiza depois, se necessário — **já acontece** (`refresh()`
  automático pós-auth);
- sem internet, manter cache — **já funciona** (`fallbackFrom`);
- não ficar em loading infinito — **já é o comportamento atual**, mas vale
  reforçar como requisito não-regressivo para qualquer mudança futura.
- **Gap real**: o cache guarda um snapshot completo, não metadados leves
  que permitam decidir "preciso baixar de novo?" sem já ter baixado tudo.

### E) Sync incremental

- se nada mudou, não baixar tudo — depende de um metadado leve de versão
  (seção 3) que hoje não existe em `schedule_periods`;
- se só um dia mudou, atualizar só aquele dia quando possível — depende de
  `schedule_change_events` (seção 3) ou de uma query filtrada por
  `updatedAt` em `schedule_assignments` (precisa do campo, que hoje não
  existe consistentemente);
- se mudou o período inteiro, baixar tudo de novo — isso já é o
  comportamento atual (é o único modo que existe).

## 3. Modelo recomendado (proposta — não implementar ainda)

Campos novos sugeridos em `schedule_periods`:

```
version: number
updatedAt: timestamp
changeVersion?: number
```

Campos novos sugeridos em `schedule_assignments`:

```
updatedAt: timestamp
updatedBy: string
changeReason?: string
```

Nova coleção sugerida: `schedule_change_events`

```
eventId
teamId
periodId
memberEmail
scaleName
assignmentId
date
oldShiftName
newShiftName
oldStartDateTime
newStartDateTime
message
createdAt
createdBy
acknowledgedBy?: string[]
acknowledgedAt?: timestamp
type: "SCHEDULE_CHANGED"
```

Nova coleção opcional: `user_notifications`

```
notificationId
teamId
targetEmail
targetScaleName
type: APP_UPDATE | SCHEDULE_CHANGED | SWAP_REQUEST | SWAP_ACCEPTED | SWAP_APPROVED | SWAP_REJECTED
title
message
entityId
read
acknowledged
createdAt
expiresAt
```

**Observação**: essas coleções/campos pertencem ao domínio do dashboard
(FASE 8d em diante, repositório separado). Quem passaria a **gravar**
`schedule_change_events`/`user_notifications` seria o fluxo de publicação
do dashboard (ex.: ao publicar um período, diffar contra o período ativo
anterior e gerar os eventos) — não o app Android. O Android seria só
**leitor** dessas coleções. Nenhuma escrita foi implementada em nenhum dos
dois repositórios nesta fase.

## 4. Estratégia de cache local

Estado local recomendado, evoluindo o que já existe em
`LoggedScheduleCacheStorage` (que hoje já tem `member`, `teamId`,
`scaleName`, `scale`, `scheduleAssignments`, `plantao`, `lastSyncAt`):

Campos novos a **adicionar** (não substituem os atuais):

```
activePeriodId
scheduleVersion       // espelha schedule_periods.version
scheduleUpdatedAt     // espelha schedule_periods.updatedAt
onCallPeriodId
onCallUpdatedAt
lastFullSyncAt
lastDeltaSyncAt
lastNotificationCheckAt
```

Regra proposta:

1. Renderizar o cache imediatamente (já é o comportamento hoje).
2. Depois, verificar metadados leves (`schedule_periods.version`/
   `updatedAt` do período ativo) — uma leitura pequena, não a escala
   inteira.
3. Se `version` bate com o cache, não baixar `schedule_assignments`.
4. Se `version` mudou, buscar `schedule_change_events` (ou assignments
   com `updatedAt` maior que `lastDeltaSyncAt`) em vez do período inteiro,
   quando possível.
5. Se não for possível resolver por delta (ex.: mudança estrutural grande,
   ou o app não tem certeza de estar sincronizado), cair para full sync —
   o comportamento atual de `refresh()` continua sendo o fallback seguro.

## 5. Estratégia de sync

Funções futuras propostas (nomes ilustrativos, não é assinatura final):

```
checkForAppUpdate()                          // já existe hoje, via AppUpdateCheckScheduler
syncLoggedUserSchedule(forceFull: Boolean = false)
checkScheduleDelta()
fetchChangedAssignmentsSince(lastSyncAt)
fetchUserNotificationsSince(lastCheckAt)
acknowledgeNotification(notificationId)
acknowledgeScheduleChange(eventId)
```

Regras:

- botão "Atualizar" continua chamando o equivalente a
  `syncLoggedUserSchedule(forceFull=false)` — tenta delta primeiro, cai
  para full se necessário; não deve ficar "menos confiável" do que o
  `refresh()` atual;
- se a sincronização falhar, mantém o cache (comportamento já existente,
  `fallbackFrom`);
- full sync só quando necessário (delta indisponível ou mudança grande
  detectada);
- não disparar várias sincronizações simultâneas — reaproveitar o padrão
  de `Mutex` que `LoggedScheduleSyncCoordinator` já usa hoje.

## 6. Notificações Android

Confirmado hoje: `POST_NOTIFICATIONS` já é pedido em tempo de execução
(`MainActivity.kt`); já existem dois canais (`"app_updates"`,
`"shift_reminders"`) usando `AlarmManager` + `NotificationCompat` +
`PendingIntent` para abrir a tela certa. O padrão a seguir para os canais
novos é o mesmo já em uso, não um mecanismo diferente:

Canais propostos (novos):

- `schedule_changes` — para o requisito (C);
- `shift_swaps` — para o requisito (B).

Canais já existentes (não recriar, não colidir):

- `app_updates` (já existe);
- `shift_reminders` (já existe, não fazia parte do pedido original mas
  precisa ser considerado para não duplicar infraestrutura).

Regras gerais (consistentes com o que já é feito hoje):

- `NotificationChannel` por tipo, canal criado uma vez (idempotente);
- payload da notificação simples, sem dados sensíveis demais (nome do
  turno, data, e um resumo — não payloads inteiros de escala);
- `PendingIntent` abrindo a tela correta (`ShiftSwapScreen` para B,
  detalhe da escala para C, já é o padrão usado em `app_updates`).

## 7. WorkManager

Hoje **não existe** `WorkManager` no projeto (confirmado: sem dependência
`work-runtime` em `app/build.gradle.kts` nem em `gradle/libs.versions.toml`).
Adicionar seria uma dependência nova, não uma troca de algo já presente —
isso é um ponto de atenção explícito para quem revisar/aprovar a fase de
implementação (viola, à primeira vista, "não adicionar dependências", mas
essa restrição é desta spec docs-only; uma fase de implementação futura
precisará decidir e aprovar essa dependência especificamente).

Proposta (não implementar ainda):

- usar `WorkManager` para checagem periódica combinada (troca de escala +
  eventos de alteração de escala), em vez de expandir mais
  `AlarmManager` para esses dois novos casos;
- mínimo prático de 15 minutos entre checagens (limite do próprio
  `WorkManager` para `PeriodicWorkRequest`);
- respeitar bateria/rede (`Constraints` de rede disponível, não exigir
  carregando/idle a menos que necessário);
- **não** usar listener realtime permanente em background — só checagem
  leve e periódica;
- a checagem deve ser leve: `version.json` (redundante com o
  `AppUpdateCheckScheduler` atual — decidir se migra ou mantém os dois em
  paralelo), notificações/eventos do usuário (`user_notifications`ou
  `schedule_change_events` filtrados por e-mail/teamId), e metadata de
  `schedule_periods` (só `version`/`updatedAt`, não os assignments).

**Não implementar nesta fase.** Se/quando implementado, decidir
explicitamente se os agendamentos existentes (`shift_reminders`,
`app_updates`) migram para `WorkManager` também, ou continuam em
`AlarmManager` — não é obrigatório unificar, mas rodar dois mecanismos de
agendamento em paralelo aumenta a superfície de manutenção.

## 8. FCM futuro

Confirmado ausente hoje. Fica para fase futura, pelo mesmo motivo já
documentado na spec 23 (`docs/spec/23-FIREBASE-AUTH-MSAL-VIABILIDADE.md`):
FCM é melhor para notificação quase instantânea, mas disparo automático
seguro (ex.: notificar todo o time quando o coordenador publica) precisa de
alguma lógica confiável do lado do servidor (Cloud Function, Cloud Run, ou
o próprio dashboard fazendo o trabalho de "quem precisa ser notificado" de
forma auditável) — mais complexidade e possivelmente custo (plano Blaze),
que este documento não recomenda assumir agora. Começar com WorkManager +
eventos no Firestore (polling leve) é suficiente para o volume atual do
time.

## 9. Plano de fases

- **FASE 7k-0** — este documento (spec docs-only).
- ~~FASE 7k-1 — notificação de nova versão~~ **já existe** (ver seção 0);
  removida do plano como "a fazer". Se necessário, uma fase futura pode
  revisar/consolidar esse fluxo junto com os canais novos, mas não é um
  gap a resolver.
- **FASE 7k-2** — melhorar cache local (campos novos da seção 4) e um
  primeiro sync incremental básico: checagem de `schedule_periods.version`
  antes de baixar assignments completos, mantendo full sync como
  fallback.
- **FASE 7k-3** — `schedule_change_events` (lado dashboard: gerar; lado
  Android: ler, exibir, "Entendi") e notificação de alteração de escala
  (canal `schedule_changes`). **Ainda não implementada.** O nome "FASE 7k-3"
  também foi usado, por pedido direto, para uma correção de bug urgente e
  não relacionada (período variável 26→25 da escala importada localmente) —
  ver a seção "FASE 7k-3 — correção de bug: período variável 26→25" no fim
  deste documento. Os dois usos coexistem por coincidência de numeração;
  quando esta fase (schedule_change_events) for implementada, considerar
  renumerar para FASE 7k-3b ou 7k-6 para evitar ambiguidade.
- **FASE 7k-4** — notificações de troca de escala (canal `shift_swaps`),
  cobrindo os três eventos da seção 2(B).
- **FASE 7k-5** — introduzir `WorkManager` para as checagens periódicas de
  7k-3/7k-4 (e decidir se `app_updates`/`shift_reminders` migram junto).
- **FASE 7k-6** — avaliar FCM, só se o volume/latência justificar o custo
  extra de infraestrutura.

## 10. Riscos

- Notificação pode não aparecer sem permissão no Android 13+ — mitigado
  parcialmente: `POST_NOTIFICATIONS` já é solicitado hoje, mas o usuário
  pode negar; qualquer fluxo novo de notificação precisa lidar com a
  permissão negada sem quebrar o resto do app (já é o padrão dos canais
  existentes, mas precisa ser mantido nos novos).
- `WorkManager` não é instantâneo — mínimo de ~15 min entre execuções;
  não serve para "avisar na hora", só para "avisar em breve".
- Rodar `AlarmManager` (existente) e `WorkManager` (novo) em paralelo
  aumenta a superfície de manutenção e pode confundir debugging de "por
  que essa notificação não chegou" — decisão explícita necessária na FASE
  7k-5 sobre unificar ou não.
- Firestore listeners em tempo real (não recomendados nesta spec) podem
  gastar leitura/bateria se usados errado — por isso a recomendação
  explícita de não usá-los agora (seção 11).
- Sem Firebase Auth no Android (spec 30), Firestore Rules restritivas
  continuam pausadas — qualquer leitura nova (`schedule_change_events`,
  `user_notifications`) roda sob o mesmo modelo de acesso client-side
  atual, sem proteção adicional de rules até essa decisão avançar.
- Notificações não devem carregar dados sensíveis demais no payload —
  título/mensagem curtos, sem dump de dados pessoais de terceiros (ex.: a
  notificação de troca de escala não deveria expor detalhes de outra
  pessoa além do necessário para identificar a solicitação).
- Comparar a escala inteira localmente (turno a turno) pode ser pesado se
  feito sempre, especialmente em dispositivos mais fracos — por isso a
  ênfase em basear a decisão de "precisa comparar?" num campo de versão
  leve (`schedule_periods.version`) antes de qualquer comparação
  turno-a-turno.
- Adicionar WorkManager é uma dependência Gradle nova (confirmado ausente
  hoje) — precisa de aprovação explícita numa fase de implementação, não
  está implícito neste documento docs-only.

## 11. Recomendação

- Não usar listener realtime permanente agora.
- Não usar FCM agora.
- Não recriar a notificação de nova versão — ela já existe; só revisar se
  fizer sentido, como parte de uma consolidação futura, não como um gap.
- Começar pela seção 4 (cache com metadados leves) e um sync incremental
  básico (FASE 7k-2), que já entrega o benefício de "não baixar tudo toda
  hora" sem depender de nenhuma coleção nova.
- Dashboard deve, no futuro, ser quem cria os eventos pequenos de
  alteração (`schedule_change_events`) — é o lado que já sabe o que mudou
  no momento da publicação; o Android não deveria tentar inferir isso
  sozinho comparando snapshots.
- App deve baixar apenas delta quando possível; manter full sync como
  fallback confiável (é o comportamento de hoje, não deve regredir).
- Introduzir `WorkManager` só quando houver de fato uma checagem periódica
  nova para rodar (FASE 7k-3/7k-4) — não adicionar a dependência
  antecipadamente "por via das dúvidas".

## Regras desta tarefa (FASE 7k-0, docs-only)

- somente documentação — nenhum código, Gradle, dependência, Firebase
  Console, versionCode/versionName ou APK foi alterado ou gerado;
- não mexer no dashboard nem no KMP Lab (repositórios separados, só
  referenciados aqui para contexto);
- não alterar `LoggedScheduleCacheStorage.kt`, `AppUpdateManager.kt`,
  `NotificationScheduler.kt` ou qualquer outro arquivo de código.

## FASE 7k-2 — Cache v2 e sync inteligente

Implementada (com código, ao contrário da FASE 7k-0 acima, que era só
spec). Sem nenhuma dependência nova — `WorkManager`/FCM/Room/Hilt/Retrofit
não foram adicionados, conforme decidido nesta spec.

### O que foi implementado

**`LoggedScheduleState.kt`** ganhou os metadados leves propostos na seção 4
(nomes ligeiramente ajustados para bater com os campos reais do domínio):
`activeSchedulePeriodId`, `activeScheduleUpdatedAt`, `activeOnCallPeriodId`,
`activeOnCallUpdatedAt`, `lastFullSyncAt`, `lastAttemptedSyncAt`,
`cachedAt`, `cacheSchemaVersion`. `assignmentsCount`/`onCallAssignmentsCount`
foram feitos **derivados** (`val` computado a partir das listas já
existentes) em vez de campos persistidos separados — evita uma contagem
que poderia ficar dessincronizada da lista real.

**`LoggedScheduleCacheStorage.kt`** persiste os campos novos no mesmo JSON
único (`putNullable`, mesmo padrão já usado). Um cache salvo antes desta
fase (schema v1) continua carregando normalmente — os campos novos vêm
como `null`/`cacheSchemaVersion = 1` via `stringOrNull`/`has()`, exatamente
como o resto do arquivo já fazia para campos opcionais. Nenhum token ou
senha é persistido (não havia antes, continua não havendo).

**`LoggedScheduleSyncCoordinator.refresh()`** ganhou um parâmetro novo,
`forceFull: Boolean = false` (é a função `syncLoggedUserSchedule` da seção
5, com o nome original mantido para não precisar alterar as telas que já a
chamam). Comportamento novo, quando `forceFull = false` (padrão):

1. Antes de baixar qualquer coisa, busca só o documento do período ativo
   (`scheduleRepository.getActiveSchedulePeriod(teamId)` /
   `onCallRepository.getActiveOnCallPeriod(teamId)` — essas funções **já
   existiam** e já eram leituras só-do-período, sem assignments; a
   novidade é comparar o resultado com o cache antes de decidir buscar
   mais).
2. Se `periodId` e `updatedAt` do período ativo forem **idênticos** ao que
   já estava em cache (e o time não mudou, e já havia uma escala/plantão
   em cache) → **não busca os assignments de novo**, reaproveita
   `previous.scale`/`previous.scheduleAssignments`/`previous.plantao`.
3. Caso contrário (mudou, ou é a primeira sincronização, ou a checagem
   leve falhou) → cai para o comportamento anterior: busca tudo via
   `ActiveScheduleGateway.loadActiveScheduleSnapshot`/
   `loadActiveOnCallResult`, exatamente como antes desta fase.
4. Escala e plantão são avaliados **de forma independente** — dá para
   pular a escala e mesmo assim buscar o plantão de novo, ou vice-versa.

**Nota sobre a palavra "version" da spec original (seção 3/9):** não existe
um campo numérico `version`/`changeVersion` em `schedule_periods` hoje —
confirmado nos modelos Kotlin (`SchedulePeriod`/`OnCallPeriod` não têm esse
campo) e nos mappers Firestore. O que existe, sempre populado e sempre
lido, é `updatedAt: Instant` — é isso que a checagem leve usa como sinal de
mudança (`periodId` + `updatedAt` iguais = nada mudou). Um campo `version`
numérico dedicado continua sendo uma ideia válida para o dashboard
introduzir no futuro (ver spec 22/29 do dashboard), mas não foi necessário
para esta fase.

**Mensagens de feedback** (`feedbackMessage`, mostradas pelas telas que já
liam esse campo): `"Dados atualizados"` quando algo foi baixado de fato,
`"Nenhuma alteração encontrada"` quando a checagem leve confirmou que nada
mudou (nem escala nem plantão), e a mensagem de falha já existente
(`"Não foi possível atualizar. Mantendo dados salvos."`) quando nada pôde
ser confirmado.

**Cache só é regravado quando há conteúdo confirmado válido** (mudou
ou foi confirmado como atual) — no caminho de falha total (exceção capturada
no `catch`), o cache em disco **não é sobrescrito**, só o estado em memória
reflete a tentativa (`lastAttemptedSyncAt`), preservando literalmente
"se falhar, mantém o cache salvo".

**Notificação de lembrete de turno** (`NotificationScheduler.reschedule`)
só é chamada quando a escala foi **de fato** baixada de novo (não na
checagem leve confirmando "sem alteração") — evita reagendar os mesmos
alarmes sem necessidade. `NotificationScheduler.kt` em si **não foi
alterado**, só o ponto de chamada no coordinator ficou mais seletivo.

### Telas — nenhuma mudança necessária

`CalendarScreen.kt` e `PlantaoScreen.kt` **não foram alterados**. Os dois
já:
- chamam `LoggedScheduleSyncCoordinator.refresh(context, showMessage = true)`
  no botão "Atualizar" (o `forceFull` novo usa o padrão `false`, que é
  exatamente o comportamento "sync inteligente" desejado);
- já desabilitam o botão via `enabled = !syncState.isLoading`;
- já exibem `syncState.feedbackMessage ?: syncState.errorMessage` (Plantão
  também considera `plantaoMessage`).

Como essas telas só leem `LoggedScheduleSyncCoordinator.state`
reativamente (não têm lógica própria de sync), as novas mensagens e o
comportamento de pular o download aparecem automaticamente, sem precisar
tocar nesses arquivos. `TodayScreen.kt`/`AlertsScreen.kt` não têm botão de
atualizar e continuam como consumidores passivos do mesmo estado.

### Logs adicionados

Tag reaproveitada: `"EscalaSOCGlobalSync"` (já existia). Linhas novas
(`Log.d`, discretas):
- cache carregado (`schemaVersion`, `cachedAt`, contagens);
- sync ignorado por já estar em andamento;
- escala/plantão sem alteração (metadados iguais, não baixou assignments);
- escala/plantão sincronizados por completo (com `periodId` e contagem).

`Log.w` de falha (`"Falha no sync global da escala"`) continua como já
estava.

### Validação

- `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache` — **BUILD SUCCESSFUL**.
- `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew testDebugUnitTest --no-configuration-cache` — **BUILD SUCCESSFUL**.
- `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew connectedDebugAndroidTest --no-configuration-cache` — **não concluído**: o emulador `EscalaSOC_API_37` estava com `/data` em 91% de uso e a instalação do APK de teste falhou com
  `INSTALL_FAILED_INSUFFICIENT_STORAGE` (problema de espaço do emulador,
  não do código). O app principal instalou e rodou normalmente via
  `adb install` direto.
- QA manual no emulador (`~/scripts/start-emulator.sh`):
  - App instalado e aberto sem crash (`logcat` sem `FATAL EXCEPTION`).
  - Permissão `POST_NOTIFICATIONS` concedida sem problema.
  - **Modo Demo** (usuário "Teste SOC A"): Hoje/Escala carregaram
    normalmente com o novo formato de `LoggedScheduleState`; botão
    "Atualizar escala" tocado 3x seguidas não travou nem duplicou
    chamadas, mostrou corretamente `"Modo Demo não usa o Firebase."`
    (esse caminho não passa pelo Firestore, então não exercita a
    checagem leve/sync inteligente em si — só confirma que o formato de
    estado novo não quebra o app).
  - **Login Microsoft real com Firestore não foi testado nesta fase** —
    exige autenticação MSAL interativa (mesma limitação já registrada nas
    fases do dashboard, FASE 8f/8f-1: não há como completar um OAuth
    interativo sem um navegador/sessão do usuário). Os cenários 1–3 do
    enunciado (cache vazio → full sync; reabrir → sync leve sem baixar
    tudo; botão Atualizar sem duplicar) foram validados por: (a) leitura
    cuidadosa da lógica implementada, (b) compilação bem-sucedida, (c) o
    smoke test em Demo confirmando que a app não quebra com o novo
    formato de estado/cache. **Ainda não foram validados ponta-a-ponta
    contra dados reais do Firestore.**
  - Cenário 5 (plantão sem período): já é o comportamento existente
    (mensagem "Nenhum plantão publicado para seu time"), não alterado por
    esta fase — não precisou de novo teste específico.

### Limitações

- Sem um campo `version` numérico no Firestore, a checagem leve depende de
  `updatedAt` bater exatamente — qualquer grava do dashboard que não
  atualize `updatedAt` (não deveria acontecer, já que `SchedulePublishService`
  sempre grava esse campo) faria a checagem achar "sem mudança" incorretamente.
  Isso é uma dependência implícita do lado do dashboard continuar
  disciplinado em sempre atualizar `updatedAt` — não uma garantia
  estrutural.
- Continua sendo full-sync no nível do **período inteiro**: se só um dia
  mudou dentro do mesmo período, ainda baixa todos os assignments do
  período de novo (não há como saber "só esse dia mudou" sem
  `schedule_change_events`, que é o escopo da FASE 7k-3).
- A checagem leve faz uma leitura extra a cada sync (o documento do
  período) mesmo quando o resultado é "mudou, baixar tudo" — nesse caso
  há uma pequena redundância, porque `ActiveScheduleGateway` também lê o
  período internamente. Aceitável: é uma leitura de documento único, não
  uma lista de assignments.
- Testes reais contra Firestore com um usuário Microsoft autenticado
  continuam pendentes (ver seção de validação).

## FASE 7k-3 — correção de bug: período variável 26→25

Não confundir com o item "FASE 7k-3" da seção 9 (`schedule_change_events`,
ainda não implementado) — mesma numeração, escopo diferente, coincidência de
nome pedida diretamente pelo usuário.

### Causa raiz (parte 1 — parser)

Ver `docs/spec/04-PARSER-ESCALA.md`, seção "FASE 7k-3": `ScaleWorkbookParser`
tinha limites fixos de 30 linhas/colunas que cortavam o 31º dia de qualquer
período `26→25` de 31 dias (ex.: `26/07/2026 a 25/08/2026` virava
`26/07/2026 a 24/08/2026` com 30 dias).

### Causa raiz (parte 2 — propagação para Hoje/Escala)

`TodayScreen` e `CalendarScreen` leem
`LoggedScheduleSyncCoordinator.state.scale ?: ScaleSession.lastParseResult` —
ou seja, sempre que `state.scale` (o estado do fluxo "Troca de escala"
Microsoft/Firebase desta mesma spec) não é nulo, ele tem prioridade sobre o
resultado de uma importação local recém-feita. Antes desta correção, nada
atualizava `state.scale` quando o usuário importava um `.xls` manualmente ou
pelo Dropbox (`ScaleSessionCoordinator.saveImportedScale`/
`saveDownloadedScale` só atualizavam `ScaleSession`), então:

- numa mesma sessão, se `state.scale` já tivesse qualquer valor anterior
  (cache Firebase de um login anterior, ou o snapshot de `Modo Demo`), Hoje e
  Escala continuavam mostrando esse valor antigo mesmo depois de "Escala
  analisada e salva com sucesso" na tela Importar;
- ao reabrir o app, `AuthGate` chama
  `ScaleSessionCoordinator.loadPersistedScale()` (atualiza `ScaleSession`
  corretamente a partir do arquivo persistido) e, logo em seguida,
  `LoggedScheduleSyncCoordinator.restoreCachedOrLocal()` — que, se existir um
  cache salvo em `LoggedScheduleCacheStorage` para o e-mail logado (do fluxo
  Firebase), sobrescrevia `state` com esse cache antigo incondicionalmente.

### Correção

- `LoggedScheduleSyncCoordinator.applyLocalImport(result)` (novo): aplica o
  resultado de uma importação local imediatamente a `state` (`source =
  ScheduleSource.LOCAL`), limpando os metadados de período do Firestore
  (`activeSchedulePeriodId`/`activeScheduleUpdatedAt`) para que a próxima
  sincronização real (se o usuário estiver logado) não assuma "sem mudança"
  com base num período de um domínio diferente. Chamado a partir de
  `ScaleSessionCoordinator.loadPersistedScale`/`saveImportedScale`/
  `saveDownloadedScale`, logo após `ScaleSession.updateParseResult(...)`.
- `restoreCachedOrLocal` só usa o cache salvo em disco se ele não estiver
  desatualizado frente ao período já importado localmente
  (`ScaleSession.lastParseResult`) — comparação simples por `periodEnd`. Isso
  evita que um cache Firebase salvo antes da importação local sobreviva a um
  restart do app e volte a mostrar o período antigo.
- `ScaleSessionCoordinator.saveImportedScale`/`saveDownloadedScale` passam a
  retornar `null` (em vez de persistir) quando o resultado do parser não é
  válido (`errors` não vazio, sem dias, sem colaborador/período) — a escala
  anterior é preservada. Antes, um parse com erro ainda era salvo como escala
  ativa (gap real encontrado no fluxo Dropbox: o erro só era checado
  **depois** de já ter chamado `saveDownloadedScale`).

### Validação manual (emulador, `Modo Demo`)

Importação manual de um arquivo sintético de 31 dias (26/07–25/08/2026, sem
dados reais) confirmou: período/dias corretos na tela Importar, Hoje e
Escala refletindo o novo período **sem reiniciar o app**, navegação
julho→agosto no calendário, e persistência após `force-stop` + reabertura.
"Procurar escalas" (Dropbox) também foi testado e baixou o arquivo real
publicado (`Escala-SOC-Controle-Atual.xls`), que já está com o período
correto (`2026-07-26 a 2026-08-25`, 31 dias) — mesma convergência entre
importação manual e Dropbox. Login Microsoft real (para exercitar o cache
Firebase `LoggedScheduleCacheStorage` ponta-a-ponta) não foi testado, mesma
limitação de OAuth interativo já registrada na FASE 7k-2.

Concluído. FASE 7j-3 — Sincronização global Firebase pós-login.

## Causa raiz

`CalendarScreen` e `PlantaoScreen` faziam leituras Firebase próprias (`ActiveScheduleGateway`) e guardavam resultado em estado local da tela. `TodayScreen` e `AlertsScreen` continuavam lendo apenas `ScaleSession`, então o app ficava com duas verdades: Escala via Firebase, Hoje/Alertas via local/demo.

## Arquivos criados

- `data/session/LoggedScheduleState.kt`
- `data/session/LoggedScheduleCacheStorage.kt`
- `data/session/LoggedScheduleSyncCoordinator.kt`

## Arquivos alterados nesta fase

- `data/schedule/ActiveScheduleGateway.kt`
- `data/schedule/MemberRepository.kt`
- `data/schedule/FirestoreMemberRepository.kt`
- `data/session/LoggedMemberResolver.kt`
- `ui/auth/AuthGate.kt`
- `ui/home/TodayScreen.kt`
- `ui/calendar/CalendarScreen.kt`
- `ui/plantao/PlantaoScreen.kt`
- `ui/alerts/AlertsScreen.kt`
- `ui/swap/RequestSwapDialog.kt`
- `ui/components/PremiumComponents.kt`
- `app/build.gradle.kts`

## Sync global

`LoggedScheduleSyncCoordinator` agora é a fonte observável comum:

- restaura cache/local no boot;
- se houver login real, resolve `members.email == userEmail` e usa o `teamId` do membro;
- busca `schedule_periods` ativo e `schedule_assignments`;
- seleciona a escala por `scaleName` ou `memberEmail`;
- busca `oncall_periods` ativo por `teamId`;
- expõe `LoggedScheduleState` para Hoje, Escala, Plantão, Alertas e Solicitação de troca;
- impede refresh simultâneo com `Mutex`.

## Cache local

`LoggedScheduleCacheStorage` salva em `SharedPreferences` JSON simples:

- e-mail normalizado do usuário;
- membro/time;
- escala convertida (`ScaleParseResult`);
- assignments completos do período;
- plantão;
- `lastSyncAt`.

Não salva token, senha nem credencial. Se o Firebase falhar/offline, o app mantém cache/local.

## Botão Atualizar

Escala e Plantão chamam a mesma função:

`LoggedScheduleSyncCoordinator.refresh(context, showMessage = true)`

O botão fica desabilitado enquanto `state.isLoading == true`. O feedback é centralizado: "Dados atualizados" ou "Não foi possível atualizar. Mantendo dados salvos."

## Telas

- Hoje: usa `LoggedScheduleSyncCoordinator.state.scale` antes de cair no local/demo.
- Escala: não busca Firebase diretamente; usa o estado global e o mesmo refresh central.
- Plantão: usa `state.plantao`, busca por `teamId`, mostra "Nenhum plantão publicado para seu time" quando não houver período ativo, e remove hardcode visível de "Plantão COSI".
- Alertas: gera alertas sobre a escala global, com fallback local.
- Solicitação de troca: usa `scheduleAssignments` globais para descobrir o turno do colega quando a fonte é Firebase/cache; XLS fica só como fallback local.

## Versionamento

- `versionCode = 29`
- `versionName = "1.20.0"`

## Validação

Comando executado:

`JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache`

Resultado: `BUILD SUCCESSFUL` em 1m23s. Warnings restantes são deprecations pré-existentes do MSAL e `Icons.Filled.Help`.

`git diff --check`: limpo.

## Observação de worktree

Antes desta fase já havia alterações não commitadas em AppUpdate/LoginScreen e arquivos novos de AppUpdate. Elas foram preservadas e não fazem parte da implementação da FASE 7j-3.

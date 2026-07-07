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

---

## Complemento em 2026-07-07 — teste real MSAL/Firebase e APK local

Após login corporativo real no emulador, a conta `lvergani@ici.tec.br` autenticou com sucesso via Microsoft Graph (`/me` HTTP 200), mas inicialmente a tela Escala mostrou "Não encontramos sua escala para esta conta". A causa foi a ponte de identidade: os `members`/`schedule_assignments` importados da planilha podem vir sem e-mail, então a resolução apenas por `members.email == userEmail` não encontrava o colaborador real quando não havia cache local.

Correções aplicadas:

- `LoggedScheduleSyncCoordinator`: quando a busca global por e-mail não encontra membro, tenta resolver no time padrão `soc` usando o prefixo do e-mail contra `scaleName`; o aviso `memberNotFound` só aparece se também não houver escala carregada.
- `ActiveScheduleGateway`: além de `expectedScaleName` e `memberEmail`, seleciona a escala pelo prefixo do e-mail quando ele bate com `schedule_assignments.scaleName` (ex.: `lvergani@ici.tec.br` → `lvergani`).
- `SettingsScreen`: Perfil passa a preferir `LoggedScheduleSyncCoordinator.state.scale` e mostra "Escala sincronizada do Firebase", fonte `firebase:soc:soc_202606` e colaborador identificado.
- `.gitignore`: adicionada regra para ignorar diretórios `build/` aninhados, evitando artefatos em `referencias/`.

Também entraram no APK/commit final as alterações de AppUpdate/LoginScreen que já estavam pendentes antes desta rodada, para que o commit corresponda ao APK testado.

Versionamento final do APK local:

- `versionCode = 30`
- `versionName = "1.20.1"`
- APK: `app/build/outputs/apk/debug/app-debug.apk`
- SHA-256: `13b2c6da7f55b86b550130de85257f404209ee0eb9b90447cb71e81b09326190`

Não foi publicado no Dropbox:

- não foi copiado para `/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`;
- não foi atualizado `/home/lvergani/Downloads/dropbox_update_scripts/version.json`.

Validação executada:

- `git diff --check` limpo.
- `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew testDebugUnitTest --no-configuration-cache` — **BUILD SUCCESSFUL**.
- `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache` — **BUILD SUCCESSFUL**.
- `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew connectedDebugAndroidTest --no-configuration-cache` — **BUILD SUCCESSFUL**; 3 testes finalizados, 1 smoke test `SKIPPED`.

Teste manual no emulador `EscalaSOC_API_37`:

- Login corporativo real abriu MSAL/Chrome Custom Tab e retornou ao app.
- Hoje: `lvergani`, Manhã `07:00 → 13:00`, período `26 jun. - 25 jul. 2026`.
- Escala: período `26/06/2026 a 25/07/2026`, `lvergani`, colegas do dia e botão "Solicitar troca".
- Solicitação de troca: diálogo abriu com colegas reais e foi fechado sem enviar.
- Alertas: fonte Firebase `firebase:soc:soc_202606`, analista `lvergani`, 0 críticos.
- Perfil: conta corporativa conectada e resumo da escala Firebase correto.
- Plantão: sem crash; exibiu "Nenhum plantão publicado para seu time", estado esperado para o dado atual.
- Logcat filtrado sem `FATAL EXCEPTION` do pacote `br.com.leorvergani.escalasoc`.

---

## Publicação local em 2026-07-07 — pasta `dropbox_update_scripts`

O usuário pediu para gerar o APK e o `version.json` na pasta oficial de atualização usando a chave correta.

Comando executado:

`JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache`

Resultado: **BUILD SUCCESSFUL**.

Arquivos preparados:

- `/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`
- `/home/lvergani/Downloads/dropbox_update_scripts/version.json`

Metadados publicados no `version.json`:

- `versionCode = 30`
- `versionName = "1.20.1"`
- `releaseNotes` e `changelog` preenchidos.

Validação:

- `aapt dump badging` confirmou `package='br.com.leorvergani.escalasoc'`, `versionCode='30'`, `versionName='1.20.1'`.
- `apksigner verify --verbose --print-certs` confirmou assinatura válida por APK Signature Scheme v2.
- Certificado usado: `CN=EscalaSOC, OU=SOC, O=ICI, L=Local, ST=BR, C=BR`.
- SHA-256 do APK: `13b2c6da7f55b86b550130de85257f404209ee0eb9b90447cb71e81b09326190`.
- `cmp` confirmou que o APK da pasta é idêntico a `app/build/outputs/apk/debug/app-debug.apk`.

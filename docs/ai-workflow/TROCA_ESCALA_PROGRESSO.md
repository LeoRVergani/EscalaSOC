# Troca de Escala - Progresso

Log de execução por fase do fluxo Claude (arquiteto/revisor) + Codex (executor).

---

## FASE 1 — Sessão Microsoft para usuário comum

- Data/hora: 2026-07-05 17:10
- Fase: FASE 1 — Sessão Microsoft para usuário comum
- Objetivo: permitir que o técnico comum entre com conta Microsoft corporativa (reaproveitando `MicrosoftAuthManager.signIn()`), guardar essa sessão localmente e tentar associar automaticamente com o colaborador da escala.
- Executor: Codex (via `docs/ai-workflow/NEXT_CODEX_PROMPT.md`).
- Arquivos criados:
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/session/UserSessionStorage.kt`
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/session/UserSession.kt`
- Arquivos alterados:
  - `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt` (novo card "Conta corporativa" abaixo do card ADM, sem alterar o card ADM)
  - `app/build.gradle.kts` (`versionCode` 14 → 15, `versionName` 1.8.1 → 1.9.0)
- Revisão Claude:
  - `git diff --stat` e `git diff --check` limpos.
  - `git diff` revisado linha a linha: mudança aditiva, sem tocar `ScaleSession.kt`, `MicrosoftAuthManager.kt`, `MicrosoftGraphClient.kt`, `MicrosoftGraphModels.kt`, parser, admin, cloud, update, `AndroidManifest.xml` ou `docs/spec/`.
  - Confirmado reuso de `ScaleParseResult.validCollaborators()` e `Context.findActivity()` já existentes (sem duplicar código).
  - Nenhum token, authorization code, refresh token ou access token é armazenado/logado — só `userEmail`/`userDisplayName`.
  - Card "Administração da escala" intacto.
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL**, confirmado de forma independente por Claude (além do relatório do Codex em `docs/ai-workflow/CODEX_RESULT.md`). Únicos avisos são deprecations pré-existentes (MSAL `acquireTokenSilentAsync`/`acquireToken`/`signIn`, `Icons.Filled.Help`), não introduzidos por esta fase.
- Problemas encontrados: nenhum. Não foi necessário prompt de correção.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 1 - sessão Microsoft para usuário comum`).
- Próxima etapa: FASE 2 — Modelos e repositório Firebase da troca (bloqueada por criação de projeto Firebase/`google-services.json`, que é decisão/ação do usuário).

### Teste manual (QA)

- Build debug instalado e aberto no emulador `EscalaSOC_API_37`.
- Confirmado visualmente: card "Administração da escala" (ADM) inalterado; novo card "Conta corporativa" aparece logo abaixo, separado, com visual dark premium consistente.
- Para exercitar os dois estados (deslogado/logado) sem depender de conta Microsoft real, foi adicionado um botão temporário "Simular login (debug)" — gated por `BuildConfig.DEBUG`, sem tela de senha, sem tocar em `MicrosoftAuthManager` — que preenche `UserSession`/`UserSessionStorage` com um e-mail fake (`teste.dev@ici.tec.br`). Estado logado (nome, e-mail, "Sair da conta") e logout testados com sucesso.
- Essa alteração de debug foi **revertida** (`git checkout --`) imediatamente após o teste e **não foi commitada**; `git diff HEAD` confirmado vazio antes de prosseguir.
- **Login Microsoft real não foi executado** — está na lista de paradas obrigatórias do MODO MAESTRO (exige conta corporativa real e aprovação de permissões). Fica pendente de teste manual pelo usuário em dispositivo/conta real.

---

## FASE 3a — Modelos de dados da troca (sem Firebase)

- Data/hora: 2026-07-05 17:35
- Fase: FASE 3a — Modelos de dados da troca (sem Firebase, sem repositório)
- Objetivo: criar os modelos Kotlin puros da troca de escala (status, participante, turno resumido, solicitação), sem nenhuma dependência de Firebase e sem interface de repositório, para desbloquear a modelagem antes da criação do projeto Firebase pelo usuário.
- Decisão de escopo: a FASE 3 original da spec (modelos + repositório Firestore) foi dividida em 3a (modelos, executada agora) e 3b (repositório Firestore, bloqueada), por decisão explícita do usuário durante o MODO MAESTRO. O usuário também pediu explicitamente para não criar `ShiftSwapRepository` nesta etapa e consolidar tudo em um único arquivo `ShiftSwapModels.kt`.
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh` (script criado pelo usuário para automatizar `codex exec` + revisão + build).
- Arquivo criado:
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapModels.kt`
    - `enum ShiftSwapStatus` com os 8 status oficiais da spec.
    - `data class ShiftSwapShiftSummary` (data, `ShiftType` reaproveitado de `domain/model/ShiftType.kt`, label, horário início/fim).
    - `data class ShiftSwapParticipant` (email, displayName, scaleName).
    - `data class ShiftSwapRequest` compondo os dois acima + todos os campos de auditoria/estado da spec (`createdAt`, `updatedAt`, `targetRespondedAt`, `coordinatorRespondedAt`, `coordinatorEmail`, `coordinatorName`, `rejectReason`, `notes`, `sourceScalePeriod`, `sourceScaleVersionOrImportDate`).
    - Funções puras `validNextStatuses()`, `canTransitionTo()`, `isFinalStatus`, implementando exatamente as transições válidas de `docs/spec/13-TROCA-DE-ESCALA-FLUXOS-E-ESTADOS.md`.
- Revisão Claude:
  - `git status`, `git diff --stat`, `git diff --check` conferidos: nenhum arquivo pré-existente alterado, só o arquivo novo e o `CODEX_RESULT.md`.
  - Conteúdo do arquivo lido linha a linha: sem import de Firebase/Firestore/Google, reaproveita `ShiftType` existente (não duplicado), campos batem com `docs/spec/12-TROCA-DE-ESCALA-MODELO-DE-DADOS.md`, transições batem com `docs/spec/13-TROCA-DE-ESCALA-FLUXOS-E-ESTADOS.md`.
  - Nenhum `ShiftSwapRepository` criado, conforme pedido.
  - `versionCode`/`versionName` não alterados (correto — mudança estrutural sem efeito funcional, conforme `docs/spec/09-RELEASE-E-VERSIONAMENTO.md`).
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL** (rodado pelo script e novamente por Claude via `git diff --check`). Únicos avisos são deprecations pré-existentes (MSAL, `Icons.Filled.Help`), não relacionados a esta fase.
- Problemas encontrados: nenhum. Não foi necessário prompt de correção.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 3a - modelos de dados da troca`).
- Próxima etapa: **FASE 3b — Repositório Firestore**, bloqueada. Precisa do usuário: criar projeto Firebase, ativar Firestore, gerar/baixar `google-services.json`. Só depois disso o MODO MAESTRO gera o próximo `NEXT_CODEX_PROMPT.md`.

---

## FASE 3b — Repositório Firestore da troca de escala

- Data/hora: 2026-07-05 18:15
- Fase: FASE 3b — Repositório Firestore da troca de escala
- Objetivo: adicionar Firebase/Firestore mínimo ao projeto e implementar o repositório real da troca de escala (`ShiftSwapRepository` + `FirestoreShiftSwapRepository` + mapeador), usando os modelos da FASE 3a, sem UI, sem Cloud Functions, sem push.
- Pré-requisito do usuário: projeto Firebase `escalaici` criado, Firestore ativado, `app/google-services.json` colocado localmente em `app/` (package_name confirmado por Claude antes da tarefa).
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh`.
- Auditoria prévia (Claude, antes de gerar o prompt):
  - confirmado `app/google-services.json` existe e `package_name` bate com `br.com.leorvergani.escalasoc`;
  - confirmado projeto 100% Kotlin DSL, nenhum plugin/dependência Firebase pré-existente;
  - confirmado `settings.gradle.kts` já resolve `google()`/`mavenCentral()`, sem necessidade de mudança de repositório;
  - identificado que `google-services.json` NÃO estava no `.gitignore` — corrigido por Claude (`/app/google-services.json` adicionado ao `.gitignore`, commit `b747890`), seguindo o mesmo padrão de `keystore.properties`/`local.properties`;
  - pesquisado versões atuais: plugin `com.google.gms.google-services` 4.5.0, `firebase-bom` 34.15.0, sem sufixo `-ktx` (descontinuado).
- Arquivos criados:
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapRepository.kt` — interface com 9 operações `suspend fun` (`createRequest`, `acceptByTarget`, `refuseByTarget`, `approveByCoordinator`, `rejectByCoordinator`, `cancelByRequester`, `listSentByEmail`, `listReceivedByEmail`, `listAwaitingCoordinator`), todas retornando `Result<T>`.
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/FirestoreShiftSwapRepository.kt` — implementação usando `FirebaseFirestore.getInstance()`, coleção `shift_swap_requests`; mudanças de status rodam em `firestore.runTransaction` (lê o documento, valida `current.status.canTransitionTo(nextStatus)` usando a função já existente da FASE 3a, só então grava); conversão `Task`→`suspend` via `suspendCancellableCoroutine` manual (sem `kotlinx-coroutines-play-services`), tudo em `Dispatchers.IO`.
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/swap/ShiftSwapFirestoreMapper.kt` — achata/desachata `ShiftSwapRequest` para os nomes de campo flat da spec 12; `Instant` ↔ `com.google.firebase.Timestamp`; `LocalDate`/`LocalTime` ↔ `String` ISO-8601; leitura defensiva (retorna `null` em documento inválido/desconhecido em vez de lançar exceção).
- Arquivos alterados:
  - `gradle/libs.versions.toml` — versões `googleServices`/`firebaseBom`, libs `firebase-bom`/`firebase-firestore`, plugin `google-services`.
  - `build.gradle.kts` (raiz) — `alias(libs.plugins.google.services) apply false`.
  - `app/build.gradle.kts` — plugin `google-services` aplicado **condicionalmente** (`if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")`, mesmo padrão do `keystorePropertiesFile.exists()` já usado no arquivo); dependências `firebase-bom`/`firebase-firestore` incondicionais (não exigem o arquivo para compilar); `versionCode` 15 → 16, `versionName` 1.9.0 → 1.10.0.
- Revisão Claude:
  - `git status`, `git diff --stat`, `git diff --check` conferidos: só os arquivos esperados, nenhum whitespace/conflito.
  - `ShiftSwapModels.kt` confirmado intocado (`git diff --stat` vazio para esse arquivo); `AdminConfig.kt` confirmado intocado; nenhum arquivo em `ui/`, `data/admin/`, `data/parser/`, `data/cloud/`, `data/update/`, `data/session/` alterado.
  - Nenhum `firestore.rules` ou pasta `functions/` criada.
  - Nenhum `Log.*`/`println` nos 3 arquivos novos — confirmado via grep.
  - Lógica de transição de status revisada linha a linha: usa `canTransitionTo`/`validNextStatuses` da FASE 3a (não reimplementa); `cancelByRequester` fica automaticamente restrito a partir de `PENDENTE_TECNICO_DESTINO` porque é o único status de onde `CANCELADA_SOLICITANTE` é uma transição válida no mapa da FASE 3a — sem necessidade de checagem especial extra.
  - Plugin `google-services` confirmado aplicado condicionalmente (build local, que tem o arquivo, mostrou a task `:app:processDebugGoogleServices` rodando; em uma máquina sem o arquivo essa task simplesmente não existiria e o build continuaria passando).
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL** (rodado pelo script com Codex e novamente por Claude, de forma independente, ambos sem erro). Avisos são só as deprecations pré-existentes de MSAL/`Icons.Filled.Help`.
- Problemas encontrados: nenhum. Não foi necessário prompt de correção.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 3b - repositorio Firestore da troca`).
- Riscos/observações para o futuro:
  - Regras de segurança do Firestore (modo teste vs. produção, configuradas no console pelo usuário) ainda não foram criadas/ajustadas nesta fase — leitura/escrita podem falhar em runtime dependendo do modo escolhido no console. Isso é esperado; será tratado em fase de segurança dedicada (`docs/spec/16-*.md`).
  - Nenhuma validação de identidade/autorização acontece no repositório (ex.: não valida se quem chama `approveByCoordinator` é de fato coordenador) — por design desta fase; a spec exige que isso seja reforçado com Cloud Functions/regras server-side antes de uso real (FASE 7/`docs/spec/14-*.md`).
- Próxima etapa: **FASE 4 — Tela Solicitações** (pedidos recebidos e enviados), consumindo `ShiftSwapRepository`/`FirestoreShiftSwapRepository`. Não depende de nenhuma parada obrigatória adicional — pode prosseguir quando o usuário autorizar.

---

## FASE 4 — Tela Solicitações (Trocas de escala)

- Data/hora: 2026-07-05 18:45
- Fase: FASE 4 — Tela Solicitações (Trocas de escala)
- Objetivo: criar a tela para o técnico comum ver pedidos de troca recebidos/enviados, aceitar/recusar recebidos pendentes e cancelar enviados pendentes, usando `ShiftSwapRepository`/`FirestoreShiftSwapRepository` (FASE 3b) e `UserSession` (FASE 1). Sem criação de solicitação nova, sem coordenador.
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh`.
- Arquivo criado:
  - `app/src/main/java/br/com/leorvergani/escalasoc/ui/swap/ShiftSwapScreen.kt` — tela seguindo o mesmo padrão visual/estrutural de `PlantaoScreen.kt` (header com voltar, `SocCard`s). Mostra mensagem de login quando `!UserSession.isLoggedIn`; senão carrega "Recebidos"/"Enviados" via `FirestoreShiftSwapRepository` em coroutine, com loading/erro/vazio independentes por seção; mapeia `ShiftSwapStatus` para texto simples em português (sem termos técnicos); ações "Aceitar"/"Recusar" (recebidos) e "Cancelar" (enviados) só aparecem quando `status == PENDENTE_TECNICO_DESTINO`; recarrega as listas após qualquer ação.
- Arquivos alterados:
  - `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt` — novo parâmetro `onOpenSwap`, novo card "Trocas de escala" com botão "Ver minhas solicitações", inserido entre "Conta corporativa" e "Notificações"; cards "Administração da escala" e "Conta corporativa" não tiveram o conteúdo alterado.
  - `app/src/main/java/br/com/leorvergani/escalasoc/ui/navigation/EscalaSocApp.kt` — novo estado `swapOpen`, reproduzindo exatamente o padrão já usado para `plantaoOpen`/`PlantaoScreen`; troca de aba reseta os dois estados; abrir uma tela fecha a outra (nunca as duas abertas ao mesmo tempo); bottom navigation não foi alterada.
  - `app/build.gradle.kts` — `versionCode` 16 → 17, `versionName` 1.10.0 → 1.11.0.
- Revisão Claude:
  - `git status`, `git diff --stat`, `git diff --check` conferidos (1 aviso de espaço em branco no relatório do Codex, corrigido por Claude antes do commit — não afetava código);
  - `git diff` completo lido: nenhum arquivo de `data/swap/`, `data/session/`, parser/admin/cloud/update ou outras telas alterado; bottom navigation intacta (Hoje/Escala/Importar/Alertas/Perfil);
  - nenhum `Log.*`/`println` na tela nova;
  - conferido que os textos exibidos não usam termos técnicos ("Firestore", "Firebase", "status", "backend");
  - **incidente durante a revisão, corrigido na hora**: ao reverter um botão de debug temporário criado por Claude só para QA manual (`git checkout --` em `SettingsScreen.kt`), o comando também desfez sem querer a mudança legítima do Codex nesse mesmo arquivo (o card "Trocas de escala"/`onOpenSwap`), já que `checkout` restaura o arquivo inteiro para o último commit. Claude reaplicou manualmente o diff original do Codex (conferido byte a byte contra o diff revisado antes do incidente) e rodou o build de novo para confirmar. Lição registrada: ao reverter uma mudança de QA feita por cima de um arquivo que o Codex também alterou nesta mesma fase, usar reversão cirúrgica (edição pontual) em vez de `git checkout --` no arquivo inteiro.
- Teste manual (QA) no emulador `EscalaSOC_API_37`:
  - Estado deslogado: card "Trocas de escala" visível no Perfil; ao abrir, mostra exatamente "Entre com sua conta corporativa para ver suas solicitações."; trocar de aba fecha a tela e volta ao normal (Hoje renderizado corretamente depois).
  - Estado logado (via botão de debug temporário, revertido depois, não commitado): telas "Recebidos"/"Enviados" carregaram e mostraram "Nenhuma solicitação recebida."/"Nenhuma solicitação enviada." — **confirma que a integração real com o Firestore (plugin `google-services` + `firebase-firestore` + `FirestoreShiftSwapRepository`) funciona de ponta a ponta em ambiente real**, não só em teoria. Log verificado sem nenhuma linha de Firebase/Firestore contendo dado sensível.
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL** (Codex + Claude, de forma independente, mais uma terceira vez depois de corrigir o incidente de revisão acima).
- Problemas encontrados: só o incidente de revisão descrito acima (corrigido antes do commit, sem impacto no resultado final). Nenhum prompt de correção foi necessário para o Codex.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 4 - tela solicitacoes`).
- Próxima etapa: **FASE 5 — Solicitar troca a partir da Escala** (botão "Solicitar troca" ainda não existe). Sem paradas obrigatórias pendentes.

---

## FASE 5 — Solicitar troca a partir da Escala

- Data/hora: 2026-07-05 19:15
- Fase: FASE 5 — Solicitar troca a partir da Escala
- Objetivo: permitir que o técnico logado solicite troca a partir de um dia/turno da tela Escala, gravando uma `ShiftSwapRequest` real no Firestore com status `PENDENTE_TECNICO_DESTINO`.
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh`.
- Arquivo criado:
  - `app/src/main/java/br/com/leorvergani/escalasoc/ui/swap/RequestSwapDialog.kt` — diálogo auto-contido (`AlertDialog`), sem navegação nova: mostra "Entre com sua conta corporativa..." se não logado; "Selecione seu nome na escala..." se sem `ScaleSession.selectedCollaborator`; "Nenhum colega disponível para troca." se a lista de colegas ficar vazia; senão, passo 1 (grade de `CollaboratorChip`, reaproveitada de `CollaboratorComponents.kt`, excluindo o próprio usuário) e passo 2 (confirmação com o texto exato pedido). Ao confirmar, busca o turno do colega no mesmo dia via `DayShiftsReader.readShiftsForDate` (mesma leitura isolada já usada em `TeamOnDutyCard`), monta o `ShiftSwapRequest` e chama `FirestoreShiftSwapRepository.createRequest`.
- Arquivo alterado:
  - `app/src/main/java/br/com/leorvergani/escalasoc/ui/calendar/CalendarScreen.kt` — só a função `RealDayDetailCard`: estado local `showRequestSwapDialog`, botão discreto "Solicitar troca" visível somente quando `day.type.isWorkShift`, abre `RequestSwapDialog`. Nenhuma outra função do arquivo foi tocada.
  - `app/build.gradle.kts` — `versionCode` 17 → 18, `versionName` 1.11.0 → 1.12.0.
- **Decisão de design registrada (e-mail do colega)**: o app ainda não tem diretório real de e-mails corporativos por colaborador da escala. O e-mail do destinatário é derivado combinando o nome do colega (normalizado, minúsculo, sem espaços) com o domínio do e-mail de quem está logado — ex.: logado `fulano@ici.tec.br` + colega `altaborda` → `altaborda@ici.tec.br`. Comentário no código deixa isso explícito como simplificação desta fase, a ser substituída por um diretório real de usuários numa fase futura.
- Revisão Claude:
  - `git status`, `git diff --stat`, `git diff --check` conferidos: nenhum arquivo de `data/swap/`, sessão, `DayShiftsReader.kt` ou `CollaboratorComponents.kt` editado (só usados); `CalendarScreen.kt` alterado somente dentro de `RealDayDetailCard` (conferido via `git diff` mostrando só 2 hunks nessa função);
  - nenhum `Log.*`/`println` no arquivo novo;
  - todos os textos exigidos conferidos byte a byte: "Entre com sua conta corporativa para solicitar troca.", "Selecione seu nome na escala antes de solicitar troca.", "Você quer solicitar troca deste turno com $colega?", "Solicitação enviada.", "Não foi possível enviar a solicitação. Tente novamente.", "Não foi possível identificar o turno de $colega nesse dia.";
  - validações confirmadas: não permite trocar consigo mesmo (colega atual excluído da lista), não permite sem turno válido (botão só aparece com `day.type.isWorkShift`).
- **Incidente durante o QA, corrigido antes do commit**: ao simular login para testar (mesmo botão de debug temporário das fases anteriores), desta vez a reversão foi feita com uma edição pontual (`Edit`, removendo exatamente o bloco adicionado) em vez de `git checkout --` no arquivo inteiro — lição aplicada do incidente da FASE 4. `git diff` do arquivo ficou vazio após a reversão, confirmando que voltou exatamente ao estado commitado, sem perder nenhuma mudança de fase anterior.
- Teste manual (QA) completo no emulador `EscalaSOC_API_37`, de ponta a ponta, com sessão de teste local (não commitada):
  - Selecionado dia 06/07/2026 (Manhã, 07:00→13:00) na Escala; botão "Solicitar troca" apareceu; dia de folga (05/07) corretamente NÃO mostrou o botão.
  - Diálogo abriu excluindo "Ivergani" (usuário atual) da lista de colegas; escolhido "altaborda"; confirmação mostrou exatamente "Você quer solicitar troca deste turno com altaborda?".
  - Ao confirmar: "Solicitação enviada." — gravação real no Firestore confirmada.
  - Aberto "Trocas de escala" > Enviados (FASE 4): o pedido apareceu com `altaborda@ici.tec.br`, "Seu turno: Manhã, 06/07", "Turno de altaborda@ici.tec.br: Manhã, 06/07" (turno do colega identificado corretamente via `DayShiftsReader` — bate com o card "Quem trabalha nesse dia"), "Status: Aguardando colega", "Criada em: 05/07/2026", botão "Cancelar" disponível — **confirma o pipeline completo de ponta a ponta: Escala → diálogo → Firestore → tela de Solicitações**, funcionando em ambiente real.
  - Observação de UX menor, não bloqueante e fora do escopo desta fase: como `target.displayName` fica `null` (não temos o nome de exibição real do colega, só o `scaleName`), a tela de Solicitações (FASE 4) mostra o e-mail derivado em vez do nome da escala nesse card específico. Não é um bug — é consequência direta da limitação de diretório já documentada; puramente cosmético, pode ser revisado numa fase de polimento futura.
  - Solicitação de teste (`altaborda@ici.tec.br`, 06/07/2026) ficou registrada no Firestore do projeto `escalaici`; não foi cancelada/removida, fica como dado de teste visível para quem quiser conferir no console.
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL** (Codex + Claude, de forma independente, incluindo depois de reverter a alteração de debug).
- Problemas encontrados: só o incidente de reversão descrito acima, tratado com a lição da FASE 4 (edição pontual em vez de `checkout` do arquivo inteiro) — sem impacto no resultado final.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 5 - solicitar troca a partir da escala`).
- Próxima etapa: **FASE 6 — Tela Coordenador / Aprovações**, que exige criar `AdminConfig.ALLOWED_COORDINATOR_EMAILS` (separado de `ALLOWED_ADMIN_EMAILS`) — recomenda-se confirmar com o usuário os e-mails reais dos coordenadores antes de gerar o próximo prompt, conforme parada obrigatória do MODO MAESTRO ("informar e-mails reais dos coordenadores").

---

## FASE 6a — Atualizar spec multi-time (somente documentação)

- Data/hora: 2026-07-05 19:35
- Fase: FASE 6a — Atualizar spec multi-time
- **Mudança de arquitetura decidida pelo usuário**: não haverá `AdminConfig.ALLOWED_COORDINATOR_EMAILS` global. O app passa a suportar múltiplos times do ICI (SOC, NOC, futuros), cada um com seus próprios aprovadores/admins guardados no Firestore (coleção `teams`), não numa lista fixa embarcada no APK. A antiga FASE 6 (Coordenador) foi dividida em 6a (esta) até 6f.
- Objetivo desta sub-fase: atualizar `docs/spec/` para refletir a nova arquitetura multi-time, sem tocar em nenhum código.
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh`.
- Arquivo criado:
  - `docs/spec/19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md` — documento principal da nova arquitetura: terminologia oficial ("Time", "Aprovações", "Aprovador", "Administração de times", evitando "coordenador" em texto novo), separação de papéis (ADM da escala x Administração de times x Aprovador x Técnico), modelo `TeamConfig`, coleção Firestore `teams` (com exemplos `soc`/`noc` exatamente como pedido pelo usuário), novos campos `teamId`/`teamName` em `ShiftSwapRequest`, regra de escopo de aprovação por time, compatibilidade com campos já existentes (`coordinatorEmail`/`coordinatorName`/status `*_COORDENADOR` mantidos por não exigirem migração), bootstrap via `ALLOWED_ADMIN_EMAILS`, seleção de time ativo, fallback temporário `"soc"`, modo de teste com 3 usuários fake (debug only), e pendência documentada de renomear "Plantão COSI" → "Plantão" na UI (com localização exata em `PlantaoScreen.kt`).
- Arquivos alterados (edições pontuais, nada removido):
  - `docs/spec/11-TROCA-DE-ESCALA-AUTENTICACAO-E-PAPEIS.md` — nota no topo apontando para o doc 19 como fonte atual sobre papéis/aprovação.
  - `docs/spec/14-TROCA-DE-ESCALA-FIREBASE.md` — nota no topo sobre a nova coleção `teams`.
  - `docs/spec/12-TROCA-DE-ESCALA-MODELO-DE-DADOS.md` — adicionados campos `teamId`/`teamName` na lista de campos de `ShiftSwapRequest`.
  - `docs/spec/13-TROCA-DE-ESCALA-FLUXOS-E-ESTADOS.md` — "Fluxo 4 - Coordenador responde" renomeado para "Fluxo 4 - Aprovador responde", terminologia ajustada, nota de escopo por time adicionada, referência a `ALLOWED_COORDINATOR_EMAILS` removida do texto.
  - `docs/spec/15-TROCA-DE-ESCALA-TELAS-E-UX.md` — seção "Tela Aprovações" e "Perfil" com terminologia "aprovador"/"time" no lugar de "coordenador"; adicionado item "seleção de time ativo" no Perfil.
- Revisão Claude:
  - `git status`/`git diff --name-only` conferidos: **nenhum arquivo `.kt`/`.kts`/`AndroidManifest.xml` foi tocado**, só os 5 arquivos de spec + 1 novo;
  - conteúdo do novo arquivo 19 conferido linha a linha contra o texto exato fornecido no prompt — idêntico, sem desvios;
  - diffs dos 5 arquivos existentes conferidos: só as notas/edições pedidas, nenhum conteúdo histórico removido (a única alteração "extra" foi a remoção de uma linha em branco final em 2 arquivos, sem efeito de conteúdo);
  - `git diff --check` limpo.
- Build: não aplicável (regra do projeto para alteração só de documentação); `versionCode`/`versionName` não alterados.
- Problemas encontrados: nenhum. Não foi necessário prompt de correção.
- Commit gerado: ver commit seguinte a este log (`docs(swap): fase 6a - spec multi-time e aprovadores`).
- Próxima etapa: **FASE 6b — Modelos e repositório de times** (`TeamConfig`, `TeamRepository`, `FirestoreTeamRepository`, ler/gravar coleção `teams`), sem UI ainda. Não depende de nenhuma parada obrigatória adicional (Firebase/Firestore já configurado desde a FASE 3b).

---

## FASE 6b — Modelos e repositório de times

- Data/hora: 2026-07-05 19:50
- Fase: FASE 6b — Modelos e repositório de times (sem UI)
- Objetivo: criar a base de dados dos times (`TeamConfig`) e o repositório Firestore correspondente, seguindo `docs/spec/19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md`, sem nenhuma UI ainda.
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh`.
- Arquivos criados (novo pacote `data/team/`):
  - `TeamModels.kt` — `data class TeamConfig` com os 8 campos exatos da spec (`teamId`, `teamName`, `plantaoLabel`, `active`, `approverEmails`, `adminEmails`, `createdAt`, `updatedAt`) + funções puras `hasApprover(email)`/`hasAdmin(email)` com comparação normalizada (trim + lowercase).
  - `TeamRepository.kt` — interface com as 8 operações pedidas (`listActiveTeams`, `getTeamById`, `createTeam`, `updateTeam`, `isApproverOfAnyActiveTeam`, `listTeamsWhereApprover`, `isAdminOfAnyTeam`, `listTeamsWhereAdmin`), todas `suspend fun` retornando `Result<T>`, mesmo padrão de `ShiftSwapRepository`.
  - `FirestoreTeamRepository.kt` — implementação com `FirebaseFirestore`, coleção `teams`, documento com ID = `teamId`. Checagens de aprovador/admin buscam times ativos (`whereEqualTo("active", true)`, filtro de igualdade simples — não precisa de índice composto) ou todos os times, e filtram em Kotlin com `hasApprover`/`hasAdmin` — evitando `whereArrayContains`, que exigiria índice composto ainda não configurado. `Task`→`suspend` via `suspendCancellableCoroutine` manual, mesmo padrão de `FirestoreShiftSwapRepository`. Tudo em `Dispatchers.IO`.
  - `TeamFirestoreMapper.kt` — conversão `TeamConfig` ↔ documento Firestore, `Instant` ↔ `Timestamp`, leitura defensiva (documento inválido retorna `null`).
- Revisão Claude:
  - `git status` conferido: só o pacote novo `data/team/` + `CODEX_RESULT.md`; nenhum arquivo de `data/swap/`, sessão, UI ou build tocado;
  - os 4 arquivos lidos por completo e conferidos linha a linha contra a especificação do prompt — campos, assinaturas de método e comportamento de filtragem batem exatamente;
  - `versionCode`/`versionName` confirmados inalterados (`18`/`1.12.0`), conforme regra de "sem alteração funcional visível";
  - nenhum `Log.*`/`println` no pacote novo;
  - `git diff --check` limpo.
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL** (Codex e Claude, de forma independente).
- Problemas encontrados: nenhum. Não foi necessário prompt de correção.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 6b - modelos e repositorio de times`).
- Próxima etapa: **FASE 6c — Administração de times** (tela simples para cadastrar time/aprovadores/admins, liberada como bootstrap para `ALLOWED_ADMIN_EMAILS`, sem torná-los aprovadores automaticamente). Sem paradas obrigatórias adicionais.

---

## FASE 6a.1 — Atualizar spec com "Modo Demo completo" (somente documentação)

- Data/hora: 2026-07-05 20:15
- Fase: FASE 6a.1 — Atualizar spec com Modo Demo completo
- **Mudança de plano decidida pelo usuário**: antes da tela "Administração de times", será implementado um Modo Demo completo (usuários fake, time `soc-demo`, escala fake, área debug) para validar o fluxo inteiro (solicitar → aceitar → aprovar) sem depender de conta Microsoft real nem da escala real. "Administração de times" foi reagendada de FASE 6c para FASE 6d. FASE 6b (modelos/repositório de times) permanece concluída e commitada, nada foi desfeito.
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh`.
- Arquivo alterado:
  - `docs/spec/19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md` — nova seção "Modo Demo completo (somente debug)" (objetivo, usuários fake, time fake `soc-demo` no Firestore, escala/calendário fake local com os 4 turnos oficiais e casos exigidos — Noite, Madrugada, dias sobrepostos, folgas —, plantão fake só de texto "Plantão", área debug com as ações pedidas, regras de segurança/isolamento — nunca release, nunca token, limpeza restrita a `teamId == "soc-demo"`); lista `## Fases relacionadas` reordenada (6c agora é Modo Demo, 6d Administração de times, 6e seleção de time ativo, 6f Aprovações por time).
- Revisão Claude:
  - `git status`/`git diff --stat` conferidos: só `docs/spec/19-*.md` alterado (+ `CODEX_RESULT.md`), nenhum código tocado;
  - conteúdo da nova seção conferido linha a linha contra o texto exato fornecido no prompt — idêntico;
  - `git diff --check` limpo.
- Build: não aplicável (documentação); `versionCode`/`versionName` inalterados.
- Commit gerado: ver commit seguinte a este log (`docs(swap): fase 6a.1 - spec do modo demo completo`).
- Próxima etapa: **FASE 6c — Modo Demo completo (implementação)**. Dado o tamanho (usuários fake, time Firestore, gerador de escala fake, plantão fake, área debug com múltiplas ações), avaliar dividir em sub-fases menores antes de gerar o próximo `NEXT_CODEX_PROMPT.md`, seguindo o mesmo padrão usado em FASE 3a/3b.

---

## FASE 6c-1 — Dados fake do Modo Demo (geradores, sem UI, sem Firestore)

- Data/hora: 2026-07-05 21:40
- Fase: FASE 6c-1 — Dados fake do Modo Demo (sub-fase de FASE 6c, dividida por Claude no mesmo padrão da FASE 3a/3b)
- Objetivo: criar os geradores/loaders de dados fake (escala, plantão, time, contas) usados pelo Modo Demo, sem nenhuma UI e sem gravar nada no Firestore ainda.
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh` (uma execução inicial + uma correção).
- Arquivos criados (novo pacote `data/demo/`):
  - `DemoAccounts.kt` — `enum DemoUser` (REQUESTER/TARGET/APPROVER, com `email`/`scaleName`/`role`) e `DemoTeam: TeamConfig` (`teamId = "soc-demo"`, conforme spec).
  - `DemoScaleWorkbookGenerator.kt` — gera um `.xlsx` real (Apache POI) em `context.filesDir`, com as abas `Escala` e `Escalistas` reproduzindo exatamente o layout que `ScaleWorkbookParser`/`DayShiftsReader` esperam (30 dias a partir de hoje, casos obrigatórios: dia +1 com os dois trabalhando em turnos diferentes, Noite e Madrugada garantidos, folgas para ambos).
  - `DemoScaleLoader.kt` — `loadDemoScale(context, selectedCollaborator)`: gera o arquivo, chama o `ScaleWorkbookParser` REAL (sem modificá-lo) e aplica o resultado via `ScaleSession.updateParseResult(...)` diretamente (sessão apenas, sem persistir em `ScalePreferences`/`ScaleLocalStorage` — simplificação intencional documentada).
  - `DemoPlantaoData.kt` — `demoPlantaoData()`/`loadDemoPlantao(context)`: monta `PlantaoData` fake e salva via `PlantaoLocalStorage.save(...)` já existente.
- **Bug encontrado e corrigido durante a revisão (não só leitura de código — teste manual real no emulador)**:
  - `ScaleWorkbookParser.isValidCollaboratorName()` rejeita qualquer nome de colaborador com dígito. Os nomes fake originais (`teste.soc1`, `teste.soc2`) tinham dígito e eram silenciosamente filtrados da lista `collaborators`, fazendo `effectiveCollaborator` cair sempre para `"aprovador.soc"` (único nome sem dígito) — ou seja, carregar a escala demo do solicitante mostraria, na prática, a escala do aprovador.
  - Confirmado empiricamente: instalei um botão de debug temporário (revertido depois, não commitado) que chamava `loadDemoScale(context, "teste.soc1")` e exibia o resultado — retornou `selectedCollaborator=aprovador.soc`, `collaborators=[aprovador.soc]`, confirmando o bug.
  - Gerado prompt de correção para o Codex: trocar `scaleName` de `REQUESTER`/`TARGET` para `"testesoc.a"`/`"testesoc.b"` (sem dígito), mantendo os e-mails (`teste.soc1@ici.tec.br`/`teste.soc2@ici.tec.br`) inalterados. Codex aplicou a correção só em `DemoAccounts.kt`, sem tocar em mais nada.
  - Reteste manual confirmou a correção: `selectedCollaborator=testesoc.a`, `collaborators=[testesoc.a, testesoc.b, aprovador.soc]`, `days=30`, `errors=[]`, `warnings=[]`.
  - Teste adicional na tela Escala real: dia 06/07/2026 (offset +1) mostrou corretamente "Manhã, 07:00→13:00" para `testesoc.a`, e o card "Quem trabalha nesse dia" mostrou `testesoc.a (Você)` na Manhã e `testesoc.b` na Tarde — confirma que tanto o parser real quanto o `DayShiftsReader` real funcionam de ponta a ponta com os dados fake corrigidos.
- Revisão Claude:
  - `git status`/`git diff --stat` conferidos em cada rodada: só `data/demo/` (+ `CODEX_RESULT.md`) alterado, nenhum arquivo de parser/session/storage/team/swap/UI tocado;
  - os 4 arquivos lidos por completo e conferidos linha a linha contra a especificação (layout de planilha, casos obrigatórios, uso correto de `ScaleSession.updateParseResult`/`PlantaoLocalStorage.save` sem tocar nos arquivos reais);
  - `versionCode`/`versionName` confirmados inalterados (`18`/`1.12.0`);
  - nenhum `Log.*`/`println` no pacote novo;
  - `git diff --check` limpo em todas as rodadas.
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL** em todas as rodadas (inicial, correção, e verificação final pós-reversão do botão de debug).
- Problemas encontrados: 1 bug real (nomes fake incompatíveis com o parser), encontrado só porque foi testado manualmente no emulador em vez de confiar apenas na leitura de código — reforça a prática de testar fases que geram/consomem arquivos de dados de verdade.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 6c-1 - dados fake do modo demo`).
- Próxima etapa: **FASE 6c-2 — Área de debug do Modo Demo** (botões para entrar como cada usuário fake, carregar escala/plantão demo, criar/atualizar time `soc-demo` no Firestore via `FirestoreTeamRepository`, e opcionalmente limpar solicitações demo restrito a `teamId == "soc-demo"`). Sem paradas obrigatórias adicionais.

---

## FASE 6c-2 — Login demo completo (área de debug do Modo Demo)

- Data/hora: 2026-07-05 22:25
- Fase: FASE 6c-2 — Login demo completo (sub-fase de FASE 6c)
- Objetivo: transformar a seleção de perfil demo num **login fake completo** (preenche `UserSession`/`UserSessionStorage` como um login de verdade, sem MSAL), que já seleciona o analista da escala automaticamente — não apenas trocar o "nome selecionado".
- Mudança de escopo durante a fase, pedida pelo usuário: depois de logado com um perfil demo, não deve ser possível trocar direto para outro perfil — é preciso sair da conta primeiro (reaproveitando o botão "Sair da conta" já existente no card "Conta corporativa"). Aplicado como correção antes do commit.
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh` (execução inicial + 1 correção de comportamento).
- Arquivos criados:
  - `data/demo/DemoLogin.kt` — `loginAsDemoUser(context, user)`: grava `UserSessionStorage`/`UserSession` com `email`/`displayName` do perfil (sem MSAL), depois chama `loadDemoScale` (FASE 6c-1, que já seleciona o analista automaticamente como efeito do parser real) e `loadDemoPlantao`.
  - `data/demo/DemoTeamBootstrap.kt` — `createOrUpdateDemoTeam()`: grava `DemoTeam` no Firestore via `FirestoreTeamRepository`.
- Arquivos alterados:
  - `data/demo/DemoAccounts.kt` — `DemoUser` ganhou o campo `displayName` ("Teste SOC A"/"Teste SOC B"/"Aprovador SOC"); `email`/`scaleName` mantidos como corrigidos na FASE 6c-1.
  - `ui/settings/SettingsScreen.kt` — novo card privado `DemoModeCard()`, visível só em `BuildConfig.DEBUG`, logo após "Conta corporativa": 3 botões de login (visíveis só quando `!UserSession.isLoggedIn`) + botão "Criar/atualizar time demo" (sempre visível). Quando já logado, os botões de login somem e aparece "Saia da conta em \"Conta corporativa\" para trocar de perfil demo." Nenhum outro card/função do arquivo foi tocado.
- Revisão Claude: `git status`/`git diff` conferidos em cada rodada (só os arquivos esperados); `versionCode`/`versionName` inalterados (`18`/`1.12.0`, área é debug-only); nenhum arquivo proibido tocado; `git diff --check` limpo.
- **Teste manual completo no emulador (fluxo real, sem atalhos de debug temporário desta vez — a própria feature já é testável diretamente)**:
  1. Perfil > "Modo demo" > "Entrar como Teste SOC A" → "Conta corporativa" passou a mostrar "Conta conectada. Teste SOC A / teste.soc1@ici.tec.br" (login preencheu a sessão oficial, igual um login real).
  2. Escala abriu automaticamente com `testesoc.a` selecionado (sem seleção manual) e os dados fake corretos (dia 05/07 Manhã 07:00→13:00).
  3. De volta ao Perfil, os 3 botões de login sumiram, substituídos por "Saia da conta em \"Conta corporativa\" para trocar de perfil demo." — confirma o ajuste pedido.
  4. "Criar/atualizar time demo" → "Time demo atualizado." (gravação real confirmada no Firestore do projeto `escalaici`).
  5. "Sair da conta" → "Conta corporativa" voltou a "Conta desconectada.", e os 3 botões de login do Modo Demo reapareceram — confirma que o mesmo botão de logout já existente cobre a sessão demo sem precisar de nenhum código novo de logout.
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL** em todas as rodadas.
- Problemas encontrados: nenhum bug; só o ajuste de comportamento pedido pelo usuário (bloquear troca sem logout), aplicado via correção antes do commit.
- **Requisito capturado para fase futura (não implementado agora)**: o usuário pediu que, depois que existir uma tela de login unificada de verdade, o seletor de nome no topo do app (hoje o chip que abre "Selecionar analista", em `SelectedCollaboratorBadge`/`CollaboratorPickerDialog`) deveria simplificar para mostrar só a ação "Sair", em vez de permitir trocar livremente de analista/identidade. Isso faz sentido junto com FASE 6d/6e (seleção de time ativo) ou uma fase dedicada de unificação do login — registrar aqui para não perder o requisito.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 6c-2 - login demo completo`).
- Próxima etapa: **FASE 6d — Administração de times** (tela real de cadastro de times/aprovadores, com bootstrap via `ALLOWED_ADMIN_EMAILS`). Sem paradas obrigatórias adicionais.

---

## FASE 6c-2 — correção (e-mails dos perfis demo não batiam com a derivação de colega)

- Data/hora: 2026-07-05 23:10
- Fase: FASE 6c-2 — correção pós-commit
- **Bug relatado pelo usuário testando em dois celulares reais**: Técnico A solicitou troca escolhendo o colega `testesoc.b`; no aparelho do Técnico B, a solicitação nunca apareceu em "Recebidos".
- Causa raiz: `RequestSwapDialog.kt` (FASE 5) deriva o e-mail do destinatário juntando o `scaleName` do colega escolhido com o domínio de quem está logado (`testesoc.b` + `@ici.tec.br` = `testesoc.b@ici.tec.br`). Mas `DemoUser.TARGET.email` estava gravado como `teste.soc2@ici.tec.br` — um valor desatualizado, de antes do usuário ter definido os e-mails oficiais dos perfis demo (mensagem "Ajuste importante no Modo Demo") como `testesoc.a@ici.tec.br`/`testesoc.b@ici.tec.br`, batendo com o `scaleName`. **Esse foi um erro de Claude ao escrever o prompt da FASE 6c-2** — usou por engano o e-mail antigo em vez de reler a especificação mais recente do usuário.
- Correção: `DemoAccounts.kt` — `DemoUser.REQUESTER.email` → `"testesoc.a@ici.tec.br"`, `DemoUser.TARGET.email` → `"testesoc.b@ici.tec.br"` (`APPROVER.email` não mudou, já estava certo). Aplicada via Codex (correção pontual), revisada por Claude.
- **Teste de ponta a ponta que reproduziu e depois confirmou a correção, no emulador**: login como Teste SOC A (e-mail novo confirmado: `testesoc.a@ici.tec.br`) → Escala, dia 06/07 → Solicitar troca com `testesoc.b` → "Solicitação enviada." → sair → login como Teste SOC B (`testesoc.b@ici.tec.br`) → "Trocas de escala" → **a solicitação apareceu em Recebidos**, com Aceitar/Recusar. Confirma a correção do exato cenário relatado pelo usuário.
- Observação: apareceram também na lista outras solicitações mais antigas (inclusive uma com status "Cancelada"), provavelmente das tentativas do próprio usuário nos dois celulares antes da correção — ficaram "invisíveis" para Teste SOC B até agora porque o e-mail de sessão dele não batia com o `targetEmail` gravado; com a correção, passaram a aparecer. Isso é esperado e não é um problema novo.
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL**.
- `versionCode` 18 → 19, `versionName` 1.12.0 → 1.12.1 (PATCH — correção de bug).
- Commit gerado: ver commit seguinte a este log (`fix(swap): corrigir e-mails dos perfis demo`).
- **Publicação**: a pedido explícito do usuário, este build foi publicado no canal oficial de atualização (`dropbox_update_scripts/EscalaSOC-latest.apk` + `version.json`), mesmo sendo um build `assembleDebug` com o card "Modo demo" visível — Claude avisou antes que isso expõe o Modo Demo a qualquer pessoa da equipe que atualizar o app, e o usuário confirmou que quer assim. Registrado aqui para rastreabilidade.

---

## FASE 6d — Aplicar teamId/teamName nas solicitações de troca

- Data/hora: 2026-07-06 00:15
- Fase: FASE 6d — Aplicar `teamId`/`teamName` nas solicitações de troca
- Objetivo: toda solicitação nova de troca passa a gravar o time ao qual pertence, mantendo compatibilidade com documentos antigos sem esses campos.
- Contexto: usuário confirmou teste bem-sucedido em dois celulares reais da FASE 6c (Teste SOC A solicita, Teste SOC B recebe), com o único ponto pendente sendo o aprovador ainda não receber nada — esperado, pois a tela de Aprovações ainda não existe (fica para FASE 6f).
- Executor: Codex, via `docs/ai-workflow/scripts/run_codex_once.sh`.
- Arquivos alterados:
  - `data/swap/ShiftSwapModels.kt` — `ShiftSwapRequest` ganhou `teamId: String? = null` e `teamName: String? = null` (nuláveis, no fim da lista de parâmetros, sem quebrar chamadas existentes).
  - `data/swap/ShiftSwapFirestoreMapper.kt` — `toFirestoreMap()` grava os dois campos; `toShiftSwapRequestOrNull()` lê como opcionais (sem `?: return null`), garantindo que documentos antigos sem `teamId`/`teamName` continuem sendo lidos normalmente.
  - `ui/swap/RequestSwapDialog.kt` — nova função privada `resolveDemoOrFallbackTeam(email)`: se o e-mail do solicitante bate com algum `DemoUser`, usa `DemoTeam.teamId`/`teamName` (`soc-demo`/`SOC DEMO`); senão, usa fallback `soc`/`SOC` (login Microsoft real, sem seleção de time ainda). Aplicado ao montar o `ShiftSwapRequest` em `sendRequest()`.
  - `ui/swap/ShiftSwapScreen.kt` — card de cada solicitação agora mostra `Time: <nome>`, com fallback `Time: Não identificado` quando `teamName` for nulo.
  - `app/build.gradle.kts` — `versionCode` 19 → 20, `versionName` 1.12.1 → 1.13.0 (MINOR).
- Revisão Claude:
  - `git diff --stat`/`git diff` conferidos: só os 4 arquivos + versão, nenhum arquivo proibido tocado (`data/demo/`, `SettingsScreen.kt`, `CalendarScreen.kt`, `EscalaSocApp.kt`, `data/team/`, `data/session/` etc. intactos);
  - `git diff --check` limpo;
  - lógica de compatibilidade conferida linha a linha no mapper.
- Resultado do build: `./gradlew clean assembleDebug` — **BUILD SUCCESSFUL** (Codex e Claude, de forma independente).
- **Teste de ponta a ponta completo no emulador, cobrindo todos os testes obrigatórios pedidos**:
  1. Solicitações antigas (antes desta fase) conferidas primeiro: aparecem normalmente em Recebidos/Enviados com `Time: Não identificado`, sem travar a tela — compatibilidade confirmada.
  2. Login como Teste SOC A → Escala, dia 07/07 (onde `testesoc.a` e `testesoc.b` trabalham em turnos diferentes) → Solicitar troca com `testesoc.b` → enviada com sucesso.
  3. Em "Enviados" (ainda como A): nova solicitação mostra **"Time: SOC DEMO"**.
  4. Sair, login como Teste SOC B → "Trocas de escala" → em **Recebidos**, a mesma solicitação aparece com **"Time: SOC DEMO"**, confirmando que o dado gravado no Firestore está correto (lido de volta com o time certo por outro "usuário").
  - Não foi verificado diretamente no console do Firebase (não há acesso a partir daqui), mas a leitura consistente pelo app após gravação por uma sessão e leitura por outra é evidência forte de que o documento no Firestore tem `teamId = "soc-demo"` e `teamName = "SOC DEMO"` gravados corretamente.
- Problemas encontrados: nenhum. Não foi necessário prompt de correção.
- Commit gerado: ver commit seguinte a este log (`feat(swap): fase 6d - teamId/teamName nas solicitacoes`).
- **Não foi gerado/publicado APK nesta fase** — usuário pediu para decidir isso separadamente desta vez.
- Próxima etapa: **FASE 6e (ou 6f, dependendo de como o usuário quiser prosseguir)** — seleção de time ativo no Perfil para login real (substituindo o fallback fixo `soc`/`SOC`), ou tela de Aprovações por time, ou Administração de times. Sem paradas obrigatórias adicionais pendentes no momento.

---

## FASE 0 — Auditoria

- Data/hora: 2026-07-05 16:40
- Fase: FASE 0 — Auditoria sem código
- Objetivo: mapear estado atual do projeto antes de iniciar a implementação da troca de escala, sem alterar código.
- Arquivos alterados: nenhum arquivo de código. Criado apenas este log.
- Resultado do build: não aplicável (fase somente leitura/documentação).
- Problemas encontrados: ver seção "Riscos" abaixo.
- Commit gerado: `docs(swap): registrar auditoria da fase 0`
- Próxima etapa: FASE 1 — Login Microsoft para usuário comum.

### Estado atual observado

- `app/build.gradle.kts`: `versionCode = 14`, `versionName = "1.8.1"` (release mais recente, card "Quem trabalha nesse dia").
- Specs da troca de escala (`docs/spec/10-*.md` a `18-*.md` + `PROMPT_TROCA_DE_ESCALA_IMPLEMENTACAO.md`) já existem e estão completas.
- `data/swap/` **não existe** — nada de troca de escala foi implementado ainda.
- Firebase **não está integrado**: sem `google-services.json`, sem plugin/dependência Firebase em `gradle/libs.versions.toml`, `build.gradle.kts` (raiz) ou `app/build.gradle.kts`.
- `AdminConfig.kt` só tem `ALLOWED_ADMIN_EMAILS`. `ALLOWED_COORDINATOR_EMAILS` **não existe** ainda (correto, é tarefa de fase futura de coordenador).
- `MicrosoftAuthManager.signIn()` (escopos `DefaultScopes = [User.Read, Files.Read.All, Sites.Read.All]`) já existe e **não é usado por ninguém hoje** — só `adminSignIn()` (escopos `AdminScopes`) é usado, exclusivamente em `SettingsScreen.kt` no card "Administração da escala". Isso torna `signIn()` o ponto de entrada natural e de baixo risco para a FASE 1.
- `MicrosoftGraphClient.me(token)` já devolve `MicrosoftAccountInfo(displayName, username)` com `username = mail ?: userPrincipalName` — já é exatamente o par (nome de exibição, e-mail/UPN) que a spec de identidade pede. Reaproveitável sem alteração.
- `ScaleSession` (`data/session/ScaleSession.kt`) guarda hoje apenas `selectedCollaborator: String?` em memória (não persiste em disco, não sobrevive a reinício do processo). A spec pede preservar esse campo como fallback manual, não substituí-lo.
- Persistência local hoje é toda via `SharedPreferences` dedicado por área (`AdminStateStorage`, `ScalePreferences`, `NotificationPreferences`) — é o padrão a seguir para guardar a sessão Microsoft do técnico comum (uma storage nova e separada, não misturar com `AdminStateStorage`).
- Aplicação MSAL é **single-account** (`ISingleAccountPublicClientApplication`). Só existe uma conta MSAL ativa por vez no dispositivo — risco a observar na FASE 1 (ver "Riscos").
- Bottom navigation atual: Hoje, Escala, Importar, Alertas, Perfil (`ui/navigation/EscalaSocApp.kt`) — bate com o que a spec exige preservar.
- `docs/spec/09-RELEASE-E-VERSIONAMENTO.md` aponta que `AppUpdateManager` lê o campo `changelog` do `version.json`, não `releaseNotes`. **Achado fora do escopo desta auditoria**: o `version.json` publicado na sessão anterior (`versionCode 14`) só tem `releaseNotes`, sem `changelog` — a nota de release não vai aparecer no app ao atualizar. Não é um item da troca de escala; registrar para correção futura pontual.

### Riscos

1. **MSAL single-account**: se um mesmo aparelho logar como técnico comum (`signIn`) e depois como ADM (`adminSignIn`), ou vice-versa, a sessão MSAL ativa é compartilhada (só uma conta por vez no `ISingleAccountPublicClientApplication`). A FASE 1 precisa decidir o comportamento (ex.: tratar como a mesma conta Microsoft para os dois papéis, sem forçar logout/login trocado) para não quebrar o fluxo ADM existente.
2. **Escopos MSAL diferentes** (`DefaultScopes` vs `AdminScopes`) podem gerar prompt de consentimento adicional se o usuário alternar entre login comum e ADM na mesma conta. Testar esse caminho manualmente.
3. **Sem Firebase configurado**: a FASE 2 (modelo/repositório) só pode ser codificada de verdade depois de decidir e configurar projeto Firebase (Firestore) e adicionar dependências — isso é trabalho de infraestrutura fora do Android Studio (console Firebase) que precisa ser feito por você antes da FASE 2, ou combinado com ela.
4. **Nome da planilha x nome Microsoft**: confirmado no código que a única fonte de nome hoje é `ScaleSession.selectedCollaborator`, texto livre. A associação automática (e-mail/displayName x nome da escala) descrita na spec ainda não existe — é tarefa da FASE 1.
5. **`AppUpdateManager` lê `changelog`, não `releaseNotes`** (achado incidental, não bloqueia a troca de escala, mas deve ser corrigido em algum momento para o changelog aparecer corretamente no app).

### Arquivos confirmados como relevantes para as próximas fases

- `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftAuthManager.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftGraphClient.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/remote/microsoft/MicrosoftGraphModels.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/admin/AdminConfig.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/session/ScaleSession.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt` (Perfil — card ADM e ponto de entrada natural para o novo card de login técnico)
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/calendar/CalendarScreen.kt` (futura entrada "Solicitar troca")
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/plantao/PlantaoScreen.kt` (possível entrada alternativa "Solicitar troca")
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/navigation/EscalaSocApp.kt` (bottom navigation, não deve mudar)

---

## FASE 7j-3 — Correção pós-teste real MSAL/Firebase e APK local

- Data/hora: 2026-07-07 15:46
- Fase: FASE 7j-3 — validação real da sincronização global Firebase pós-login
- Objetivo: testar o APK debug com login corporativo real no emulador, corrigir a associação da conta Microsoft com a escala Firebase e gerar APK local sem publicar no Dropbox.
- Contexto: a implementação principal da FASE 7j-3 já estava commitada em `152030f feat(schedule): fase 7j-3 sync global firebase`.
- Problema encontrado no teste real: login `lvergani@ici.tec.br` autenticou pelo Microsoft Graph, mas a Escala mostrou "Não encontramos sua escala para esta conta". O importador Firebase pode criar `members.email = null` e `schedule_assignments.memberEmail = null` porque a planilha só tem o nome livre da escala; nesse estado, a resolução por e-mail não encontra o colaborador se não houver cache local.
- Correção:
  - `LoggedScheduleSyncCoordinator` agora tenta uma segunda resolução no time padrão `soc`, usando prefixo do e-mail contra `scaleName`, quando a busca global por e-mail não encontra membro.
  - `ActiveScheduleGateway` também aceita prefixo do e-mail como fallback para escolher `schedule_assignments.scaleName`.
  - `memberNotFound` não aparece quando a escala foi carregada com sucesso por fallback de identidade.
  - `SettingsScreen` passou a mostrar a escala global Firebase no Perfil, em vez de apenas `ScaleSession.lastParseResult`.
  - `.gitignore` passou a ignorar `**/build/`, removendo artefatos de referência do status.
- Alterações pendentes já existentes antes desta rodada (`AppUpdateCheckReceiver`, `AppUpdateCheckScheduler`, ajustes em `AppUpdateManager`, `MainActivity`, `AndroidManifest.xml` e `LoginScreen`) foram mantidas e entram no commit final porque o APK testado foi gerado com elas.
- Versionamento final: `versionCode` 30, `versionName` 1.20.1.
- APK local: `app/build/outputs/apk/debug/app-debug.apk`, SHA-256 `13b2c6da7f55b86b550130de85257f404209ee0eb9b90447cb71e81b09326190`.
- Publicação: **não** foi copiado APK para `/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk` e **não** foi atualizado `version.json`.
- Validação:
  - `git diff --check` limpo.
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew testDebugUnitTest --no-configuration-cache` — **BUILD SUCCESSFUL**.
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache` — **BUILD SUCCESSFUL**.
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew connectedDebugAndroidTest --no-configuration-cache` — **BUILD SUCCESSFUL**; 3 testes finalizados, 1 smoke test `SKIPPED`.
- QA manual no emulador `EscalaSOC_API_37`:
  - Hoje carregou `lvergani`, turno Manhã `07:00 → 13:00`, período `26 jun. - 25 jul. 2026`.
  - Escala carregou `firebase:soc:soc_202606`, período `26/06/2026 a 25/07/2026`, lista "Quem trabalha nesse dia" e botão "Solicitar troca".
  - Diálogo de solicitação abriu com colegas reais e foi fechado sem envio.
  - Alertas mostraram fonte Firebase, analista `lvergani`, 0 críticos.
  - Perfil mostrou "Escala sincronizada do Firebase", colaborador identificado `lvergani` e conta corporativa conectada.
  - Plantão abriu sem crash e mostrou "Nenhum plantão publicado para seu time", esperado para os dados atuais.
  - Logcat filtrado sem `FATAL EXCEPTION` do pacote do app.
- Próxima etapa: se o time quiser evitar esse fallback no longo prazo, cadastrar e-mails reais em `members.email` via dashboard/administração de membros; por enquanto o fallback por `scaleName` cobre a planilha atual.

---

## Publicação local do APK 1.20.1

- Data/hora: 2026-07-07 15:54
- Pedido do usuário: gerar o APK e o `version.json` na pasta oficial com a chave correta para atualizar o app.
- Build executado: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache` — **BUILD SUCCESSFUL**.
- APK copiado para `/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`.
- `version.json` atualizado em `/home/lvergani/Downloads/dropbox_update_scripts/version.json`.
- Versão publicada no JSON: `versionCode = 30`, `versionName = "1.20.1"`.
- `releaseNotes` e `changelog` foram preenchidos para compatibilidade com o `AppUpdateManager`.
- Validação do APK:
  - `aapt dump badging`: pacote `br.com.leorvergani.escalasoc`, `versionCode='30'`, `versionName='1.20.1'`.
  - `apksigner verify`: assinatura válida via APK Signature Scheme v2.
  - Certificado: `CN=EscalaSOC, OU=SOC, O=ICI, L=Local, ST=BR, C=BR`.
  - SHA-256: `13b2c6da7f55b86b550130de85257f404209ee0eb9b90447cb71e81b09326190`.
  - `cmp`: APK da pasta é idêntico ao build output `app/build/outputs/apk/debug/app-debug.apk`.

---

## FASE 7k-0 — Spec: notificações, cache e sync incremental

- Data/hora: 2026-07-08
- Fase: FASE 7k-0 — spec docs-only (sem código)
- Objetivo: documentar o estado atual de cache/sync/notificações e propor um plano de evolução para notificação de troca de escala, alteração de escala e sync incremental, sem adicionar dependências.
- Arquivo criado: `docs/spec/31-ANDROID-NOTIFICACOES-CACHE-SYNC.md`.
- Achado principal: notificação de nova versão (`AppUpdateCheckScheduler`/`Receiver`, canal `app_updates`) e lembretes de turno (`NotificationScheduler`, canal `shift_reminders`) **já existiam**, via `AlarmManager` — não WorkManager. Nenhum `WorkManager`/FCM no projeto até então.
- Docs-only: nenhum código alterado.

---

## FASE 7k-2 — Cache v2 e sync inteligente da escala

- Data/hora: 2026-07-08
- Fase: FASE 7k-2 — cache v2 e sync inteligente (com código)
- Objetivo: parar de baixar a escala/plantão inteiros a cada sync quando nada mudou, sem adicionar WorkManager/FCM/Room/Hilt/Retrofit.
- Arquivos alterados:
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/session/LoggedScheduleState.kt` — campos novos de metadados leves (`activeSchedulePeriodId`, `activeScheduleUpdatedAt`, `activeOnCallPeriodId`, `activeOnCallUpdatedAt`, `lastFullSyncAt`, `lastAttemptedSyncAt`, `cachedAt`, `cacheSchemaVersion`), `assignmentsCount`/`onCallAssignmentsCount` derivados.
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/session/LoggedScheduleCacheStorage.kt` — persiste os campos novos (schema v2), compatível com cache salvo antes desta fase (campos ausentes viram `null`/v1).
  - `app/src/main/java/br/com/leorvergani/escalasoc/data/session/LoggedScheduleSyncCoordinator.kt` — `refresh()` ganhou `forceFull: Boolean = false`; antes de baixar assignments, compara `periodId`+`updatedAt` do período ativo (`schedule_periods`/`oncall_periods`) contra o cache; se igual, reaproveita o cache sem novo download; senão, cai no full sync de sempre. Escala e plantão avaliados de forma independente. Cache só é regravado em disco quando há conteúdo confirmado válido (não sobrescreve em falha total).
- Arquivos **não** alterados (intactos, conforme pedido): `AppUpdateCheckScheduler.kt`, `AppUpdateCheckReceiver.kt`, `NotificationScheduler.kt`, `CalendarScreen.kt`, `PlantaoScreen.kt` (já eram reativos ao estado do coordinator, então as mensagens novas aparecem sem alterá-los), dashboard, KMP Lab, Firestore Rules, Cloud Functions.
- Detalhe técnico: a spec 31 (seção 3) mencionava um campo `version` numérico em `schedule_periods` — não existe hoje (confirmado nos modelos Kotlin/mappers). A checagem leve usa `updatedAt: Instant`, que já existe e já é sempre gravado por `SchedulePublishService`.
- Versionamento: `versionCode` 30→31, `versionName` 1.20.1→1.20.2.
- Validação:
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache` — **BUILD SUCCESSFUL**.
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew testDebugUnitTest --no-configuration-cache` — **BUILD SUCCESSFUL**.
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew connectedDebugAndroidTest --no-configuration-cache` — não concluído (emulador `EscalaSOC_API_37` com `/data` 91% cheio, `INSTALL_FAILED_INSUFFICIENT_STORAGE` no APK de teste; problema do ambiente, não do código).
  - QA manual no emulador: app instalado via `adb install` direto, abriu sem crash, permissão de notificação concedida, fluxo **Modo Demo** (usuário "Teste SOC A") funcionou normalmente com o novo formato de estado/cache, botão "Atualizar escala" tocado 3x seguidas sem travar/duplicar, mensagem "Modo Demo não usa o Firebase." exibida corretamente.
  - **Não testado ponta-a-ponta com login Microsoft real + Firestore** — exige OAuth interativo (mesma limitação já registrada nas fases do dashboard). Os cenários de sync leve/full contra dados reais do Firestore ficam validados só por revisão de código e compilação, não por execução real.
- Próxima etapa: delta por dia (não só por período) depende de `schedule_change_events`, escopo da FASE 7k-3.

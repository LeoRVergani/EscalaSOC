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

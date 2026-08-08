# CHECKPOINT PRÉ-MIGRAÇÃO — EscalaSOC → contrato Firebase atual do Escala ICI

> **Adendo 2026-08-08 — decisão registrada, identidade Firebase**: uma
> instrução recebida durante a implementação ("FASE 7K-3B") pediu para trocar
> a resolução de `usuarios/{login}` para `usuarios/{FirebaseUser.uid}`,
> alegando que "o Escala-ICI passou a tratar o usuário autenticado pelo UID
> do Firebase Auth". Isso foi verificado e **contradiz o contrato real**:
> `firestore.rules` resolve o próprio usuário via `loginDoAuth()` (prefixo do
> e-mail do token), nunca via `request.auth.uid`; o próprio
> `scripts/migrate-usuarios-login.mjs` documenta que a migração real foi
> `usuarios/{uid} → usuarios/{login}` (sentido oposto ao pedido); e todos os
> call sites reais de escrita (`lib/firebase/writeRepository.ts`,
> `trocasRepository.ts`) usam `documento.login`, nunca um uid. Além disso, o
> caminho `usuarios/{login}` já foi validado com sucesso contra o Firebase
> Emulator nesta mesma sessão. Decisão: **manter `usuarios/{login}`** como
> identidade funcional; a proposta de `usuarios/{uid}` não foi implementada
> em nenhum momento (nenhum commit, nenhuma alteração de código chegou a
> usar `FirebaseUser.uid` como chave de documento).
>
> **CONTRATO CONFIRMADO NO ESCALA-ICI/MAIN: `usuarios/{login}`.** O
> `FirebaseUser.uid` do Firebase Auth **não é** a chave funcional dos
> documentos `usuarios` — é só identidade técnica do provedor Auth. O fluxo
> mantido e validado é: Firebase Auth → e-mail autenticado → login
> corporativo normalizado (`email.substringBefore("@").lowercase()`) →
> `usuarios/{login}` → `equipeId` → `tiposTurno` → `turnosMes` (identificada
> por `equipeId` + `login` + `competência`). `AUTH_PRODUCAO_PENDENTE`
> continua em aberto — a ponte MSAL↔Firebase Auth para produção não foi
> implementada nesta fase.
>
> **Nota sobre a próxima fase**: a pendência `AUTH_PRODUCAO_PENDENTE` deve
> ser estudada/refinada na fase seguinte (FASE 7K-3C — Firebase
> Authentication Microsoft/Entra ID + acesso administrativo Email/Password),
> ainda não iniciada nesta sessão.

## VALIDAÇÃO FIREBASE EMULATOR: ✅ CONCLUÍDA

Validação manual ponta a ponta realizada em 2026-08-08 contra o Firebase
Emulator (Auth + Firestore), com dados semeados manualmente (`usuarios`,
`tiposTurno`, `turnosMes` PUBLICADA) espelhando o contrato real do
Escala-ICI. Fluxo validado, sem nenhuma exceção:

```
Firebase Auth Emulator
→ FirebaseUser.email
→ login
→ usuarios/{login}
→ equipeId
→ tiposTurno
→ turnosMes PUBLICADA
→ EscalaIciScheduleMapper
→ ScaleParseResult
→ LoggedScheduleCacheStorage
→ Hoje / Escala
```

Resultado por etapa:

| Etapa | Resultado |
|---|---|
| Auth Emulator (login e-mail+senha) | ✅ sucesso |
| Firestore Emulator | ✅ sucesso |
| `usuarios/{login}` | ✅ sucesso (nome/equipeId corretos) |
| `tiposTurno` | ✅ sucesso (catálogo M/DF resolvido) |
| `turnosMes` PUBLICADA | ✅ sucesso (dias, período 26/07–25/08 corretos) |
| Tela Hoje | ✅ sucesso (turno, analista, alertas, resumo do período) |
| Tela Escala | ✅ sucesso (resumo da semana com códigos corretos) |
| Modo Demo (regressão) | ✅ sem regressão — fluxo legado intacto e isolado |

Nenhuma `FirebaseAuthException` ocorreu em nenhum momento após a correção
do bug de cleartext HTTP (`network_security_config.xml` debug-only,
seção anterior). Um erro "Não foi possível autenticar..." visto durante a
validação manual **não teve origem no Firebase nem no contrato** — causa
raiz identificada e corrigida:

1. o diálogo debug "Firebase ICI (teste)" não limpava e-mail/senha/erro ao
   fechar via "Cancelar"/`onDismissRequest`, deixando uma mensagem de erro
   de uma tentativa anterior (anterior à correção do cleartext) visível em
   reaberturas seguintes — corrigido (`closeEscalaIciDialog()` em
   `LoginScreen.kt`, reseta os três estados ao fechar);
2. o serviço de Autofill do Android Emulator (`com.google.android.gms`)
   reescrevia os dois campos simultaneamente com uma credencial salva
   antiga sempre que qualquer campo ganhava foco — artefato do ambiente de
   teste (AVD), não do aplicativo;
3. as coordenadas de toque usadas na automação de teste erraram o botão
   "Entrar" por engano (~270px), então os taps não estavam de fato
   acionando o login — o que se via era só o resíduo do item 1.

Documento de auditoria, gerado ANTES de qualquer alteração de código, conforme
exigido pelo prompt mestre de migração. Nenhum arquivo de código foi
modificado para produzir este checkpoint. Repositórios de referência
(`Escala-ICI`, `EscalaICI-KMP-Lab`) foram apenas lidos — nada neles foi
alterado.

Data da auditoria: 2026-08-08.

---

## 0. Resumo executivo — LEIA PRIMEIRO

A auditoria confirmou **uma divergência crítica de autenticação** que ativa o
gate da seção 10 do prompt mestre (`AUTH_PRODUCAO_PENDENTE`):

> **O EscalaSOC hoje não tem Firebase Auth. O Escala-ICI hoje autentica
> exclusivamente com Firebase Auth e-mail+senha (`signInWithEmailAndPassword`),
> não com Microsoft/Entra/MSAL.** Não existe, em nenhum dos três
> repositórios, uma ponte MSAL → Firebase Auth implementada — só uma
> proposta de design não implementada (`46-ESCALAICI-AUTENTICACAO-CORPORATIVA-MSAL-FIREBASE.md`
> no KMP-Lab, e `AUTENTICACAO-MICROSOFT.md` no Escala-ICI, ambos explicitamente
> marcados "nada implementado").

Isso significa que qualquer usuário do EscalaSOC que autentica hoje via MSAL
(conta corporativa Microsoft) **não tem automaticamente uma sessão Firebase
Auth**, e portanto não conseguiria satisfazer `request.auth != null` exigido
pelas Rules atuais do Escala-ICI para ler `usuarios/{login}` e `turnosMes`.

Conforme a seção 10 do prompt mestre, isto é registrado como:

```
AUTH_PRODUCAO_PENDENTE
```

A migração da escala normal (Hoje/Escala/Trocas) só pode ser concluída e
validada contra **Emulator + projeto Firebase de staging**, usando contas de
teste com e-mail+senha Firebase Auth criadas manualmente. **Produção não deve
ser tocada** até haver decisão humana explícita sobre a estratégia de ponte
MSAL↔Firebase Auth (ou outra alternativa) para uso corporativo real.

Um segundo achado relevante, mas não bloqueante: o EscalaSOC já aponta seu
`google-services.json` para o **mesmo projeto Firebase** usado pelo Escala-ICI
e pelo KMP-Lab (`project_id = "escalaici"`). Hoje o EscalaSOC lê/escreve nesse
projeto **sem nenhuma sessão Firebase Auth** (`request.auth == null`) — ou
seja, as coleções legadas do EscalaSOC (`members`, `schedule_periods`,
`schedule_assignments`, `oncall_periods`, `oncall_assignments`,
`shift_swap_requests`, `source_files`, `import_jobs`, `teams`,
`work_patterns`, `shift_definitions`) convivem no mesmo projeto que as
coleções novas do Escala-ICI (`usuarios`, `equipes`, `turnosMes`,
`tiposTurno`, `trocasEscala`, `notificacoesTroca`), com regras de segurança
distintas para cada conjunto. Isso já é o comportamento de produção atual —
não foi introduzido por esta auditoria — mas precisa ser tratado com cuidado
para não expor nem quebrar nada ao introduzir Firebase Auth no EscalaSOC.

---

## 1. EscalaSOC atual

### 1.1 Branch / commit / versão

- Branch: `fix/fase-7k3a-historico-plantao-firebase`
- Commit HEAD: `14d393e` ("FASE 7k-3a: corrige histórico e plantão Firebase")
- Working tree: limpo
- `applicationId` / `namespace`: `br.com.leorvergani.escalasoc`
- `versionCode`: **33** (não 31 como o prompt mestre supunha)
- `versionName`: **1.20.4** (não 1.20.2 como o prompt mestre supunha)
- `minSdk 28` / `targetSdk 36` / `compileSdk 36`
- `google-services.json` presente, `project_id = "escalaici"` (projeto
  Firebase compartilhado com Escala-ICI e KMP-Lab)
- Branches remotas relevantes, por atividade: `fix/fase-7k3a-historico-plantao-firebase`
  (mais recente, 2026-07-26, atual) ← `fix/fase-7k3-periodo-26-25` (2026-07-26)
  ← `feature/troca-escala-microsoft-firebase` (2026-07-14) ← `master`
  (2026-07-05, bem atrás). A branch mais avançada e funcional é a atual.

`docs/spec/06`, `09` e `20` citam versões antigas (4/1.2.0, 21/1.13.1) —
todas desatualizadas frente ao HEAD real. Confirma o aviso do prompt mestre
de não confiar cegamente em specs para versão/estado.

### 1.2 Autenticação

- **MSAL**: `data/remote/microsoft/MicrosoftAuthManager.kt`. Conta única
  (`createSingleAccountPublicClientApplication`), escopos separados para
  login comum (`IdentityScopes = ["User.Read"]`), ADM
  (`AdminScopes = ["User.Read","Files.Read"]`) e OneDrive
  (`DefaultScopes`). Métodos `signIn()`, `identitySignIn()`,
  `adminSignIn()`, `accessToken()`, `signOut()`. Nenhum token é logado.
- **Firebase Auth: não existe no projeto.** `firebase-auth` não está nas
  dependências (`libs.versions.toml`); nenhuma chamada a `FirebaseAuth`,
  `signInWithCustomToken` ou `signInWithCredential` em `app/src/main`.
- **Login hoje** = `(graphAccount?.username ?: account.username).trim().lowercase()`
  obtido via MSAL + Microsoft Graph (`ui/auth/LoginScreen.kt`), guardado em
  `UserSession`/`UserSessionStorage`. A ligação e-mail → colaborador é feita
  por `data/session/LoggedMemberResolver.kt` contra a coleção legada
  `members` (com fallback por prefixo do e-mail normalizado).
- Modo Demo (`BuildConfig.DEBUG`): `data/demo/DemoLogin.kt`, 3 identidades
  fixas, sem MSAL.
- A tela de login já exibe "Escala ICI" como nome visível, mesmo com
  `applicationId`/pacote ainda `escalasoc` — cuidado para não confundir com
  o app KMP separado.

### 1.3 Coleções Firestore em uso hoje (legadas)

| Coleção | Classe |
|---|---|
| `members` | `FirestoreMemberRepository` |
| `teams` | `FirestoreTeamRepository` |
| `schedule_periods` | `FirestoreScheduleRepository` |
| `schedule_assignments` | `FirestoreScheduleRepository` |
| `oncall_periods` | `FirestoreOnCallRepository` |
| `oncall_assignments` | `FirestoreOnCallRepository` |
| `shift_swap_requests` | `FirestoreShiftSwapRepository` |
| `source_files` | `FirestoreSourceFileRepository` |
| `import_jobs` | `FirestoreImportJobRepository` |
| `work_patterns` | `FirestoreScheduleRepository` (sem tela consumidora) |
| `shift_definitions` | `FirestoreScheduleRepository` (sem tela consumidora) |

Todas ativas e em produção — nenhuma é código morto. Todas rodam hoje sem
sessão Firebase Auth.

### 1.4 Cache

`data/session/LoggedScheduleCacheStorage.kt` — `SharedPreferences` com um
blob JSON único, chaveado por e-mail normalizado (ou `"local-guest"` sem
login). Schema versão 3, inclui `schedulePeriods` (até 2 períodos, FASE
7k-3a), `scheduleAssignments`, `plantao`, metadados de sync incremental
(`activeSchedulePeriodId`, `lastFullSyncAt`, etc.). Nenhum token/senha
persistido.

### 1.5 Sincronização

`data/session/LoggedScheduleSyncCoordinator.kt` — singleton com `Mutex`
contra sync concorrente. `restoreCachedOrLocal()` (sem rede, chamado no
`AuthGate`), `refresh(forceFull=false)` (sync incremental: só baixa
assignments completos se `periodId`+`updatedAt` mudaram), `applyLocalImport()`
(mescla importação local via `SchedulePeriodHistoryPolicy`, mantém no máx. 2
períodos). Sem listener realtime, sem WorkManager, sem FCM.

### 1.6 Plantão COSI

Já é Firestore-based (`oncall_periods`/`oncall_assignments`), sincronizado
pelo mesmo coordinator. Fallback local legado via XLS
(`PlantaoWorkbookParser`) só quando Firebase não retorna dado. UI já mostra
apenas "Plantão" (texto "COSI" removido). Publicação (`SchedulePublishService.publishOnCallPeriod()`)
corrigida na FASE 7k-3a para ativar período **e** assignments juntos.

### 1.7 Importação

- Importação manual + Dropbox: fluxo normal do usuário comum, aba
  "Importar" (`ImportScaleScreen.kt`), não é admin-only.
- OneDrive/Graph ADM: `OneDriveScaleRepository` + `MicrosoftGraphClient`,
  gated por `adminSignIn()` + `AdminStateStorage`.
- Importador Firestore novo (admin-only): `FirebaseImportScreen.kt`,
  gravação em preview (`active=false`) via `ScheduleImportPreviewWriter`,
  depois `SchedulePublishService` publica.
- `AdminConfig.ALLOWED_ADMIN_EMAILS = ["lvergani@ici.tec.br"]`.

### 1.8 Trocas de escala (implementação legada)

Coleção `shift_swap_requests`. Status
(`ShiftSwapStatus`): `RASCUNHO_LOCAL`, `PENDENTE_TECNICO_DESTINO`,
`RECUSADA_TECNICO_DESTINO`, `AGUARDANDO_COORDENADOR`, `APROVADA_COORDENADOR`,
`RECUSADA_COORDENADOR`, `CANCELADA_SOLICITANTE`, `EXPIRADA`. Telas:
`ShiftSwapScreen.kt` + `RequestSwapDialog.kt`, acessadas via `SettingsScreen`
(não é aba própria hoje).

### 1.9 Navegação principal

`ui/navigation/EscalaSocApp.kt` — 5 abas fixas: **Hoje, Escala, Importar,
Alertas, Perfil**. Plantão/Trocas/Importação-Firebase-ADM são overlays de
tela cheia (flags booleanas), não itens do `NavigationBar`.

### 1.10 Update

`data/update/AppUpdateManager.kt` + `AppUpdateModels.kt` +
`AppUpdateCheckScheduler/Receiver.kt`. `AppUpdateManifest(versionCode,
versionName, apkUrl, changelog)` — usa `changelog`, não `releaseNotes`.
Checagem periódica via `AlarmManager` (24h), não WorkManager/FCM. Manifesto
via `DropboxCloudConfig.APP_UPDATE_MANIFEST_URL`.

### 1.11 Testes existentes

`ScaleWorkbookParserReferenceTest`, `ScaleWorkbookParserVariablePeriodTest`,
`SchedulePublishServiceOnCallTest` (8 testes), `SchedulePeriodHistoryPolicyTest`
(11 testes), 1 teste instrumentado de smoke do preview writer. **Nenhum
teste cobre MSAL, cache/sync com Context real, ou `shift_swap_requests`** —
essas áreas foram validadas manualmente em produção/emulador.

### 1.12 Classificação das coleções legadas (A–F)

Todas as 11 coleções acima estão **ativas e em uso real hoje** — nenhuma é
candidata a remoção imediata. Não há coleções "sem uso" (categoria F) entre
as listadas no prompt mestre. Classificação funcional:

- `members`, `teams` → **B** (substituídas no fluxo normal por `usuarios`/`equipes`, mas ainda usadas por Importação/Admin)
- `schedule_periods`, `schedule_assignments` → **B** (substituídas na escala normal por `turnosMes`, mas mantidas para Administração/Importação/rollback)
- `oncall_periods`, `oncall_assignments` → **D** (Plantão é domínio separado, fora de escopo desta migração)
- `shift_swap_requests` → **B** (substituída no fluxo normal por `trocasEscala`, mas não apagar até nova implementação validada)
- `source_files`, `import_jobs` → **C** (uso administrativo/importação)
- `work_patterns`, `shift_definitions` → **F** candidatas (sem tela consumidora), mas não apagar nesta fase — apenas registrar.

---

## 2. Escala-ICI atual (contrato de referência, `main` @ `36587b3`)

**Aviso**: vários `CHECKPOINT-FASE-3*.md` e `AUTENTICACAO-MICROSOFT.md` no
próprio repo Escala-ICI descrevem um esquema **antigo e superado**
(`usuarios/{uid}`). O código e as Rules atuais já usam `usuarios/{login}`
como chave funcional (confirmado por `scripts/migrate-usuarios-login.mjs`).
Tratado aqui como fonte de verdade o código + `firestore.rules`, não os
checkpoints antigos.

### 2.1 Coleções Firestore reais

`config`, `usuarios`, `equipes`, `setores`, `auditoriaAdmin`, `tiposTurno`,
`turnosMes`, `rascunhosTurnosMes`, `publicacoesEscala`,
`historicoPublicacoes`, `versoesEscala`, `eventosEscala`, `importacoes`,
`trocasEscala`, `notificacoesTroca`.

Não existe `organizacaoId` em nenhum lugar do código. `setores` é cadastro
administrativo isolado, sem `setorId` referenciado por nenhuma outra
coleção — a evolução "universal setores" das specs 34-36 do EscalaSOC
**ainda não foi implementada no Escala-ICI**.

### 2.2 Schemas principais

- **`usuarios/{login}`**: `login` (ID do doc, imutável), `uid?`,
  `loginAliases?`, `nome`, `email`, `cargo`, `equipeId`, `gestorUid`,
  `nivelHierarquico`, `turnoPadrao`, `ativo`, `perfil?`
  (`ADMIN_SISTEMA|GESTOR_EQUIPE|ANALISTA_SOC|LEITURA`), `escopo?`
  (`GLOBAL|EQUIPE`). Fallback de perfil se ausente:
  `nivelHierarquico <= 5 → GESTOR_EQUIPE`, senão `ANALISTA_SOC`.
- **`turnosMes`**: ID = `${equipeId}_${login}_${competencia}` — a função
  `idDocumento()` do contrato (`packages/contrato/src/documentos.ts`) chama o
  segundo parâmetro de `usuarioUid`, mas todos os call sites reais
  (`lib/firebase/writeRepository.ts`, `trocasRepository.ts`) passam
  `documento.login`, nunca um UID de fato — confirmado durante o
  planejamento da fase Hoje/Escala. O KMP-Lab já usa isso corretamente
  (`idDocumentoTurnosMes(equipeId, login, competencia)`).
  Campos: `schemaVersion, usuarioUid, login, equipeId, competencia,
  periodoInicio, periodoFim, turnoPadrao, status, dias, totais,
  importacaoId?, publicadoPor?, publicadoEm?, atualizadoEm?`.
  **`status` só tem dois valores: `RASCUNHO` | `PUBLICADA`** (string exata
  confirmada nas Rules).
- **`tiposTurno`**: catálogo por `equipeId` — `codigo, descricao, categoria
  (TRABALHO|PLANTAO|EXTRA|DESCANSO|COMPENSACAO|AUSENCIA), horaInicio?,
  horaFim?, duracaoMinutos, viraDia, contaComoPlantao, pesoPlantao,
  corHex, aliasesXLS[]`.
- **`trocasEscala`**: `trocaId, equipeId, competencia, solicitanteLogin,
  solicitanteNome, destinatarioLogin, destinatarioNome, data,
  turnoSolicitanteAntes, horarioSolicitanteAntes, turnoDestinatarioAntes,
  horarioDestinatarioAntes, status, mensagemSolicitante, motivoRecusa,
  criadoEm, atualizadoEm, respondidoEm, aprovadoEm, publicadoEm,
  gestorLogin, gestorNome, historico[], snapshotValidacao{...}`.
- **`notificacoesTroca`**: `id, destinatarioLogin, equipeId, tipo
  (TROCA_SOLICITADA|TROCA_RECUSADA_USUARIO|TROCA_ACEITA_AGUARDANDO_GESTOR|
  TROCA_RECUSADA_GESTOR|TROCA_APROVADA_PUBLICADA|TROCA_CANCELADA), titulo,
  mensagem, trocaId, criadoPorLogin, criadoEm, lidaEm, acao`.

### 2.3 Máquina de estados de Troca — confirmada, 7 status

```
PENDENTE_USUARIO | RECUSADA_USUARIO | CANCELADA_SOLICITANTE |
PENDENTE_GESTOR | RECUSADA_GESTOR | APROVADA_PUBLICADA | EXPIRADA
```

Transições: `PENDENTE_USUARIO → {RECUSADA_USUARIO, PENDENTE_GESTOR,
CANCELADA_SOLICITANTE}`; `PENDENTE_GESTOR → {RECUSADA_GESTOR,
APROVADA_PUBLICADA}`; demais terminais. Gestor aprova e publica num único
passo. **Estes são exatamente os valores antecipados pelo prompt mestre —
sem divergência aqui.** (Há dois desenhos alternativos não usados no
próprio repo Escala-ICI — 5 status em `lib/modelos.ts` e 8 status numa
proposta de doc — nenhum dos dois é o implementado; usar sempre os 7 acima.)

### 2.4 Derivação de `login` e Rules

Client: `login = email.split('@')[0].toLowerCase().trim()`.
Rules (`firestore.rules`, verbatim):
```
function loginDoAuth() {
  return request.auth.token.email.lower().split('@')[0];
}
```
Toda leitura/escrita compara contra `loginDoAuth()`, nunca contra
`request.auth.uid`. Documento próprio resolvido via
`get(/databases/$(database)/documents/usuarios/$(loginDoAuth()))`.

### 2.5 Autenticação real

**Somente Firebase Auth e-mail+senha** (`signInWithEmailAndPassword`). Nenhum
`GoogleAuthProvider`/`OAuthProvider`/MSAL configurado no projeto Firebase.
`AUTENTICACAO-MICROSOFT.md` é documento de design puro, explicitamente "nada
implementado" — e ainda descreve o esquema antigo (`uid`), portanto também
desatualizado no próprio desenho.

### 2.6 Rules — pontos relevantes

- `usuarios/{login}`: leitura por si mesmo ou por quem opera na equipe;
  update de si mesmo só pode tocar `nome`; admin não pode mudar `login`.
- `turnosMes`: leitura liberada a autenticado da equipe se
  `status == 'PUBLICADA'`, senão só gestor. Create/update exigem
  `schemaVersion in [1]` e `status == 'PUBLICADA'`; `equipeId`/`login`
  imutáveis no update.
- `trocasEscala`: `get` exige ser gestor, solicitante ou destinatário;
  `list` é mais permissivo (qualquer membro da equipe, hotfix documentado
  para evitar erro de avaliação do motor de Rules); `create` só como o
  próprio solicitante com `status == 'PENDENTE_USUARIO'`; `update` exige
  histórico estritamente crescente e restringe transições por papel;
  `delete` só `ADMIN_SISTEMA`.
- `notificacoesTroca`: leitura só pelo próprio destinatário ou admin;
  `create` exige `criadoPorLogin == loginDoAuth()`; `update` só pode tocar
  `lidaEm`.
- Índices compostos: `turnosMes(equipeId,competencia,status)`,
  `turnosMes(usuarioUid,competencia[,status])`,
  `trocasEscala(equipeId,competencia,status|solicitanteLogin|destinatarioLogin)`.

### 2.7 Período operacional "26 → 25"

**Correção pós-planejamento**: a convenção existe sim no Escala-ICI, mas como
lógica client-side pura, não como restrição do schema Firestore —
`packages/contrato/src/jornada.ts` (`competenciaOperacional`, corte no dia
26; `selecionarEscalaPorData`) é usada pelo app real
(`apps/app/src/EmployeeApp.tsx`) para escolher qual `turnosMes` mostrar hoje.
`periodoInicio`/`periodoFim` continuam vindo crus das colunas de data da
planilha importada, e `competencia` continua sendo string livre
(`"2026-08"`) desacoplada do intervalo real — mas a seleção "qual escala é a
de hoje" já segue o corte do dia 26 no código real, e essa mesma lógica já
foi portada fielmente para Kotlin (com testes) no EscalaICI-KMP-Lab
(`firebase/Jornada.kt`, FASE 15). O EscalaSOC deve reaproveitar essa lógica
portada, não reinventá-la nem assumir que o Firestore a impõe sozinho.

### 2.8 Universal setores

`setores/{setorId}` existe como cadastro administrativo isolado (mesma forma
de `equipes`), mas **nenhuma outra coleção** (`usuarios`, `turnosMes`,
`tiposTurno`, `trocasEscala`) referencia `setorId`. A evolução "multi-setor"
das specs 34-36 do EscalaSOC não tem contrapartida implementada no
Escala-ICI hoje — não assumir campos de organização/setor no contrato ao
migrar.

---

## 3. EscalaICI-KMP-Lab atual (`feature/fase-16-trocas-reais` @ `8e0b5bb`)

Usado apenas como **segunda fonte de validação comportamental** (prioridade
4, atrás do contrato Escala-ICI/main). Não usado como fonte de contrato
quando diverge do Escala-ICI.

### 3.1 FASE 15 (Firebase unificado) — VALIDADA

Migrou de schema mock (`teams/members/schedule_*`) para o schema real
(`usuarios/{login}`, `turnosMes`, `tiposTurno`). Validação real (não mock):
`FirebaseIntegrationTest.kt`, rodada contra **Emulator e staging** via flags
explícitas (`ESCALAICI_FIREBASE_EMULATOR`/`ESCALAICI_FIREBASE_STAGING`).
Resultado registrado: Emulator PASS ponta a ponta; staging PASS para
identidade/equipe de uma gestora; staging FAIL para um colaborador por
ausência de dado (`turnosMes` não publicada em staging para aquele usuário —
não é bug de código). Pendências abertas na própria fase: validação manual
em dispositivo real e build de release assinado.

### 3.2 FASE 16 (Trocas reais) — EM PROGRESSO, não commitado, sem testes

Todo o código de Trocas (`TrocasEscala.kt`, `TrocasEscalaRepository.kt`,
`TrocasSession.kt`, DTOs) é **untracked** (nunca commitado), porta fiel da
lógica do Escala-ICI, mas **zero testes** e **UI não conectada**
(`ShiftSwapScreen` continua 100% mock, com o enum antigo `SwapStatus`, não
`StatusTroca`). Aprovação/publicação pelo gestor está explicitamente fora do
escopo desta fase no KMP. **Conclusão: para a migração do EscalaSOC, o
contrato de Trocas deve vir diretamente do Escala-ICI (seção 2.3), não do
KMP — que ainda não tem essa parte validada.**

### 3.3 Veredito por funcionalidade (resumo)

| Funcionalidade | Veredito |
|---|---|
| Login e-mail+senha | VALIDADO (Emulator+staging) |
| Restauração de sessão | VALIDADO (unitário) / manual pendente |
| Cache/offline | VALIDADO (unitário) |
| Leitura de escala (`turnosMes`) | VALIDADO (Emulator+staging) |
| Hoje / Escala / Alertas / Perfil | VALIDADO (dado real) |
| Trocas (criar/cancelar/responder) | EM PROGRESSO / UI mock |
| Trocas (aprovação gestor) | NÃO IMPLEMENTADO |
| Plantão | NÃO IMPLEMENTADO (fora do escopo do backend novo) |
| Login corporativo Microsoft/Entra | NÃO IMPLEMENTADO (proposta apenas) |

### 3.4 Microsoft/Entra

`docs/spec/46-ESCALAICI-AUTENTICACAO-CORPORATIVA-MSAL-FIREBASE.md`: ponte
MSAL→Firebase Auth via Cloud Function e custom token, status "proposta",
nada implementado. `docs/PENDENCIAS-EXTERNAS.md`: cadastro de redirect
URI/signature hash no Entra ainda pendente (ação humana). Confirma: **não
existe hoje, em nenhum dos três repositórios, uma solução corporativa
definitiva MSAL↔Firebase Auth.**

---

## 4. Decisões de arquitetura para a migração (resultado da auditoria)

Com base no exposto, e seguindo a ordem de prioridade da seção 2 do prompt
mestre (prompt > contrato Escala-ICI/main > Rules/indexes > KMP validado >
código atual do EscalaSOC > specs antigas):

1. **Contrato de dados a seguir**: exatamente o da seção 2 deste documento
   (`usuarios/{login}`, `equipes`, `turnosMes` com `status ∈ {RASCUNHO,
   PUBLICADA}`, `tiposTurno`, `trocasEscala` com os 7 status, `notificacoesTroca`).
2. **Autenticação para o novo fluxo**: Firebase Auth SDK Android nativo
   (e-mail+senha), aplicado primeiro contra **Emulator e staging**, com
   contas de teste. MSAL permanece intocado para Graph/OneDrive/importação
   ADM. **Nenhuma tentativa de usar token MSAL como credencial Firebase.**
3. **Gate de produção**: registrado como `AUTH_PRODUCAO_PENDENTE`. Não
   ativar contra o Firebase de produção até decisão humana explícita sobre
   como usuários corporativos MSAL obterão sessão Firebase Auth (opções em
   aberto: Firebase Auth com provedor Microsoft OAuth nativo; custom token
   emitido por Cloud Function após validar identidade Entra — igual à
   proposta já esboçada no KMP-Lab; ou outra solução ainda não escolhida).
4. **Trocas**: implementar contra `trocasEscala`/`notificacoesTroca` com os
   7 status reais do Escala-ICI (seção 2.3), não replicar o enum legado
   `ShiftSwapStatus` do EscalaSOC nem o `SwapStatus` mock do KMP.
5. **Período "26→25"**: é lógica client-side real do Escala-ICI
   (`packages/contrato/src/jornada.ts`, corte no dia 26), não uma restrição
   de schema Firestore — reaproveitar a versão já portada e testada em
   Kotlin no KMP-Lab (`firebase/Jornada.kt`, FASE 15), não reinventar.
6. **Setores/multi-tenant**: não introduzir `organizacaoId`/`setorId` no
   fluxo novo — o Escala-ICI ainda não tem isso implementado de verdade.
7. **Coleções legadas**: preservar todas (seção 1.12); nenhuma exclusão
   nesta fase.
8. **Plantão**: fora de escopo desta migração — permanece como está hoje
   (Firestore `oncall_periods`/`oncall_assignments`).

---

## 5. Pendências e riscos identificados nesta auditoria

- **AUTH_PRODUCAO_PENDENTE** (crítico, seção 0/4.2/4.3) — bloqueia ativação
  em produção até decisão humana.
- EscalaSOC e Escala-ICI/KMP-Lab compartilham o mesmo projeto Firebase
  (`escalaici`) mas com modelos de segurança diferentes por conjunto de
  coleções — introduzir Firebase Auth no EscalaSOC precisa ser feito sem
  alterar Rules existentes e sem quebrar o acesso hoje não-autenticado às
  coleções legadas (que continuam em uso pela Administração/Importação).
- Nenhuma Rule real do lado "legado" do EscalaSOC foi encontrada versionada
  neste repositório — as Rules de produção que hoje permitem acesso sem
  auth às coleções legadas vivem só no console Firebase (fora do controle
  de versão local). Isso deve ser confirmado antes de qualquer mudança de
  Rules relacionada a este projeto.
- KMP-Lab FASE 16 é referência de código mas não de validação para Trocas —
  qualquer paridade de comportamento deve ser conferida contra o Escala-ICI
  diretamente.

---

## 6. Próximo passo

Conforme a seção 4 do prompt mestre ("NÃO COMEÇAR CODIFICANDO"), este
documento encerra a fase de auditoria. Implementação só deve começar após
decisão do usuário sobre os pontos da seção 4 acima — especialmente a
estratégia de autenticação para staging (que enquadra usuários de teste
antes de qualquer decisão MSAL↔Firebase para produção) e a ordem de
prioridade das áreas funcionais (Hoje/Escala vs. Trocas) dentro desta fase
de migração.

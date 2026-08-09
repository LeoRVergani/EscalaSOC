# CHECKPOINT — FASE 7K-3E — Trocas reais, Equipe Firebase e refinamento visual

Branch: `feature/fase-7k3d-firebase-entra-staging` (continuação direta da FASE
7K-3D — nenhuma branch nova foi criada, nenhuma alteração da 7K-3D foi
revertida ou descartada).

Commit: **NENHUM feito nesta fase.** `commit`/`push`/`merge`: NÃO.

## 1. Fonte de verdade consultada

Clone fresco de `https://github.com/LeoRVergani/Escala-ICI.git` (branch
`main`, commit `36587b3`) em `/tmp/.../scratchpad/escala-ici-ref`, auditado
diretamente (não copiado de memória nem de screenshots):

- `lib/trocasEscala.ts` — modelo de 7 status, transições, validação, snapshot.
- `lib/firebase/trocasRepository.ts` — coleções, queries, batch/transaction.
- `firestore.rules` (bloco `trocasEscala`/`notificacoesTroca`).
- `firestore.indexes.json` (índices compostos usados pelas queries de Trocas).
- `lib/modelos.ts` (`Usuario`, `Equipe`, `PerfilUsuario`).
- `lib/gradeMembros.ts` (convenção de ordenação MD/M/T/N).
- `lib/firebase/readRepository.ts` (`listarUsuarios`, `carregarEscalasEquipe`).
- `packages/contrato/src/{tipos,catalogo,jornada}.ts` (contrato `TipoTurno`/
  `TurnosMes`/`Dia`, já usado desde a FASE anterior).

O clone local pré-existente em `/home/lvergani/Projetos/escala-ici` **não foi
usado** — é um projeto diferente (stack NestJS/Prisma/Flutter), não o PWA
Firebase que é a fonte de verdade real desta fase. Isso foi confirmado antes
de qualquer implementação.

## 2. Estado Git inicial (antes desta fase)

```
M .gitignore
M app/build.gradle.kts
M app/src/main/java/.../data/escalaici/EscalaIciAuthCoordinator.kt
M app/src/main/java/.../data/escalaici/EscalaIciFirebaseConfig.kt
M app/src/test/java/.../data/escalaici/MicrosoftEntraConfigTest.kt
?? firebase-env.properties.example
```

Essas alterações são exatamente as já conhecidas da FASE 7K-3D (diagnóstico
de auth, `FIREBASE_USE_EMULATOR`) — foram **preservadas integralmente**, não
descartadas, não misturadas com o trabalho novo.

## 3. Autenticação — NÃO alterada

Confirmado por auditoria de código (não fiz nenhum `git diff` mostrar
alteração em `EscalaIciAuthManager.kt`, `EscalaIciAuthCoordinator.kt`,
`MicrosoftAuthManager`, `MicrosoftGraphClient`, `OneDriveScaleRepository`,
`AdminOneDriveRepository`): nenhum desses arquivos foi tocado nesta fase.
Fluxo Microsoft Entra → Firebase Auth → `escala-ici-staging` →
`usuarios/{login}` continua exatamente como validado na FASE 7K-3D.

## 4. Navegação

Antes: `Hoje | Escala | Importar | Alertas | Perfil`
Depois: `Hoje | Escala | Trocas | Alertas | Perfil`

`EscalaSocApp.kt`: a aba "Importar" virou "Trocas" (ícone `SwapHoriz`,
badge de notificações não lidas). "Importar" não foi apagado — motor de
navegação interno ganhou um estado `importOpen` (mesmo padrão de
`plantaoOpen`), acessível a partir de Perfil → "Ferramentas locais" →
"Importar escala" e também do CTA "Importe uma escala" do card Hoje (estado
sem escala carregada).

## 5. Login / Demonstração

`LoginScreen.kt` reorganizado com uma ressalva de segurança importante:

- Quando `MicrosoftEntraConfig.tenantId != null` (staging/dev com
  `entra.properties`): "Entrar com Microsoft" vira botão primário,
  "Acesso administrativo" abaixo, e o **MSAL legado passa a
  TextButton "Login Microsoft legado (MSAL)"** — menor, mas **nunca
  escondido em "Opções de desenvolvimento"**.
- Quando não há tenant configurado (produção hoje —
  `AUTH_PRODUCAO_PENDENTE` continua em aberto): o botão "Login" (MSAL)
  continua sendo o botão primário, sem nenhuma mudança de comportamento.

**Por quê o MSAL nunca fica só em DEBUG:** login Firebase Microsoft (novo)
não cria uma sessão MSAL real — Plantão/OneDrive dependem de uma sessão MSAL
de verdade para funcionar. Esconder o botão MSAL atrás de
`BuildConfig.DEBUG` deixaria usuários de uma eventual release com tenant
configurado sem nenhum jeito de autenticar o MSAL, quebrando Plantão/
OneDrive — por isso ele fica sempre alcançável, só menos proeminente
visualmente. Registrado como risco conhecido na seção 15.

"Modo Demo" → "Entrar na demonstração", com o contexto "Quer conhecer o
app? / Explore as principais funcionalidades com dados de demonstração." —
**agora visível em qualquer build**, não só DEBUG (mudança de visibilidade
intencional, conforme mockup pedido). Comportamento funcional do Modo Demo
inalterado.

"Firebase ICI (teste)" → "Acesso Firebase de teste", continua **só em
Opções de desenvolvimento (DEBUG only)**, agora mostrando também "Ambiente
Firebase: STAGING/EMULATOR" e "Projeto: <project id>" (sem API key/token).

## 6. Próximo turno (Hoje) / Detalhe do dia (Escala)

Novo: `ShiftDay.codeAndLabel` ("M · Manhã") e `ShiftDay.hasTimeRange`
(`domain/model/ShiftDay.kt`) — únicos pontos de composição code+descrição,
sem hardcode de tabela português (usa o que `tiposTurno` já resolveu).

Corrigido o bug "DF / DF": `RealDayDetailCard` mostrava `label` e depois
`timeLabel`, que cai de volta para `label` quando não há horário real
(turnos de descanso) — daí o texto duplicado. Agora só mostra a linha de
horário quando `hasTimeRange` é verdadeiro.

## 7. Equipe / "Quem trabalha nesse dia" — migrado para o Firebase atual

Novo arquivo `data/escalaici/EquipeEscalaIci.kt` (`ColegaTurnoDia`,
`GrupoTurnoDia`, objeto `EquipeDoDia`) — módulo puro, testado, que:

1. Cruza `usuarios` (via novo `UsuarioEscalaIciRepository.listarUsuarios`)
   com `turnosMes` PUBLICADA da equipe/competência (via novo
   `TurnosMesEscalaIciRepository.listarEscalasEquipe`) — mesmas duas funções
   de `lib/firebase/readRepository.ts`.
2. Agrupa por código de turno **dinamicamente pelo catálogo real**
   (`tiposTurno` da equipe) — nunca uma tabela fixa de 4 códigos. Ordem:
   MD/M/T/N primeiro (quando existirem), resto em ordem alfabética — mesmo
   critério de `ORDEM_PERIODOS_GRADE` (`lib/gradeMembros.ts`).

`EscalaIciScheduleGateway.loadCurrentSchedule` agora carrega esse
cruzamento (com fallback silencioso para "sem equipe" em caso de falha de
rede/permissão — é enriquecimento, não o dado principal) e passa para
`EscalaIciScheduleMapper.map(...)`, que:

- preenche `ShiftDay.teamMembers` (colegas do mesmo turno, no mesmo dia,
  excluindo o próprio usuário) — resolve o "Com:" do card Hoje;
- preenche o novo campo `ScaleParseResult.teamRosterByDate` (mapa completo
  agrupado por turno) — resolve o card "Quem trabalha nesse dia" no Escala.

`CalendarScreen.TeamOnDutyCard` agora prefere `teamRosterByDate` (dinâmico,
Firebase) quando disponível; cai para o caminho legado (`scheduleAssignments`
fixo em 4 `ShiftType`) só quando não há dado do Firebase — sem regressão
para XLS local.

Resultado: **"Equipe não localizada na escala" deixa de aparecer** para
qualquer usuário autenticado pelo caminho Firebase (Microsoft ou Acesso
administrativo) cuja equipe tenha outros colaboradores com `turnosMes`
publicada na mesma competência.

## 8. Perfil — reorganização

Ordem nova em `SettingsScreen.kt` (via `SectionHeader`): Perfil (identidade/
resumo) → Conta corporativa → Notificações → Administração → Ferramentas
locais (Importar escala + Armazenamento local) → Aplicativo. O card antigo
"Trocas de escala" (que abria o `ShiftSwapScreen` legado) foi removido —
Trocas já é aba principal.

## 9. Trocas — arquitetura Android

Pacotes novos:

- `data/trocas/TrocaEscala.kt` — porte fiel de `lib/trocasEscala.ts`: enum
  `StatusTroca` (7 valores, `wireValue` = grafia exata do Firestore),
  `SolicitacaoTroca`, `NotificacaoTroca`, `TransicoesTrocaReal`,
  `validarNovaSolicitacaoTroca`, `aplicarTrocaNosDias`, `trocaDesatualizada`.
- `data/trocas/TrocasEscalaRepository.kt` — porte de
  `lib/firebase/trocasRepository.ts`: duas queries por papel (não um `or()`,
  seção 39 do prompt — mesmo motivo documentado no original: índice
  composto por papel), `runTransaction` só na aprovação do gestor,
  `writeBatch`/`batch()` no resto.
- `data/trocas/TrocasCoordinator.kt` — orquestra identidade
  (login/equipe/`perfilEfetivo`, espelhando `perfilDe()` das Rules),
  elegibilidade do assistente e os 3 listeners em tempo real (minhas/gestor/
  notificações). Composables não tocam o repositório diretamente.
- `ui/trocas/TrocasScreen.kt`, `NovaSolicitacaoTrocaWizard.kt`,
  `TrocaDetalheDialog.kt`, `TrocasFormatting.kt`.

### Coleções (seção 11 do relatório final)

`trocasEscala`, `notificacoesTroca`, `turnosMes`, `usuarios`, `tiposTurno` —
nenhuma coleção paralela (`trocasAndroid` etc.) foi criada.

### Status (seção 12)

Os 7 reais, sem invenção: `PENDENTE_USUARIO`, `RECUSADA_USUARIO`,
`CANCELADA_SOLICITANTE`, `PENDENTE_GESTOR`, `RECUSADA_GESTOR`,
`APROVADA_PUBLICADA`, `EXPIRADA`.

### Fluxo (seções 13-16)

Assistente 3 passos (dia elegível → colega elegível → confirmação, limite
280 caracteres) → `PENDENTE_USUARIO`. Colega aceita → `PENDENTE_GESTOR`
("ainda falta a aprovação do gestor" exibido explicitamente, sem sugerir que
a escala já mudou). Colega recusa → `RECUSADA_USUARIO`. Solicitante cancela
enquanto `PENDENTE_USUARIO`/`PENDENTE_GESTOR` → `CANCELADA_SOLICITANTE`.
Gestor aprova → transação atômica troca o dia nos dois `turnosMes`,
recalcula `totais` dos dois colaboradores (`calcularTotais`, ver seção 10),
preserva os demais dias, e publica `APROVADA_PUBLICADA`. Gestor recusa →
`RECUSADA_GESTOR`.

### Snapshot / concorrência (seção 17)

`SnapshotValidacaoTroca` gravado na criação; `trocaDesatualizada()` checado
dentro da transação de aprovação — se a escala mudou desde a criação, a
aprovação falha com mensagem explícita em vez de aprovar silenciosamente.

### Notificações (seção 18)

`notificacoesTroca` com os 6 tipos reais; observadas em tempo real por
`TrocasCoordinator`; card "Notificações" dentro de `TrocasScreen` abre a
troca relacionada e marca como lida; se a troca não for encontrada, mostra
"Troca não encontrada ou ainda carregando" (nunca crasha). Badge de contagem
na aba "Trocas" da navegação principal via `TrocasNotificacoesBadge`.

### Interoperabilidade — auditoria de contrato (seção 8 da revisão 7K-3E-R1)

Confirmado por comparação direta com `Escala-ICI/main` (não por inspeção
superficial):

- **Coleções**: `trocasEscala`, `notificacoesTroca` — idênticas, nenhuma
  coleção paralela.
- **Campos**: todos os nomes de campo gravados por `TrocasEscalaRepository`
  (`trocaId`, `equipeId`, `competencia`, `solicitanteLogin`,
  `destinatarioLogin`, `data`, `turno*Antes`, `horario*Antes`, `status`,
  `mensagemSolicitante`, `motivoRecusa`, `criadoEm`/`atualizadoEm`/
  `respondidoEm`/`aprovadoEm`/`publicadoEm`, `gestorLogin`/`gestorNome`,
  `historico[]` com `tipo`/`porLogin`/`porNome`/`porPerfil`/`em`/
  `descricao`, `snapshotValidacao` com os 4 sub-campos, e em
  `notificacoesTroca`: `id`, `destinatarioLogin`, `equipeId`, `tipo`,
  `titulo`, `mensagem`, `trocaId`, `criadoPorLogin`, `criadoEm`, `lidaEm`,
  `acao`) batem grafia por grafia com `SolicitacaoTrocaReal`/
  `NotificacaoTroca` (`lib/trocasEscala.ts`).
- **Status**: os 7 valores literais (`PENDENTE_USUARIO` etc.) — idênticos.
- **Transições**: `TransicoesTrocaReal` (Kotlin) é a mesma tabela de
  `TRANSICOES_TROCA_REAL` (TS), campo a campo.
- **Queries**: duas queries por papel (`solicitanteLogin`/
  `destinatarioLogin`) para o usuário comum, uma query por
  `equipeId`+`competencia` para o gestor — mesmos três índices compostos já
  existentes em `firestore.indexes.json` (nenhum índice novo necessário).
- **Document IDs**: `trocasEscala/{trocaId}` e `notificacoesTroca/{id}`, os
  dois UUID v4 gerados no cliente (`gerarUuid()` no TS,
  `UUID.randomUUID().toString()` no Kotlin) — mesma estratégia, formato
  compatível.
- **`turnosMes` referenciado por Trocas**: `idDocumentoTurnosMes(equipeId,
  login, competencia)` = `"${equipeId}_${login}_${competencia}"` — idêntico
  a `idDocumento()` (`packages/contrato/src/documentos.ts`).

**`INTEROPERABILIDADE_E2E_PENDENTE`** — a auditoria de contrato acima foi
feita por leitura de código nos dois lados; o teste real (Android cria uma
troca → PWA enxerga e responde, ou vice-versa, contra o mesmo
`escala-ici-staging`) **não foi executado** nesta sessão (falta de memória
disponível para subir o app num emulador — seção 14). Fica registrado como
pendência explícita para validação manual antes do commit ser considerado
"fase encerrada" (não bloqueia o commit em si, que é só código).

## 10. Divergências assumidas / simplificações do MVP Android

- **`totais` recalculado na aprovação (corrigido na revisão 7K-3E-R1)**:
  `packages/contrato/src/totais.ts` (`calcularTotais`) foi portado para
  `data/escalaici/Totais.kt` (`Totais` + `calcularTotais()`, mesmos 10
  campos/contadores, mesma regra `categoria == TRABALHO`). Chamado dentro da
  MESMA transação (`gestorAprovarEPublicar`) que troca os dias — `dias` e
  `totais` de solicitante e destinatário são gravados juntos, nunca em duas
  escritas separadas. Testes em `TrocaAprovacaoTotaisTest.kt` (itens A-G da
  revisão) e `TotaisTest.kt` (paridade com o caso de teste real do
  Escala-ICI/main, `packages/contrato/test/totais.test.ts`).
- **Alertas 6x1/descanso mínimo antes da aprovação (implementado na revisão
  7K-3E-R1)**: `TrocasCoordinator.calcularAlertasHipoteticos()` relê os dois
  `turnosMes` em memória, aplica a troca hipotética (sem gravar nada) e
  reaproveita `GenerateScaleAlertsUseCase` — o MESMO algoritmo já usado na
  aba Alertas, nenhum cálculo paralelo novo — filtrando só alertas
  `CRITICO` (sequência 6x1, descanso < 11h). Exibido no `TrocaDetalheDialog`
  do gestor como card informativo antes de Aprovar/Recusar. Nunca bloqueia
  a aprovação — mesmo comportamento de `bloqueiaPublicacaoPorAlerta()`
  (sempre `false`) no Escala-ICI/main.
- **Badge de notificações não é verdadeiramente global**: só atualiza
  depois que a aba Trocas é aberta ao menos uma vez no processo (o listener
  vive no `TrocasCoordinator`, que só existe enquanto a tela está montada).
  Não implementei um serviço/coordinator em nível de aplicação para ouvir
  notificações com o app inteiro em segundo plano — fora do escopo razoável
  desta fase.
- **Sino/notificações fora da tela de Trocas**: não há badge em nenhum
  outro lugar (ex.: ícone de sino dedicado) além do badge na aba "Trocas".

## 11. Legado desconectado (não apagado)

`ui/swap/ShiftSwapScreen.kt`, `ui/swap/RequestSwapDialog.kt`,
`data/swap/FirestoreShiftSwapRepository.kt` e tipos relacionados
(`ShiftSwapRequest`, 5 status `PENDENTE_TECNICO_DESTINO`/etc.) — um
protótipo anterior, incompatível com o contrato real (coleção Firestore
diferente, sem `login` como identidade, e-mail do colega **adivinhado** por
heurística de nome). Ficavam pendurados em `EscalaSocApp` (`swapOpen`) e em
`SettingsScreen` ("Ver minhas solicitações"). Ambos os pontos de entrada
foram removidos — os arquivos continuam no disco, intocados, caso o usuário
quiera revisá-los antes de decidir apagá-los definitivamente.

## 12. Testes

Novos (JVM puro, sem Firestore):

- `EquipeDoDiaTest.kt` — agrupamento, exclusão de inativos/dia sem código,
  ordenação MD/M/T/N + alfabética, fallback de descrição.
- `TrocaEscalaTest.kt` — validação de nova solicitação (todos os casos do
  MVP), transições permitidas/bloqueadas, `aplicarTrocaNosDias` (troca o dia
  certo, preserva os demais), `trocaDesatualizada`.
- `ShiftDayTest.kt` — `codeAndLabel`/`hasTimeRange`.
- `TotaisTest.kt` — `calcularTotais` bate com o caso de teste real do
  Escala-ICI/main (`packages/contrato/test/totais.test.ts`), idempotência,
  mapa vazio.
- `TrocaAprovacaoTotaisTest.kt` — itens A-G da revisão 7K-3E-R1: os dois
  dias trocados, os demais preservados, totais de ambos os colaboradores
  recalculados (nunca com valor antigo), mudança trabalho↔folga refletida
  nos contadores, e a transição só chega a `APROVADA_PUBLICADA` a partir de
  `PENDENTE_GESTOR` com snapshot ainda válido.
- `EscalaIciScheduleMapperTest` (novo caso) — mapear o mesmo `turnoMes`
  antes/depois de uma troca produz um `ScaleParseResult` diferente,
  provando que a mesma função usada pelo gateway em tempo real reflete uma
  mudança recebida de `turnosMes` sem precisar do Emulator.

`./gradlew test`: **BUILD SUCCESSFUL** (suíte completa, incluindo as novas).

Não criados: testes de `TrocasEscalaRepository` (Firestore real/Emulator) —
mesma convenção já usada no projeto para os outros repositórios
`*EscalaIci*Repository` (validados manualmente contra Emulator/staging, não
via JVM unit test com mocks). A ordem real de escrita da transação
(`runTransaction`, item G) é garantida estruturalmente pelo código (um único
bloco `firestore.runTransaction { ... }`), não por teste de unidade.

## 13. Build

- `./gradlew test` — SUCCESSFUL.
- `./gradlew assembleDebug` — SUCCESSFUL.
- `./gradlew assembleRelease` — SUCCESSFUL (inclui `validateSigningRelease`
  no grafo de tarefas).
- `./gradlew validateSigningRelease` — SUCCESSFUL (UP-TO-DATE, já validado
  pelo `assembleRelease`).
- `git diff --check` — sem erros de whitespace.

## 14. Staging real — NÃO executado nesta sessão

Máquina sob pressão de memória severa ao final da fase (531 Mi livres, swap
2 GiB esgotado, mesmo depois de parar os daemons Gradle) — mesma classe de
problema já registrada em fases anteriores. Não iniciei o emulador para não
travar a máquina. **Pendência explícita**: validar em staging real
(`escala-ici-staging`) com um usuário de teste — Hoje/Escala mostrando
colegas reais, criar uma solicitação de Troca de ponta a ponta, e
idealmente testar interoperabilidade com o PWA (Android cria → PWA
responde, ou vice-versa) antes de considerar a fase pronta para commit.

## 15. Riscos

1. MSAL legado como TextButton (menor) quando o Firebase Microsoft está
   disponível — ainda alcançável em qualquer build, mas menos óbvio; validar
   com um usuário real antes de generalizar.
2. Badge de notificações não é verdadeiramente "always-on" (só atualiza
   depois que a aba Trocas é aberta uma vez no processo) — aceito como
   pendência, não bloqueador (seção 7 da revisão 7K-3E-R1).
3. `INTEROPERABILIDADE_E2E_PENDENTE` — contrato auditado e idêntico ao
   Escala-ICI/main (coleções/campos/status/transições/queries/document IDs),
   mas o teste real Android ↔ PWA não foi executado (falta de memória para
   emulador nesta sessão).
4. Alertas hipotéticos pré-aprovação dependem de duas leituras extras de
   `turnosMes` (`buscarPorId`) antes de renderizar o card do gestor — se
   falharem (rede/permissão), o card simplesmente não aparece
   (`getOrNull()`), sem impedir a aprovação; correto por design, mas vale
   confirmar em staging que a leitura funciona para o papel de gestor.

## 16. Pendências

- Teste real em staging (login real, ver colegas reais, criar/aceitar/
  aprovar uma troca real, checar Hoje/Escala atualizarem sozinhos).
- `INTEROPERABILIDADE_E2E_PENDENTE`: teste ponta a ponta Android ↔
  Escala-ICI PWA contra o mesmo `escala-ici-staging` (contrato já auditado
  e confirmado idêntico — falta só a execução real).
- Decidir se/quando apagar `ui/swap`/`data/swap` (legado desconectado, seção
  11) ou mantê-los como estão.
- Badge de notificações "always-on" de verdade (hoje só atualiza depois que
  a aba Trocas é aberta uma vez) — melhoria futura, não bloqueador.

## 17. Não feito / fora do escopo desta sessão

- Nenhum bump de versão, nenhum `version.json`, nenhum APK distribuído.
- Nenhuma alteração em Firestore Rules/índices (os índices existentes já
  cobrem todas as queries novas — confirmado por auditoria de
  `firestore.indexes.json`, seção 41 do prompt).
- Nenhuma fase posterior à 7K-3E foi iniciada.

# CHECKPOINT — FASE 7K-3E-R2 — Correções após teste real em celular físico

Branch: `feature/fase-7k3e-r2-teste-real` (criada a partir de
`c49d9aa`, HEAD de `feature/fase-7k3d-firebase-entra-staging` após os
commits consolidados da 7K-3D/7K-3E).

Nenhum commit anterior foi reescrito. Nenhuma fase posterior foi iniciada.

## 1. Contexto

APK testado num celular real contra `escala-ici-staging`. Confirmado
funcionando: Microsoft Auth, `usuarios/{login}`, Hoje, Escala, Equipe do
dia, leitura de `trocasEscala`/`notificacoesTroca` (interoperável com o
Escala-ICI PWA — os mesmos registros reais apareceram nos dois clientes).
Bugs encontrados na criação de novas trocas e em vários pontos visuais.

## 2. Causa raiz — "Nenhum dia... foi encontrado"

`TiposTurnoEscalaIciRepository.toTipoTurnoOrNull()` exigia o campo
`codigo` no documento (`getString("codigo") ?: return null`) e descartava
o documento inteiro quando ausente. O original
(`listarCatalogo()`, `lib/firebase/readRepository.ts`, Escala-ICI/main) tem
um fallback que a porta Kotlin não tinha: `dados.codigo ?? snapshot.id.split('_').at(-1) ?? ''`
— quando o documento não tem o campo, o código vem do sufixo do próprio ID
(ex.: `soc_M` → `M`).

Documentos reais de `tiposTurno` em `escala-ici-staging` aparentemente não
têm o campo `codigo` preenchido (formato mais antigo) — o catálogo chegava
**vazio** em toda leitura, para qualquer código, sem nenhum erro visível.

**Por que Hoje/Escala não pegaram isso**: `EscalaIciScheduleMapper.shiftTypeFor()`
resolve o `ShiftType` por um `when` fixo de código (M/T/N/MD/DF/X/etc.) que
não depende do catálogo para os códigos padrão — só usa `categoria` como
fallback para código desconhecido. Hoje/Escala continuaram mostrando a cor
e o ícone certos mesmo com catálogo vazio. Só a *descrição* ficava errada
(`label = tipo?.descricao ?: dia.codigo` caía sempre no `dia.codigo` bruto —
por isso "PRÓXIMO TURNO M" em vez de "M · Manhã") e Trocas, que depende
inteiramente de `catalogo[codigo].categoria` para decidir elegibilidade,
ficava com a lista sempre vazia.

**Correção**: `resolverCodigoTipoTurno(campoCodigo, documentId)` — função
pura, testada (`TiposTurnoEscalaIciRepositoryTest.kt`), com o mesmo
fallback do original. `listCatalogo()` também ganhou o segundo fallback do
original (`if (resultado.empty) return CATALOGO_SOC`, portado como
`CatalogoSoc.kt`, mesmos 12 códigos/valores de `packages/contrato/src/catalogo.ts`).

## 3. Causa raiz — "Nenhum colega disponível"

Duas causas distintas, uma por caso reportado:

- **Caso A (aba Trocas, Passo 2)**: consequência direta da causa raiz #2 —
  sem catálogo, `diasElegiveisParaTroca()` já retornava vazio antes de
  chegar no Passo 2, então nunca havia dia selecionado para calcular
  colegas.
- **Caso B (botão "Solicitar troca" no calendário)**: esse botão **não
  usava o assistente novo** — ainda chamava o diálogo legado
  `ui/swap/RequestSwapDialog`, que resolve colegas via
  `LoggedScheduleState.scheduleAssignments` (sempre vazio para usuários
  autenticados pelo caminho Firebase — `stateFromEscalaIci` explicitamente
  zera esse campo) e um `deriveColleagueEmail()` que adivinha e-mail por
  heurística de nome. Um ponto de entrada legado que deveria ter sido
  desconectado junto com o resto do `ui/swap` na FASE 7K-3E, mas ficou
  esquecido.

**Correção**: `RealDayDetailCard` agora chama `onSolicitarTroca(day.date.toString())`,
que abre o MESMO `NovaSolicitacaoTrocaWizard` da aba Trocas
(`diaPreSelecionado`, já no Passo 2) — nenhum segundo algoritmo de
elegibilidade para o calendário.

## 4. Correção arquitetural — fontes compartilhadas

`TrocasCoordinator` deixou de ser criado dentro de `TrocasScreen` e passou
a ser **hoisted em `EscalaSocApp`** — uma única instância, criada quando o
app monta com sessão logada (`LaunchedEffect(UserSession.userEmail)`),
compartilhada por `TrocasScreen` (aba Trocas) e `CalendarScreen`
("Solicitar troca"). Isso resolve três problemas de uma vez:

1. Elegibilidade do calendário e da aba Trocas usam exatamente a mesma
   identidade/escala/catálogo/equipe já resolvidos — nenhuma leitura
   duplicada do Firestore.
2. O listener de `notificacoesTroca` (badge) inicia junto com a sessão, não
   só quando a aba Trocas é aberta — resolve `BADGE_TROCAS_ALWAYS_ON_PENDENTE`.
3. `pararListeners()` só roda quando `EscalaSocApp` sai de composição
   (logout), não a cada troca de aba.

Também extraí a lógica pura de elegibilidade para fora do coordinator
(`resolverDiasElegiveis`, `resolverColegasElegiveis` em
`data/trocas/TrocaEscala.kt`) — o coordinator agora só resolve
identidade/estado e faz logging; a lógica em si é testável isoladamente.

## 5. Diagnóstico sanitizado (seções 3-4 do prompt)

`TrocasCoordinator.diasElegiveisParaTroca()`/`colegasElegiveis()` logam
(nível `Log.d`, sem token/documento completo):

```
diasElegiveis: login=... equipeId=... competencia=... turnosMesDocId=...
  status=... totalDias=N catalogoTamanho=N elegiveisFinal=N
  excluidos[SEM_TIPO_TURNO=N,CATEGORIA_NAO_TRABALHO=N]

colegasElegiveis: data=... turnoSolicitante=... equipeId=... competencia=...
  usuariosEquipe=N ativos=N turnosMesPublicadaEquipe=N candidatosComDiaNaData=N
  candidatosFinais=N excluidos[MESMO_USUARIO=N,INATIVO=N,MESMO_TURNO=N]
```

`listCatalogo()` loga tamanho do catálogo resolvido e se caiu no fallback
`CatalogoSoc`. Revisados antes deste checkpoint — nenhum log verboso por
item (só contadores agregados); nada removido por excesso.

## 6. Turnos — apresentação central

Bug real: `ShiftDay.codeAndLabel` usava `type.code` (código interno do
[ShiftType] legado, ex.: `FOLGA.code == "F"`) em vez do código real do
Firebase — produzindo "F · DF" em vez de "DF · DSR - Final de Semana".

Corrigido com um novo campo `ShiftDay.sourceCode` (o `Dia.c` real,
preenchido só por `EscalaIciScheduleMapper`; `null` para escalas locais/XLS,
que continuam usando `type.code` como antes — sem regressão).
`codeAndLabel` agora prioriza `sourceCode`. O mesmo bug existia na
comparação "turno ativo" do card "Quem trabalha nesse dia"
(`grupo.codigo == day.type.code` — trocado para `day.sourceCode`).

## 7. "Quem trabalha nesse dia" — duplicação e cores

- **Duplicação** (MD/MD, DF/DF etc.): consequência direta da causa raiz #2
  — com o catálogo funcionando, `GrupoTurnoDia.descricao` resolve a
  descrição real em vez de cair no próprio código.
- **Cores neutras**: `ShiftTurnoTabDinamico` usava uma paleta cinza própria
  (`SocPrimary`/`SocOnSurfaceVariant` fixos). Trocado para reaproveitar
  `shiftColor(EscalaIciScheduleMapper.shiftTypeFor(codigo, null))` — a
  MESMA função/paleta já usada no Resumo da semana e no calendário, nenhuma
  segunda tabela de cores.

## 8. Nomes dos colaboradores

Auditado: `EquipeDoDia.resolverPorDia` já usa `usuario.nome.ifBlank { usuario.login }`
— o código já priorizava nome sobre login, como pedido. Testes explícitos
adicionados (`EquipeDoDiaTest`) confirmando os dois casos (nome presente /
nome em branco). Se o teste real mostrou logins crus para alguns colegas
(`aleilima`, `dschlottag` etc.) e o nome funciona para `lvergani`, a causa
mais provável é `usuarios/{login}.nome` vazio no Firestore para essas
contas específicas — não um bug de código; recomendo conferir esses
documentos no Console.

"Com:" (Hoje) e detalhe do dia (Escala) truncam corretamente agora: 1 nome
mostra por extenso, vários mostram `"Nome +N"` em vez de concatenar tudo
(seção 24).

## 9. Notificações

- **Não somem depois de abertas**: `TrocasCoordinator.marcarNotificacaoComoLida`
  agora atualiza `state`/badge **otimisticamente** antes do round-trip do
  Firestore, e loga (sanitizado) se a escrita no servidor falhar. O
  listener em tempo real continua sendo quem decide de verdade — se a
  escrita falhar, o próximo evento do listener desfaz a atualização
  otimista.
- **Layout**: card de notificações reescrito com linhas individuais (ponto
  indicador + título + descrição + data/hora), máximo de 3 visíveis + "Ver
  mais N notificações".
- **Notificações vs. Histórico**: já eram fontes distintas (`state.notificacoes`
  filtrado por `lidaEm == null` vs. `abaHistorico` por status) — nenhuma
  mudança estrutural necessária.

## 10. Badge

- **Always-on**: resolvido pela mudança arquitetural da seção 4.
- **Cortado**: `BadgedBox` estava DENTRO do `Box` com `.clip()` do ícone —
  o próprio clip cortava o badge, que é desenhado fora dos limites do
  ícone. Corrigido invertendo a hierarquia: `BadgedBox` por fora, `Box`
  clipado por dentro.
- **Contagem**: `formatarBadgeTrocas()` — 1-9 mostra o número exato, 10+
  satura em "9+" (testado).

## 11. Perfil — texto

`"Analista:${...}"` → `"Analista: ${...}"` nas duas ocorrências
(`SettingsScreen.kt`, cards de Notificações e Pausa). Auditoria por regex
em todo o app não encontrou mais nenhuma ocorrência do padrão
`"Rótulo:${valor}"` sem espaço.

## 12. Teste de criação de troca (seções 28-29 do prompt)

**Não executado nesta sessão** — sem dispositivo/emulador conectado
(`adb devices` vazio) para reproduzir a criação real contra
`escala-ici-staging`. Causa raiz corrigida e coberta por testes de unidade
(itens A-J), mas o teste end-to-end real (Nova solicitação → aparece em
`trocasEscala` → visível na PWA) fica como pendência explícita para
validação manual no próximo teste em aparelho físico.

## 13. Testes

Novos/estendidos (117 testes no total, suíte completa `./gradlew test`
SUCCESSFUL):

- `TiposTurnoEscalaIciRepositoryTest.kt` — fallback de código (campo vs.
  sufixo do ID vs. nulo).
- `TrocasElegibilidadeTest.kt` — itens A-E (dias com M/T/N não vazio,
  categoria decide elegibilidade, candidato válido, mesmo turno excluído,
  inativo excluído, próprio usuário nunca candidato a si mesmo).
- `EquipeDoDiaTest.kt` (estendido) — item F (nome amigável vs. fallback
  login).
- `TrocasUiStateTest.kt` — itens G/H (contagem de não lidas, decremento ao
  marcar uma como lida, zerar quando todas lidas).
- `ShiftDayTest.kt` (estendido) — itens I/J (apresentação M/DF corretas,
  regressão direta "nunca F · DF").
- `FormatarBadgeTrocasTest.kt` — seção 31 (1-9 exato, 10+ → "9+").

## 14. Build

- `./gradlew test` — SUCCESSFUL (117 testes).
- `./gradlew assembleDebug` — SUCCESSFUL.
- `./gradlew assembleRelease` — SUCCESSFUL.
- `./gradlew validateSigningRelease` — SUCCESSFUL.
- `git diff --check` — sem erros de whitespace.

## 15. Arquivos alterados

**Novos**: `data/escalaici/CatalogoSoc.kt`,
`test/.../data/escalaici/TiposTurnoEscalaIciRepositoryTest.kt`,
`test/.../data/trocas/TrocasElegibilidadeTest.kt`,
`test/.../data/trocas/TrocasUiStateTest.kt`,
`test/.../ui/navigation/FormatarBadgeTrocasTest.kt`.

**Alterados**: `data/escalaici/EscalaIciScheduleMapper.kt`,
`data/escalaici/TiposTurnoEscalaIciRepository.kt`,
`data/trocas/TrocaEscala.kt`, `data/trocas/TrocasCoordinator.kt`,
`domain/model/ShiftDay.kt`, `ui/calendar/CalendarScreen.kt`,
`ui/home/TodayScreen.kt`, `ui/navigation/EscalaSocApp.kt`,
`ui/settings/SettingsScreen.kt`, `ui/trocas/NovaSolicitacaoTrocaWizard.kt`,
`ui/trocas/TrocasScreen.kt`, `test/.../data/escalaici/EquipeDoDiaTest.kt`,
`test/.../domain/model/ShiftDayTest.kt`.

## 16. Pendências reais restantes

- `INTEROPERABILIDADE_E2E_PENDENTE` — leitura já comprovada nos dois
  clientes; falta testar CRIAÇÃO/resposta ponta a ponta (Android→PWA e/ou
  PWA→Android) depois da correção de elegibilidade, em aparelho físico.
- `STAGING_TROCA_E2E_PENDENTE` — criar/aceitar/gestor aprovar uma troca
  real e confirmar Hoje/Escala atualizando sozinhos.
- Nomes em branco para alguns colegas em `usuarios/{login}.nome` no
  Firestore real (dado, não código) — conferir no Console.
- `SWAP_LEGADO_LIMPEZA_PENDENTE` — `ui/swap`/`data/swap` continuam
  desconectados (o último ponto de entrada esquecido foi removido nesta
  revisão) mas não apagados.
- `AUTH_PRODUCAO_PENDENTE`/`RELEASE_FIREBASE_MIGRACAO_PENDENTE` — inalterado,
  fora do escopo desta microfase.

## 17. Não alterado

Microsoft Auth, tenant, Firebase Console, Client Secret, MSAL, Graph,
OneDrive, produção, `versionCode`/`versionName`, `version.json`, Firestore
Rules/índices, nenhum APK distribuído.

---

## 18. FASE 7K-3E-R2.1 — Elegibilidade segura + polimento final

Validação em celular real da R2 confirmou o fluxo principal de Trocas
funcionando ponta a ponta (Passo 1→2→3→criação→detalhe→histórico→
cancelamento). Esta revisão endurece as **regras de elegibilidade** (datas,
turno já iniciado, categoria, 6x1, descanso mínimo de 11h) e cobre 3 pontos
de escrita com defesa em profundidade, sem reescrever a arquitetura de R2.

### 18.1 Motor de elegibilidade central

Novo arquivo `data/trocas/ElegibilidadeTroca.kt`: função pura
`avaliarElegibilidadeTroca(referencia, data, turnosMesSolicitante,
turnosMesDestinatario, catalogo, existeSolicitacaoAtiva)` — única função que
decide se uma troca pode ser oferecida/criada/aceita/aprovada, usada nos 4
pontos (Passo 2, criação, aceite, aprovação). Retorna `ElegibilidadeTroca`
(`Elegivel`/`Inelegivel(motivos: Set<MotivoInelegibilidadeTroca>)`), com
vocabulário tipado (não string):
`DATA_PASSADA, TURNO_JA_INICIADO, SOLICITANTE_NAO_TRABALHA,
DESTINATARIO_NAO_TRABALHA, MESMO_TURNO, SOLICITACAO_ATIVA,
SEQUENCIA_7_DIAS_SOLICITANTE, SEQUENCIA_7_DIAS_DESTINATARIO,
DESCANSO_11H_SOLICITANTE, DESCANSO_11H_DESTINATARIO`.

Nenhuma escrita Firestore acontece dentro da função — ela copia os dois
`turnosMes` em memória, aplica a troca hipotética com `aplicarTrocaNosDias`
(já existente) e simula o resultado para os dois lados antes de decidir.

Toda referência a "hoje" é injetada via `ReferenciaTemporal(dataIso, hora)` —
nenhuma função de domínio chama `LocalDate.now()`; só `referenciaAgora()`
(chamada a partir do coordinator/repositório) toca o relógio real.

### 18.2 6x1 e 11h portados, não reinventados

Novo arquivo `data/escalaici/ResolucaoJornada.kt` — porte fiel de
`resolverJornadaDia()`/`calcularSequenciaTrabalho()`/
`calcularIntervaloDescansoHoras()`/`temDescansoInsuficiente()`
(`packages/contrato/src/jornada.ts` + `lib/alertasEscala.ts`, Escala-ICI/
main), reaproveitando `Jornada.adicionarDias()` (estendida com essa função).
`LimiteDiasConsecutivosTrabalho = 6` (7º dia é o crítico) e
`MinimoDescansoHoras = 11.0`.

Regra de "alerta antigo desconectado" (seção 8 do prompt): `violaSequencia6x1`
só considera entradas da sequência com `dataSequencia >= data` — uma
sequência crítica pré-existente inteiramente ANTES da data trocada nunca
reprova o candidato, porque `aplicarTrocaNosDias` só altera aquele único dia
e os anteriores são comprovadamente alheios à troca.

**Achado importante sobre o próprio 6x1, documentado para não ser
redescoberto**: como uma troca só é possível entre dois turnos já
`categoria == TRABALHO` (ver 18.3), o dia trocado em si SEMPRE contava como
dia trabalhado antes da troca (com o código do colega) e continua contando
depois (com o código trocado) — o swap nunca muda, por si só, se aquele dia
"conta" para o 6x1. O que a regra bloqueia de fato é uma sequência que já
ALCANÇA ou ultrapassa a data trocada, existente na escala publicada de um dos
dois lados (ex.: alguém já tem 7 dias seguidos de trabalho terminando na
própria data da troca) — não uma violação "criada" pelo swap de código. Isso
é intencional e testado (`ElegibilidadeTrocaTest`, casos 1-4).

### 18.3 Categoria, data e turno já iniciado

`avaliarElegibilidadeTroca` exige `categoria == TRABALHO` (conjunto
`ResolucaoJornada.CategoriasTrabalho = {TRABALHO, PLANTAO, EXTRA}`) dos DOIS
lados no dia trocado — exclui X/Férias, DF, DU, FOLGA, AFA, BH dos dois lados,
corrigindo o bug real ("alamancio / Férias [X]" aparecendo como candidato no
Passo 2). Data no passado (`data < referencia.dataIso`) e turno de hoje já
iniciado (`referencia.hora` >= horário de início do turno de qualquer um dos
dois lados, só quando `data == referencia.dataIso`) também bloqueiam.

### 18.4 Passo 1 e Passo 2 usando o motor central

`data/trocas/TrocaEscala.kt` — `resolverDiasElegiveis`/
`resolverColegasElegiveis` reescritas para a nova assinatura:
- `resolverDiasElegiveis(referencia, turnosMes, catalogo,
  datasComSolicitacaoAtiva)` — Passo 1 agora exclui datas passadas, turno já
  iniciado hoje e dias com solicitação ativa (antes só era pego no Passo 3);
  retorna `excluidos: Map<MotivoInelegibilidadeTroca, Int>` para diagnóstico.
- `resolverColegasElegiveis(referencia, data, candidatosDoDia, loginAtual,
  ativos, turnosMesSolicitante, turnosMesPorLogin, catalogo,
  existeSolicitacaoAtiva)` — pré-filtro de identidade (mesmo usuário,
  inativo) e depois chama `avaliarElegibilidadeTroca` por candidato; só
  aparecem no Passo 2 candidatos genuinamente válidos (sem entradas
  desabilitadas/acinzentadas).

`TrocasCoordinator.diasElegiveisParaTroca()`/`colegasElegiveis()` foram
atualizados para montar `ReferenciaTemporal` real (`referenciaAgora()`),
`datasComSolicitacaoAtivaDoUsuario()` (a partir de `state.minhasTrocas` com
`statusEhAtivo`) e `turnosMesPorLogin()` (a partir de `state.equipeEscalas`,
já carregado — nenhuma leitura nova). Diagnóstico sanitizado atualizado para
o novo vocabulário de motivos (contadores, nunca nomes/tokens).

### 18.5 Defesa em profundidade nos 3 pontos de escrita

`data/trocas/TrocasEscalaRepository.kt` — nova extensão privada
`DocumentSnapshot.toTurnoMesEscalaIciOrNull()` reconstrói o `TurnoMesEscalaIci`
completo a partir de um snapshot fresco do servidor, usada nos 3 pontos:

- **`criarSolicitacao`**: depois da validação legada e da checagem de
  duplicidade, chama `avaliarElegibilidadeTroca` com os dois snapshots recém
  lidos; se `Inelegivel`, aborta sem gravar com
  *"Esta troca não está mais disponível porque a escala foi alterada."*
- **`responderSolicitacao`** (só quando `aceitar = true`; recusa não muda a
  escala): relê os dois `turnosMes` pelo `snapshotValidacao` já gravado na
  criação e revalida; se agora inválida, aborta com *"Esta troca não pode
  mais ser aceita porque as escalas foram alteradas e o resultado deixaria de
  atender às regras de jornada."* (Assinatura ganhou um parâmetro `catalogo`
  — sem ele a simulação de jornada ficaria incorreta; `TrocasCoordinator`
  passa `state.catalogo`.)
- **`gestorAprovarEPublicar`**: dentro da MESMA `runTransaction` já existente
  (depois da checagem de `trocaDesatualizada`, antes de aplicar o swap),
  recalcula com dados lidos na transação; se inválida, aborta a transação com
  o motivo específico para o gestor.

Todas as 3 defesas são BLOQUEANTES (abortam a escrita), nunca silenciosas.

### 18.6 Nomes amigáveis

Investigação confirmou que Passo 2/3 do assistente já exibiam `colega.nome`
corretamente (não `colega.login`) — não era bug de código. **Confirmado
pelo usuário**: o Firestore real hoje só tem `nome` preenchido para dois
usuários (Leonardo Vergani, Alexandre Taborda); o restante do cadastro ainda
não foi migrado com nome completo — mostrar o login nesses casos é o
comportamento correto e esperado, não uma regressão.

Centralizado o fallback login→nome em UM único ponto:
`UsuarioEscalaIciRepository.toUsuarioOrNull()` agora resolve
`nome = getString("nome")?.takeIf { it.isNotBlank() } ?: login` — antes esse
fallback era duplicado ad-hoc em pelo menos 2 lugares (`LoginScreen`,
`EscalaIciScheduleMapper`) e AUSENTE em `TrocasCoordinator.criarSolicitacao`
(que construía `Colaborador(login, usuario.nome, ...)` direto do objeto sem
fallback) — agora todo consumidor de `UsuarioEscalaIci.nome` em todo o app
(Equipe, Trocas, Perfil) recebe algo exibível de um único lugar.

### 18.7 Polimento de UI

- `NovaSolicitacaoTrocaWizard.kt`: pastilha colorida (`TurnoChip`) com o
  código do turno no Passo 1 e Passo 2, reaproveitando
  `shiftColor(EscalaIciScheduleMapper.shiftTypeFor(...))` — mesma paleta de
  Hoje/Escala, nenhuma cor paralela; removido o placeholder `"--"` quando não
  há horário (linha de horário só aparece quando `inicio`/`fim` existem).
- `TrocaDetalheDialog.kt`: mensagem de conclusão trocada de genérica
  ("Ação registrada.") para específica por ação ("Solicitação
  aceita."/"recusada."/"cancelada."/"Troca aprovada e publicada.").
- `TrocasScreen.kt`: "Solicitação criada." exibida ao fechar o assistente com
  sucesso (reaproveitando o banner `mensagemNotificacao` já existente).

### 18.8 TROCA_REGRAS_JORNADA_ANDROID — divergência documentada

Comentário dedicado no topo de `ElegibilidadeTroca.kt` (marcador
`TROCA_REGRAS_JORNADA_ANDROID`): no Escala-ICI/main,
`bloqueiaPublicacaoPorAlerta()` continua sempre `false` (alertas 6x1/descanso
são só informativos em toda a PWA, e nos alertas gerais deste app —
`GenerateScaleAlertsUseCase`/`calcularAlertasHipoteticos` continuam
inalterados, só informativos). Especificamente para Trocas, o Android agora
torna 6x1/11h BLOQUEANTES — mais estrito que a PWA hoje. Isso é uma decisão
de produto nova desta revisão, NÃO portada de volta para a PWA — ver pendência
de paridade abaixo.

### 18.9 Testes novos

`./gradlew test` — SUCCESSFUL (suíte completa, sem regressão). Novos
arquivos:
- `data/escalaici/ResolucaoJornadaTest.kt` — jornada sem `Dia` publicado,
  código desconhecido no catálogo, sequência consecutiva com reset em
  descanso, descanso de 6h após turno N (vira a noite) inválido, descanso de
  12h após turno T válido, descanso ignorado quando o dia adjacente é folga.
- `data/trocas/ElegibilidadeTrocaTest.kt` — data passada, turno já iniciado
  (bloqueia e libera), categoria TRABALHO elegível (M/T/N) e não-TRABALHO
  inelegível (X/DF/DU/BH), mesmo turno, solicitação ativa, **6x1 em 4 casos**
  (6 dias OK; 7º dia do solicitante bloqueado; 7º dia do destinatário
  bloqueado; violação com pico vários dias depois da data trocada — confirma
  o filtro `>=`, não só `==`), alerta 6x1 antigo totalmente anterior não
  invalida, descanso <11h bloqueia e ≥11h libera (com `viraDia`),
  revalidação (elegível na criação → inelegível após mudança de escala),
  `mensagemInelegibilidade`.
- `data/trocas/TrocasElegibilidadeTest.kt` (reescrito para a nova
  assinatura) — datas passadas/futuras no Passo 1, turno de hoje já
  iniciado/não iniciado, categoria não-TRABALHO excluída, solicitação ativa
  excluída no Passo 1, colega com turno diferente elegível simulando 6x1/11h,
  mesmo turno excluído, colega em férias (X) excluído (reprodução direta do
  bug real), inativo excluído, próprio usuário nunca candidato a si mesmo,
  alerta 6x1 antigo desconectado não esconde o colega.

### 18.10 Build

- `./gradlew test` — SUCCESSFUL.
- `./gradlew assembleDebug` — SUCCESSFUL.
- `./gradlew assembleRelease` — SUCCESSFUL.
- `./gradlew validateSigningRelease` — SUCCESSFUL (via `validateSigningRelease` dentro do build agregado).
- `git diff --check` — sem erros de whitespace.

### 18.11 Pendência de paridade PWA

- `TROCA_REGRAS_JORNADA_ANDROID` (ver 18.8) — 6x1/11h bloqueantes em Trocas é
  hoje uma regra só do Android; portar para a PWA (`lib/trocasEscala.ts`)
  fica pendente de decisão/priorização futura, fora do escopo desta
  microfase (repositório Escala-ICI não foi tocado).

### 18.12 Não alterado (R2.1)

Além do que já valia para R2 (seção 17): arquitetura de coordinators/
repositórios, modelo de 7 status de `StatusTroca`, `TransicoesTrocaReal`,
listeners em tempo real, badge/notificações (mantidos sem reprodução —
`lidaEm == null`, atualização otimista, listener global, sem clipping),
Firestore Rules/índices, `Escala-ICI`/`EscalaICI-KMP-Lab` (só leitura),
nenhum commit/push/merge.

---

## 19. Firebase target do APK — `INCIDENTE_FIREBASE_TARGET_RELEASE`

### 19.1 Sintoma

Login corporativo mostrando apenas a mensagem genérica:

```
Não foi possível autenticar. Tente novamente.
```

ao tocar **"Entrar com Microsoft"**, tanto em um APK `release` quanto —
numa investigação anterior nesta mesma sessão — suspeito também em debug,
até a causa raiz real ser isolada.

### 19.2 Causa raiz confirmada

`app/build.gradle.kts` não define um `google-services.json` por sourceSet
para o build type `release` (só `debug` tem, em `app/src/debug/`). Por
padrão, o plugin `google-services` usa o arquivo na raiz do módulo
(`app/google-services.json`) para **qualquer outro build type**, incluindo
`release`. Esse arquivo apontava para o projeto Firebase antigo/de produção
(`escalaici`), onde o provedor Microsoft do Firebase Auth **nunca foi
configurado** (só existe em `escala-ici-staging`, ver
`docs/FIREBASE-MICROSOFT-AUTH.md`). Um APK `release` compilado assim abre
normalmente — só falha, de forma genérica e sem pista visível, ao tentar o
login Microsoft. Isso não é regressão de código das fases 7K-3D/E/E-R1/
R2/R2.1 — é uma diferença de configuração local entre debug e release que
já existia desde a criação do arquivo `app/google-services.json`.

Esse sintoma se repetiu mais de uma vez na mesma sessão de trabalho porque,
sem inspecionar o `google-services.json` efetivo, é indistinguível na tela
de um problema real de credenciais Microsoft/Azure (Client Secret inválido/
expirado, por exemplo — outra causa possível para a mesma mensagem
genérica, já documentada separadamente na auto-memória do Claude,
`escalasoc_microsoft_oauth_client_secret_recorrente`).

### 19.3 Diferença debug vs. release

```
app/src/debug/google-services.json  → escala-ici-staging (sempre foi)
app/google-services.json (release)  → escalaici (histórico) — ATÉ esta correção
```

### 19.4 Correção aplicada (decisão operacional, 2026-08-09)

Em vez de repetir o swap manual temporário (backup → copiar
`app/src/debug/google-services.json` por cima → build → restaurar) toda
vez que um release precisar ser testado, `app/google-services.json` foi
trocado **permanentemente enquanto esta fase de desenvolvimento/teste
durar** (decisão explícita do usuário) para apontar para
`escala-ici-staging` — o mesmo projeto que `debug` já usa:

```
project_id antigo (produção): escalaici
project_id atual  (staging):  escala-ici-staging
```

Esse arquivo é **gitignored e local-only** — a troca nunca aparece em
`git status`/`git diff`, nunca é commitada, e não afeta outras máquinas/
checkouts. Um backup do arquivo de produção anterior ficou guardado só no
scratchpad temporário da sessão de trabalho (não faz parte do repositório).

### 19.5 Proteção criada — não depender de lembrar manualmente

Dois scripts novos, versionados (sem nenhum segredo):

- **`scripts/verify-firebase-target.sh`** — lê `project_info.project_id` de
  `app/google-services.json` e falha alto (`exit 1`, mensagem clara com
  esperado vs. encontrado) se não bater com `EXPECTED_FIREBASE_PROJECT`
  (default `escala-ici-staging`, nesta fase). Configurável via variável de
  ambiente — não hard-coda staging como decisão permanente de código,
  então também serve para produção futura
  (`EXPECTED_FIREBASE_PROJECT=escalaici ...`).
- **`scripts/build-release-staging.sh`** — roda o guard acima, depois
  `./gradlew assembleRelease validateSigningRelease`, e imprime path/
  tamanho/SHA-256 do APK. Nunca copia para o sistema de atualização
  (Dropbox/`version.json`) nem altera `versionCode`/`versionName`.

Documentação completa em `docs/FIREBASE-AMBIENTES-ANDROID.md`.

### 19.6 Verificação do APK efetivo (não só o arquivo fonte)

Build gerado com `app/google-services.json` → `escala-ici-staging`:

```
app/build/outputs/apk/release/app-release.apk
SHA-256: d6cf72c412c4d5be4eb2a780add69406d6d672aef39370cb6320182b4115aa01
applicationId: br.com.leorvergani.escalasoc
versionCode: 33
versionName: 1.20.4
```

Confirmado por inspeção do `resources.arsc` **empacotado dentro do próprio
APK** (não do arquivo fonte): a string `escala-ici-staging` está presente;
`escalaici` não aparece. O Firebase efetivo deste APK é, comprovadamente,
`escala-ici-staging`.

Login Microsoft **não pôde ser testado nesta sessão** — nenhum dispositivo
Android acessível via `adb` (sem cabo USB disponível, sem depuração sem fio
pareada). APK entregue para teste físico pelo usuário.

### 19.7 Pendência explícita — `RELEASE_FIREBASE_MIGRACAO_PENDENTE`

Antes de qualquer release **oficial de produção** (não teste), será
necessário, como decisão humana separada, fora do escopo desta microfase:

- decidir/confirmar o projeto Firebase de produção definitivo;
- configurar Microsoft Auth de produção nesse projeto (App Registration,
  Client Secret, SHA-1 do keystore de release real);
- trocar `app/google-services.json` local de volta para o arquivo de
  produção antes de gerar o APK de distribuição (rodando
  `scripts/verify-firebase-target.sh`/`EXPECTED_FIREBASE_PROJECT=escalaici`
  para confirmar antes de publicar);
- decidir FCM, `versionCode`/`versionName` de lançamento e fluxo de
  publicação (`docs/spec/09-RELEASE-E-VERSIONAMENTO.md`).

`AUTH_PRODUCAO_PENDENTE` (já registrado nas fases anteriores) continua em
aberto e é uma pendência relacionada, mas distinta.

---

## 20. Login validado + polimento de tela (2026-08-09, pós-correção do Firebase target)

Login corporativo real testado com sucesso pelo usuário no celular físico
após a correção da seção 19: "Entrar com Microsoft" → Microsoft Entra →
Firebase Auth → `usuarios/{login}` → Escala renderizada com dados reais
(`escala-ici-staging`), incluindo "Quem trabalha nesse dia" com nomes reais
da equipe.

### 20.1 Tela de login simplificada

`LoginScreen.kt` — ocultados, por não serem usados nesta fase de testes:

- separador "ou" + botão **"Acesso administrativo"** (nos dois ramos:
  com e sem `firebaseMicrosoftDisponivel`);
- botão **"Login Microsoft legado (MSAL)"** (só existia no ramo com tenant
  configurado);
- bloco **"Quer conhecer o app?"** (título, subtítulo e botão **"Entrar na
  demonstração"**).

Removidos apenas os pontos de entrada (Composables/`TextButton`s) da árvore
de UI — `showAdminAccess`/`AdminAccessScreen`, `showDemoOptions`/o
`AlertDialog` de Modo Demo, `onDemoLogin` e `DemoOptionButton` continuam no
código, só inalcançáveis pela UI por enquanto. Não foi uma exclusão de
funcionalidade: é reversível (bastando devolver os botões) quando esses
fluxos voltarem a ser necessários — decisão explícita do usuário, não uma
limpeza definitiva.

### 20.2 "Quem trabalha nesse dia" — descrição longa cortando feio em turnos DF

`CalendarScreen.kt`, `ShiftTurnoTabDinamico` — a segunda linha do chip
(descrição do turno, ex.: catálogo real retornando `"DSR - Final de
Semana"` para o código `DF`) usava `maxLines = 1` com `TextOverflow.Ellipsis`,
cortando para `"DSR - Final de S.."`. Corrigido pegando só a parte antes do
primeiro `" - "` (`descricao.substringBefore(" - ")`) — `"DSR - Final de
Semana"` vira `"DSR"`. Regra genérica (não um mapeamento fixo `DF -> "DSR"`
hardcoded): qualquer descrição do catálogo real seguindo o padrão `"Curto -
Explicação"` se beneficia da mesma correção, não só o código `DF`.
Descrições sem esse separador continuam exibidas por inteiro (truncadas só
se realmente não couberem, pelo `TextOverflow.Ellipsis` que continua ativo).

### 20.3 Publicação para teste prolongado (Dropbox)

A pedido do usuário ("vou ficar um tempo testando essa versão"), o APK
release (com as correções acima + Firebase target já corrigido na seção 19)
foi copiado para o canal de update existente:

```
/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk
SHA-256: 65343a674d3674dac2f45d893f55faf7627a09b227affd7594870287486dd8d6
```

`version.json` teve `releaseNotes`/`changelog` atualizados para descrever
esta build. **`versionCode`/`versionName` NÃO foram alterados** (continuam
33/1.20.4) — não foi pedido, e mudar exigiria decidir se isso conta como
"publicação oficial" (`docs/spec/09-RELEASE-E-VERSIONAMENTO.md`), fora do
escopo deste pedido pontual de teste.

**Risco a observar (sinalizado, não resolvido aqui)**: este APK aponta para
`escala-ici-staging` (seção 19), e o mecanismo de auto-update do app lê o
mesmo `version.json`/`EscalaSOC-latest.apk` publicados para QUALQUER usuário
que tenha o app instalado. Como `versionCode` não mudou (continua 33),
qualquer usuário já em 33 não deve ser avisado de uma atualização
disponível (o checker tipicamente só dispara em `versionCode` MAIOR que o
instalado) — mas uma instalação NOVA feita a partir desse link, ou um
usuário em `versionCode` menor que 33, passaria a rodar contra o Firebase de
staging. Confirmar com o usuário se, além dele, mais alguém tem acesso a
esse link/instala a partir dele antes de deixar rodando por muito tempo.

### 20.4 Testes/build

`./gradlew test assembleDebug assembleRelease validateSigningRelease` —
SUCCESSFUL. `git diff --check` — sem erros. Firebase target do APK
reconfirmado (`escala-ici-staging`, verificado no `resources.arsc`
empacotado, não só no arquivo fonte).

---

## 21. `versionCode` desatualizado — atualização in-app não detectava a nova build

Depois da seção 20, o usuário reportou que o app dizia "já está na versão
mais recente" mesmo com o novo APK/`version.json` publicados. Causa raiz:
`AppUpdateManager.checkDownloadAndInstall()`/`checkOnly()`
(`data/update/AppUpdateManager.kt`) comparam **só** `manifest.versionCode >
BuildConfig.VERSION_CODE` — `versionName` nunca entra na decisão. O
`version.json` publicado na seção 20 manteve `versionCode: 33` (igual ao já
instalado), então nenhuma build nova era detectada, independente do
`versionName` (o usuário já tinha alterado manualmente `versionName` para
`"1.20.5"` no `version.json`, mas isso sozinho não tem efeito no checker).

**Correção**: `app/build.gradle.kts` — `versionCode 33 -> 34`, `versionName
"1.20.4" -> "1.20.5"` (MINOR, consistente com a regra de
`docs/spec/09-RELEASE-E-VERSIONAMENTO.md` — melhoria/correções sem quebra de
fluxo). APK release regerado (`versionCode`/`versionName` confirmados via
`aapt2 dump badging`: `34`/`1.20.5`), Firebase target reconfirmado
(`escala-ici-staging`), republicado em
`/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`;
`version.json` local atualizado para `versionCode: 34` (mesmo
`apkUrl`/link público — não trocado).

**Importante**: os arquivos em `dropbox_update_scripts/` são locais — o
usuário precisa repetir o passo de publicação real (upload para o Dropbox
público, via `publicar_update.sh`/upload manual) depois de cada atualização
desses arquivos, já que o Claude só atualiza o conteúdo local.

SHA-256 do APK `1.20.5`/versionCode 34:
`154b2ed88bdf73c1472dff69d765d8f3a2dfcae8b57bcef426d841e2290a1fe1`.

---

## 22. FASE 7K-3F — Calendário pela competência operacional 26→25

O calendário da aba Escala renderizava **mês civil puro**
(`PeriodCalendarView(yearMonth)`): cabeçalho "Agosto de 2026", grade
desenhando os 31 dias de agosto, mesmo a competência real sendo
26/07→25/08. As setas ◀ ▶ só alternavam entre os dois meses civis da MESMA
competência (nunca entre competências de fato — `resolveEscalaAtual`
sempre resolve relativo a hoje, sem busca de competência anterior/
seguinte), e cada mês mostrava dias fora do período com marcador cinza.

**Correção**: nova lógica pura `buildPeriodCalendarGrid()`/
`competenciaHeaderLabel()` (`domain/model/PeriodCalendarGrid.kt`, 11 testes
em `PeriodCalendarGridTest.kt`) monta UMA grade única a partir do período
real (`ScaleParseResult.periodStart`/`periodEnd`, nunca recalculado — só
formatado), com:

- cabeçalho "Julho — agosto de 2026" (ou "Dezembro de 2026 — janeiro de
  2027" atravessando o ano; só "Agosto de 2026" quando o período cabe num
  único mês); subtítulo "26/07/2026 a 25/08/2026" (já existia, inalterado);
- primeira linha alinhada ao dia real da semana (26/07/2026 = domingo,
  confirmado);
- última linha completada com células de preenchimento (sem número, não
  clicáveis, sem turno) em vez de mostrar dias do próximo ciclo.

**Navegação entre competências removida** (ambiguidade explícita — parei e
perguntei antes de decidir): como não existe hoje busca de `turnosMes` de
outra competência, as setas ◀ ▶ foram removidas em vez de ficarem inertes
ou de eu inventar uma busca nova fora do escopo de "ajuste visual".
Reativar isso no futuro exige um novo método no
`TurnosMesEscalaIciRepository`.

Pequena melhoria de clareza: o detalhe do dia agora mostra "Sem horário de
trabalho" quando não há horário, em vez de omitir a linha.

**Build**: `test`/`assembleDebug`/`assembleRelease`/`validateSigningRelease`
— SUCCESSFUL. `git diff --check` — sem erros. Sem APK preparado para
distribuição nesta fase (só build de validação), por instrução explícita.

**Arquivos**: novo `domain/model/PeriodCalendarGrid.kt` + teste; modificado
`ui/calendar/CalendarScreen.kt` (header sem setas, grade por período,
remoção de `visibleMonth`/`firstMonth`/`lastMonth`/`MonthNavButton`).

Commit: `511b9c8` — "fix: calendario exibe a competencia operacional
26->25 em uma unica grade".

### 22.1 Versão publicada para teste (pedido explícito em seguida)

Por instrução do usuário ("toda modificação e atualização tem que
documentar e atualizar a versão... já que foi update pequeno"),
`versionCode`/`versionName` foram incrementados como PATCH (correção sem
quebra de fluxo, `docs/spec/09-RELEASE-E-VERSIONAMENTO.md`):
`34/1.20.5 -> 35/1.20.6`. APK release regerado e confirmado
(`aapt2 dump badging`: `35`/`1.20.6`; Firebase target reconfirmado
`escala-ici-staging`), republicado em
`/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`;
`version.json` local atualizado (`versionCode: 35`, `versionName: "1.20.6"`,
`releaseNotes`/`changelog` descrevendo a correção do calendário).

SHA-256 do APK `1.20.6`/versionCode 35:
`968214c93d70f9c29377bc712691cf3107dc7290800e14a38da17c63938f1d63`.

Lembrete de sempre: os arquivos em `dropbox_update_scripts/` são locais —
o upload real para o Dropbox público continua sendo uma ação manual do
usuário depois de cada atualização desses arquivos.

---

## 23. Perfil — oculta seções não usadas + Pausa aceita horário fora da janela

### 23.1 Perfil simplificado

`ui/settings/SettingsScreen.kt` — ocultados, por não serem usados nesta
fase (mesmo padrão de reversibilidade aplicado na tela de login, seção
20.1): `SectionHeader("Administração")` + `AdminScaleCard` + `DemoModeCard`
(debug), e `SectionHeader("Ferramentas locais")` + `ImportScaleEntryCard` +
`LocalStorageCard`. Só os pontos de chamada no `Column` principal foram
removidos — os Composables/lógica (OneDrive ADM, Dropbox ADM, importação
manual de planilha) continuam intactos no código, inalcançáveis pela UI por
enquanto; reversível bastando devolver as chamadas.

### 23.2 Pausa de 15 minutos — horário fora da janela permitida agora é aceito

Antes: `PauseSettingsCard.applyPauseTime()` recusava salvar qualquer
horário fora da `PauseWindow` do turno (`isPauseTimeAllowed()` bloqueava, só
mostrava `"Escolha um horário dentro da janela permitida..."` e não gravava
nada). Isso valia tanto para os chips sugeridos quanto para "Outro horário"
(`TimePickerDialog`).

**Correção**: `applyPauseTime()` sempre salva — a regra da janela
(`data/notifications/PauseWindow.kt`, inalterada: só 2h após o início do
turno até 4h45 depois) deixou de ser bloqueante para a escolha da pessoa,
só informativa. Novo card `PauseSavedTimeCard` (dentro do card "Pausa de 15
minutos", reaproveitando `SocTertiary`/`AlertWarning`/`PremiumShapes` já
existentes — nenhuma cor/forma nova) marca visivelmente o horário salvo:

- dentro da janela: ícone de check + "Dentro da janela permitida da
  {turno}." (tom neutro, `SocTertiary`);
- fora da janela: ícone de aviso + "Fora da janela permitida da {turno}
  (HH:mm–HH:mm). A pausa foi salva mesmo assim." (`AlertWarning`, mesmo
  padrão visual já usado em `FirebaseImportScreen`/`AlertsScreen`/
  `TrocasScreen` para avisos — nunca crítico/vermelho, já que não bloqueia
  nada).

O card "Resumo" (`NotificationSummaryCard`) também passou a colorir a linha
"Pausa: HH:mm" com o mesmo aviso (+ "(fora da janela)") quando aplicável,
para não ficar inconsistente com o novo card.

**Testes novos**: `data/notifications/PauseWindowTest.kt` (não existia
nenhum teste para `PauseWindow.kt` antes) — janela da Manhã (09:00–11:45),
limites exatos permitidos, antes/depois do limite não permitido, turno sem
janela conhecida (`FOLGA`) nunca permite.

### 23.3 Build e versão

`./gradlew test assembleDebug assembleRelease validateSigningRelease` —
SUCCESSFUL. `git diff --check` — sem erros. `versionCode`/`versionName`
incrementados como PATCH: `35/1.20.6 -> 36/1.20.7`. APK confirmado via
`aapt2 dump badging` (`36`/`1.20.7`) e Firebase target reconfirmado
(`escala-ici-staging`); republicado em
`/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk` +
`version.json` atualizado.

SHA-256 do APK `1.20.7`/versionCode 36:
`62d3391a3b202ef2eb3ee7fb3b077573048fb05046356adac42107d8d1e67136`.

Lembrete de sempre: upload real para o Dropbox público continua sendo ação
manual do usuário.

# 33 — KMP Lab: Integracoes Reais (Dropbox, Parser, MSAL)

**Fase:** 11.x — sai do "mock" para integracoes reais no laboratorio KMP
**Status:** EM ANDAMENTO. FASE 11.0/11.0b/11.0c/11.1/11.1b/11.2/11.2b/11.2c
concluidas (fundacao de rede, icone proprio, chave de assinatura + APK de
release, download real da escala via Dropbox, Dropbox real na Web via
OAuth + reenquadramento do projeto como oficial, parser compartilhado
alinhado com o oficial, fidelidade visual/funcional corrigida — cards
extras removidos, horario de pausa recalculado, importacao real de
Plantao, "hoje" ancorado na data real do dispositivo). FASE 11.2d
(atualizacao real do app via Dropbox) e 11.2e (release local padronizado)
DONE no codigo — usuario ja confirmou os campos `kmp*` no `version.json`
real; falta so o usuario subir manualmente `EscalaICI-latest.apk` +
`version.json` pro Dropbox para validar o fluxo completo de ponta a
ponta. Dropbox na Web (FASE 11.1b) confirmado funcionando pelo usuario em
2026-07-11 — pendencia externa resolvida. Nenhum arquivo do app Android
principal (`EscalaSOC`) foi alterado — este spec e so
leitura das fontes reais para copiar valores ja publicos, o codigo novo
vive inteiramente em `EscalaICI-KMP-Lab`.

**Mudanca de enquadramento (FASE 11.1b):** o usuario decidiu que este deixa
de ser um "laboratorio"/POC descartavel e passa a ser tratado como o
**projeto oficial** que vai rodar em paralelo ao app Android atual ate
substitui-lo por completo. Nome de pasta/pacote/`applicationId`
(`EscalaICI-KMP-Lab` / `br.com.leorvergani.escalaici.kmp.lab`) **nao**
mudou (decisao explicita — mudanca mecanica grande demais para esta fase),
mas todo texto de UI/launcher/PWA que dizia "mock"/"demo"/"POC"/"Lab" foi
trocado por linguagem neutra. Ver `README.md` do lab, secao "Validacao da
FASE 11.1b", para a lista completa.

Este documento existe para que **outra sessao/IA** possa continuar o
trabalho sem precisar re-perguntar o contexto ao usuario. Leia inteiro antes
de alterar qualquer coisa. Se algo aqui divergir do estado real do codigo
(README/ROADMAP do lab, git log), **confie no codigo/git**, nao neste texto —
atualize este spec depois de confirmar a divergencia.

---

## 1. Objetivo

O laboratorio `EscalaICI-KMP-Lab` (Kotlin Multiplatform + Compose
Multiplatform, targets Android + Web/Wasm hoje) ja tem paridade **visual**
completa com o app Android de producao `EscalaSOC` (serie `FASE 10.0`–
`10.12`, concluida e validada visualmente lado a lado — ver
`docs/spec/32-KMP-LAB-VISUAL-XLS-WEB-APRESENTACAO.md` e o `README.md`/
`docs/ROADMAP.md` do proprio lab).

O usuario quer o proximo passo: tirar a palavra "mock" do laboratorio e
ligar as integracoes **reais** que hoje so existem no app Android de
producao — leitura real da escala (mesmo link Dropbox), e login Microsoft
real (MSAL) — para apresentar isso como o caminho de migracao completa do
app real para KMP ao chefe dele. Ordem de prioridade combinada com o
usuario: **dados reais primeiro, login real depois**.

## 2. Regra de isolamento (nao renegociar)

- **Nunca alterar `EscalaSOC/`** (app Android de producao) — so leitura,
  para copiar valores/logica de referencia.
- Nunca alterar o dashboard React.
- Firebase continua fora do escopo (o usuario nao pediu Firebase, so
  Dropbox/OneDrive/MSAL/parser XLS).
- Cada sub-fase: implementar → build Android (`assembleDebug`) + Web
  (`wasmJsBrowserDistribution`) → testar manualmente (emulador + navegador)
  → atualizar `README.md`/`docs/ROADMAP.md` do lab → commit proprio
  (`FASE 11.N: <resumo>`).
- **Nunca rodar `./gradlew build` generico** se/quando o target iOS existir
  (ainda nao existe) — sempre tasks especificas de Android/Web, senao o
  Gradle tenta compilar targets Apple num ambiente Linux e falha.

### Regra nova desta fase: versionamento sempre atualizado

A cada sub-fase que mexe em codigo (nao em documentacao pura), incrementar:
- `versionCode` em `composeApp/build.gradle.kts` (+1)
- `versionName` (PATCH para fundacao/infra sem mudanca visivel; MINOR
  quando uma integracao real passa a funcionar de ponta a ponta; mesma
  logica do `docs/spec/PROMPT_BASE_CODEX.md` do app principal)

Estado atual: `versionCode = 2`, `versionName = "0.1.1-lab"` (bump feito na
FASE 11.0). Antes de commitar qualquer sub-fase de codigo, confirmar que
esse numero subiu de novo.

## 3. O que ja foi feito (confirmado, nao repetir)

- **FASE 10.0–10.12** (visual): paridade completa validada — testei o APK
  debug instalado no emulador Android e o build Web/Wasm rodando em
  `localhost:8080`, tela a tela (Login, Modo Demo, Hoje, Escala, Importar,
  Alertas, Perfil, Plantao, Trocas de escala). Um bug real foi encontrado e
  corrigido nessa validacao (`PlantaoScreen.kt` mostrava o enum cru
  `"ACTIVE"` em vez de `"12h de plantao"` — commit `a0cdbbd`, fora da serie
  FASE, correcao pontual pos-10.12).
- **FASE 11.0** (commit `1dd02d7`): Ktor multiplatform adicionado —
  `io.ktor:ktor-client-core` + `io.ktor:ktor-client-cio` em `commonMain`
  (`gradle/libs.versions.toml`, `composeApp/build.gradle.kts`). O engine CIO
  cobre JVM/Android/Native/JS/WasmJs a partir de uma unica dependencia —
  **nao precisa de `expect/actual` so para escolher engine HTTP por
  plataforma**. Ktor fixado em `3.3.0` (nao `3.5.1` — ver nota tecnica
  abaixo). Build Android + Web/Wasm + `testDebugUnitTest` verificados
  localmente antes do commit.
- FASE 11.0b (commit `b81adce`) e 11.0c (commit `2ed599b`): icone proprio e
  chave de assinatura + APK de release (ver secoes 6.4 e 10).
- **FASE 11.1** (commit `f41c3a5` no lab): download real da escala via
  Dropbox. Novo `expect fun downloadBytes(url): ByteArray`
  (`platform/RemoteBytesDownloader.kt`) — Android usa Ktor, Web/Wasm usa
  `fetch` nativo via JS interop (`remote-download.js`), **nao** o engine
  Ktor CIO (a coroutine nao era rejeitada de forma confiavel no Wasm quando
  o `fetch` interno falhava, travando o spinner para sempre). Novo
  `repository/DropboxScaleRepository.kt` baixa o link publico e alimenta o
  `LabWorkbookParser` compartilhado via `platform/WorkbookBytesReader.kt`
  (reaproveita Apache POI/SheetJS ja usados pelo seletor de arquivo local).
  **Android real de ponta a ponta** (testado no emulador com dados reais da
  producao). **Web/Wasm bloqueado por CORS** (`net::ERR_FAILED`, testado com
  Chromium headless via Playwright) — limitacao de plataforma sem
  workaround sem proxy, documentada, tela nao quebra. `versionCode`/
  `versionName`: `4`/`0.2.1-lab` → `5`/`0.3.0-lab`.
- Nenhuma integracao real usa o Ktor para MSAL/OneDrive ainda — so Dropbox
  (FASE 11.1).
- **FASE 11.1b** (commit `9d98a0b` no lab): duas mudancas. (1) Reenquadramento
  do projeto como oficial — todo texto de UI/launcher/PWA que dizia
  "mock"/"demo"/"POC"/"Lab" trocado por linguagem neutra (nome de
  pasta/pacote/`applicationId` nao mudou). "Modo Demo" virou "Login de
  teste" (continua sendo o unico jeito de entrar ate o MSAL real da
  FASE 11.3 — funcionalidade identica, so o rotulo mudou). (2) Dropbox real
  na Web: o link direto (bloqueado por CORS, FASE 11.1) foi trocado pela
  API oficial do Dropbox via **OAuth PKCE** (popup, nao navega a pagina
  inteira — preserva o estado do Compose; `dropbox-callback.html`; token em
  `localStorage` com renovacao automatica; chamada a
  `sharing/get_shared_link_file`), reaproveitando o mesmo App Key publico
  do fluxo ADM do app real (`AdminConfig.DROPBOX_APP_KEY`). Android
  continua no link direto, sem mudanca de comportamento (regressao
  confirmada no emulador). Testado com Chromium headless: o popup abre com
  os parametros OAuth corretos, mas o Dropbox recusa com
  `scope_not_granted` — **faltam duas acoes externas no Dropbox App
  Console que so o dono da conta pode fazer**, ver secao 6, item 5, abaixo.
  `versionCode`/`versionName`: `5`/`0.3.0-lab` → `6`/`0.3.1`.
- **FASE 11.2** (commit `ebd44c3` no lab): parser compartilhado
  `LabWorkbookParser.kt` (codigo proprio, Android+Web) alinhado com as
  regras do `ScaleWorkbookParser.kt` oficial, confirmado por diff linha a
  linha do codigo real (so leitura). Ranges fixos de linha/coluna em vez de
  auto-deteccao (Escalistas: nomes desde a linha 2, data fixa na linha 2,
  status em `3..32`; Escala: 30 linhas fixas `2..31`); validacao de
  calendario real nas datas (`31/02` rejeitado, `29/02` so em ano
  bissexto, usando `LabDate.monthLength` ja existente); assimetria de
  separadores replicada (colaborador: 4 separadores incluindo `;`; equipe:
  3, sem `;`); novo campo `ShiftDay.label` reproduzindo o `labelFor`
  oficial (`BH` → "Banco de horas", `ANIVERSARIO` → "Folga aniversário",
  `FOLGA` com status → "Folga / `<status>`", `"Trabalho sem turno
  localizado"`). 8 testes novos (`LabWorkbookParserTest.kt`, 21 no total,
  0 falhas). Testado no emulador com a escala real do Dropbox: mesmos 30
  dias/colaboradores de antes (arquivo real ja respeitava o layout fixo,
  sem regressao), `"Folga / DF"` confirmado visualmente na aba Escala.
  Limitacao conhecida documentada, nao corrigida: sem atalho para celulas
  de data POI cruas (o pipeline sempre passa por
  `DataFormatter`/SheetJS) — nao afeta o arquivo real usado hoje.
  `versionCode`/`versionName`: `6`/`0.3.1` → `7`/`0.4.0`.
- **FASE 11.2b** (commit `e838057` no lab): usuario revisou visualmente e
  apontou "cards a mais" nao fieis ao app real e o horario de pausa nao
  batendo. Auditoria tela a tela contra `EscalaSOC` (so leitura) achou 4
  cards genuinamente extras (sem equivalente nenhum no app real) e 1
  divergencia de calculo, todos corrigidos: removidos `"Migração KMP"`
  (Perfil, meta-comentario sobre a migracao em si), `"Dia sem escala"` +
  `"Lista do mês"` + a lista completa de um card por dia do mes visivel
  (Escala — o `CalendarScreen.kt` real so mostra o grid + detalhe do dia
  selecionado, sem lista dia-a-dia nenhuma; essa era a principal fonte de
  cards extras), e o aviso `"Dados de plantão (exemplo)"` (Plantão).
  Corrigido tambem: o texto `"Janela permitida"` da pausa sempre repetia
  o offset fixo (`"1h após o início"`) para qualquer turno, em vez de
  calcular a janela real por tipo de turno como o app real faz
  (`PauseWindow.kt`: inicio do turno +120min a +285min, 165min de
  janela) — novo `ScheduleSummary.pauseWindowStart`/`pauseWindowEnd`
  (Manhã 09:00–11:45, Tarde 15:00–17:45, Madrugada 03:00–05:45, Noite
  21:00–23:45). O horario sugerido especifico (`pauseLabel`, ex.
  "08:00 - 08:15") ja batia com o padrao real (offset 60min + 15min de
  duracao) — nao precisou mudar. 21 testes (0 falhas, nenhum dependia do
  que foi removido). Validado visualmente no emulador.
  `versionCode`/`versionName`: `7`/`0.4.0` → `8`/`0.4.1`.
- **FASE 11.2c** (commit `b022ce3` no lab): com o Dropbox ja configurado
  (usuario confirmou funcionando), mais divergencias apontadas e
  corrigidas. **Importacao real de Plantao**: novo
  `model/PlantaoWorkbookParser.kt` (codigo proprio, regras portadas
  exatamente do `PlantaoWorkbookParser.kt` oficial, so leitura — mesma
  busca de cabecalho plantonista/data inicio/data fim em qualquer aba,
  mesma regex `(\d{1,2})/(\d{1,2})/(\d{2,4})\s*-?\s*(\d{1,2}):(\d{2})`,
  mesmas 3 validacoes de linha, mesmo erro exato quando nada e encontrado);
  botao "Importar relatorio" na tela Plantao (real: fica dentro da tela
  Plantao, nao na aba Importar — confirmado por auditoria do app real).
  **"Hoje" real**: novo `platform/CurrentDate.kt` (`todayLabDate()`,
  Android `java.time.LocalDate.now()`/Web `new Date()` via JS) — antes
  `nextShift`/`nextRest` e a selecao inicial da aba Escala eram sempre "o
  primeiro dia da lista importada", nao a data real do dispositivo.
  **Periodo limitado ao ciclo 26→25**: `ScheduleSummary` agora filtra os
  dias para esse ciclo (ancorado em "hoje" real) antes de contar
  trabalho/folga/horas — protecao extra que o app real nao tem
  explicitamente (confia na leitura fixa de 30 linhas). **6 sugestoes de
  pausa** (era 1). **Icone do clima**: emoji → `Icon` vetorial (emoji podia
  nao renderizar no Compose Web/Wasm, sem fonte de emoji colorida). **Logo
  do cabecalho**: escudo azul/roxo com "S" (porte literal do app real,
  `SocLogo.kt`) → mini calendario sem letra, ja que o app representa o ICI
  inteiro agora. 28 testes (0 falhas) + validacao manual completa no
  emulador (data real do aparelho, 11/07/2026).
  `versionCode`/`versionName`: `8`/`0.4.1` → `9`/`0.5.0`.
- **FASE 11.2d** (commit `f6ef52a` no lab): usuario pediu atualizacao real
  do app, igual ao Android — ja tinha subido o APK do KMP
  (`EscalaICI-latest.apk`) na mesma pasta Dropbox do app oficial e
  perguntou se dava pra reaproveitar o mesmo `version.json`. Confirmado
  por leitura do codigo real (`AppUpdateManager.fetchManifest()`, so
  leitura): o parser usa `org.json.JSONObject` manual com
  `optInt`/`optString`, que ignora chaves desconhecidas em silencio (o
  manifesto real ja convive hoje com um campo extra `releaseNotes` que o
  app oficial nunca le) — entao dá para adicionar campos novos
  (`kmpVersionCode`/`kmpVersionName`/`kmpApkUrl`/`kmpChangelog`) no MESMO
  arquivo sem quebrar o app oficial. Novo `model/AppUpdateModels.kt` +
  `platform/AppUpdateChecker.kt` (`expect`/`actual`): Android e porte fiel
  do `AppUpdateManager.kt` real (mesmo algoritmo — manifesto → compara
  versionCode → checa permissao "instalar apps desconhecidos" → baixa APK
  pro `cacheDir/updates/` → abre instalador via `FileProvider`/
  `ACTION_VIEW`); Web retorna `NotSupported` (sem conceito de instalar
  APK no navegador). Novo `AndroidManifest.xml`
  (`REQUEST_INSTALL_PACKAGES` + `FileProvider` com autoridade
  `${applicationId}.fileprovider`, confirmada no manifest final
  compilado) + `res/xml/file_paths.xml`. Testado no emulador com o
  `version.json` **real de producao**: sem os campos `kmp*` ainda
  (esperado), mostrou corretamente "Você já está usando a versão mais
  recente." — confirma rede/parser/UI ponta a ponta. APK de release
  gerado, copiado para `~/Downloads/EscalaICI-KMP-Lab-latest.apk`.
  **PENDENTE**: usuario adicionar os 4 campos `kmp*` no `version.json`
  real (passo a passo com o JSON exato em
  `EscalaICI-KMP-Lab/docs/PENDENCIAS-EXTERNAS.md`, item 2) para validar o
  fluxo completo de baixar+instalar.
  `versionCode`/`versionName`: `9`/`0.5.0` → `10`/`0.6.0`.
- **FASE 11.2e** (commit `abb8e3b` no lab): usuario confirmou que ja
  adicionou os campos `kmp*` no `version.json` real (FASE 11.2d concluida)
  e pediu para padronizar, dali em diante, o processo de gerar
  APK+`version.json` do EscalaICI — sempre na mesma pasta que ele ja usa
  para o EscalaSOC (`/home/lvergani/Downloads/dropbox_update_scripts`),
  nome fixo `EscalaICI-latest.apk`, **upload sempre manual** (rodar os
  scripts automaticos de publicacao estava dando erro para este app).
  Novo `gerar_update_escalaici_local.sh` (nessa pasta, fora deste
  repositorio): copia o APK de release ja gerado pelo Gradle, confere os
  campos `kmp*` do `version.json` local, imprime instrucoes de upload
  manual — **nunca fala com a API do Dropbox**. Scripts antigos do
  EscalaSOC (`publicar_update.sh`/`.bat`/`upload_update_dropbox.py`)
  ganharam avisos no topo deixando claro que nao servem para o EscalaICI,
  sem alterar o comportamento deles para o EscalaSOC. Confirmado via
  `apksigner verify --print-certs` que `./gradlew clean :composeApp:assembleRelease`
  continua assinando com a mesma keystore de sempre
  (`escalaici-kmp-lab.jks`, `CN=Escala ICI KMP Lab, OU=ICI, O=ICI, C=BR`,
  desde a FASE 11.0c) — e que o APK release instala por cima da build
  debug ja presente no emulador sem precisar desinstalar, confirmando que
  debug e release usam a mesma chave (requisito para o botao "Atualizar
  aplicativo" funcionar entre versoes). 28 testes (0 falhas) +
  `wasmJsBrowserDistribution` tambem verificados no mesmo build limpo.
  **PENDENTE**: usuario subir manualmente `EscalaICI-latest.apk` +
  `version.json` (ja prontos localmente) para o Dropbox.
  `versionCode`/`versionName` mantidos em `10`/`0.6.0` (sem mudanca
  funcional, so padronizacao de processo).

### Nota tecnica registrada (nao repetir o erro)

`ktor = "3.5.1"` quebrou a compilacao Web/Wasm com erros do tipo
`Missing stdlib class`/`Unresolved reference 'ByteArray'` no codigo gerado
de resources — incompatibilidade entre o Kotlin usado para construir o
Ktor 3.5.x e o Kotlin `2.2.10` fixado neste projeto (`gradle/libs.versions.toml`,
`kotlin = "2.2.10"`). Downgrade para `ktor = "3.3.0"` (mesma linha do
Kotlin 2.2) resolveu. Se uma fase futura atualizar o Kotlin do projeto,
reavaliar subir a versao do Ktor junto — nao assumir que a ultima versao
estavel do Ktor sempre funciona sem testar o build Wasm primeiro.

## 4. Descoberta importante que CORRIGE uma suposicao anterior deste spec

Ao planejar isto, eu (a sessao anterior) tinha concluido que "parsing real
de XLS so e viavel em Android nesta fase, porque o parser oficial do app
real usa Apache POI (JVM-only, nao roda em Kotlin/Wasm)". **Essa conclusao
estava certa sobre o app real, mas errada sobre o laboratorio**: o usuario
sugeriu usar JavaScript para o parser Web, e ao verificar o codigo do lab
descobri que **isso ja existe desde a FASE 9c-4**:

- Android: `composeApp/src/androidMain/kotlin/.../platform/WorkbookImportLauncher.android.kt`
  le o arquivo com Apache POI de verdade (bytes reais → linhas).
- Web/Wasm: `composeApp/src/wasmJsMain/resources/workbook-import.js` +
  `index.html` carregam **SheetJS por CDN** e usam `XLSX.read(...)` para ler
  o arquivo `.xls`/`.xlsx` real no navegador (bytes reais → linhas), depois
  serializam para o Kotlin via `platform/WorkbookImportLauncher.wasmJs.kt`.

Ou seja: **a leitura binaria real ja e simetrica e real nas duas
plataformas hoje** (confirmado tambem no `README.md` do lab, secao
"Checklist de apresentacao (FASE 9c-7)", criterio "Importacao XLS funciona
em ambas as plataformas... Android via Apache POI, Web/Wasm via SheetJS").

**O que realmente falta** nao e "Web nao consegue ler o arquivo real" — e
que as duas plataformas alimentam o mesmo parser semantico compartilhado
`commonMain/model/LabWorkbookParser.kt`, que e **heuristico** (escrito do
zero para o lab, nao reaproveita nem replica 100% as regras do parser
oficial `ScaleWorkbookParser.kt` do app real — colunas/formatos exatos,
mapeamento de status, avisos). Como esse parser e codigo compartilhado,
**melhorar essa logica beneficia Android e Web ao mesmo tempo** — nao e
preciso nenhuma bifurcacao por plataforma para isso. Ajustar a FASE 11.2
(abaixo) para refletir isso: o trabalho e refinar `LabWorkbookParser.kt`
para bater com as regras oficiais (abas "Escala"/"Escalistas", formatacao
pt-BR, mapeamento de status/turno), lendo `EscalaSOC/app/src/main/java/br/com/leorvergani/escalasoc/data/parser/ScaleWorkbookParser.kt`
como fonte de verdade (so leitura, nao copiar/importar o arquivo).

## 5. Descobertas de seguranca (inventario feito por leitura em `EscalaSOC`)

Os "segredos" do app real relevantes aqui **ja estao commitados em texto
puro no repositorio de producao** — nao sao segredos protegidos hoje, sao
valores de cliente publico (PKCE) ou links-capacidade. Copia-los para o lab
**nao cria risco novo** que ja nao exista no repo/APK real:

| Valor | Onde vive hoje (EscalaSOC, so leitura) | Pode copiar para o lab? |
|---|---|---|
| MSAL `client_id`/`tenant_id`/`redirect_uri` | `app/src/main/res/raw/auth_config_single_account.json` | Sim — cliente publico PKCE, sem secret |
| Dropbox `DROPBOX_SCALE_URL` (link `dl=1` da escala) | `app/src/main/java/.../data/cloud/DropboxCloudConfig.kt` | Sim — link-capacidade ja publico |
| Dropbox App Key (fluxo ADM, PKCE) | `app/src/main/java/.../data/admin/AdminConfig.kt` | Sim, mas **baixa prioridade** (FASE 11.4, stretch) |
| Link SharePoint/OneDrive ADM fixo | `AdminConfig.kt` (`ONEDRIVE_SCALE_FOLDER_SHARED_URL`) | Sim, mesma prioridade baixa acima |
| E-mails admin permitidos | `AdminConfig.ALLOWED_ADMIN_EMAILS` | Sim, se/quando implementar fluxo ADM |

**NAO copiar para o lab** (nao sao publicos, sao dado de runtime/dispositivo
ou credencial de assinatura):
- Tokens Dropbox ADM (access/refresh) — vivem em `SharedPreferences` do
  dispositivo (`AdminStateStorage.kt`), nao em arquivo de repo.
- `keystore.properties` / senhas de assinatura de release.
- `google-services.json` (Firebase) — nem se aplica, Firebase fora de escopo.

Conforme cada valor acima for efetivamente copiado para o lab, **atualizar
a tabela da secao 8 deste spec** com o caminho exato no lab, para o usuario
saber onde trocar cada chave no futuro.

## 6. Decisoes ja confirmadas com o usuario (nao renegociar)

1. **Ordem**: dados reais (Dropbox + parser) entram antes do login MSAL
   real.
2. **O login por colaborador de teste continua existindo** como fallback ao
   lado do login real — util se a rede falhar durante uma apresentacao ao
   vivo. Renomeado de "Modo Demo" para "Login de teste" na FASE 11.1b
   (so o rotulo, mesma funcionalidade) — hoje ainda e o **unico** jeito de
   entrar no app, ja que o MSAL real (FASE 11.3) nao foi implementado.
3. **iOS**: sem target configurado ainda (`iosMain` nao existe, nenhum
   `iosArm64()`/`iosSimulatorArm64()` no Gradle). O ambiente de execucao
   usado ate agora e Linux — **nao da para compilar/testar Apple targets
   aqui** (exige macOS + Xcode). Preparar o codigo pensando em
   `expect/actual` (mesmo padrao ja usado por `WorkbookImportLauncher`), mas
   so declarar/validar o target quando houver um Mac disponivel.
4. **Icone novo**: o usuario pediu um icone proprio para o lab (mini
   calendario, sem nenhum texto), diferente do escudo do app SOC, porque
   este laboratorio e mais amplo ("Escala Geral do ICI") — usar a mesma
   paleta/gradiente do tema atual. **FEITO (FASE 11.0b, commit `b81adce`)**:
   `icon.svg`/`icon-maskable.svg` do PWA trocados (calendario com header,
   grade de dias, marcador "hoje", aneis de espiral no topo); PNGs regerados
   via `rsvg-convert`; Android ganhou seu **primeiro** adaptive icon
   customizado (`mipmap-anydpi-v26/ic_launcher.xml` + camadas
   `drawable-xxxhdpi/ic_launcher_{background,foreground}.png` + PNGs legado
   `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}`), com `android:icon`/
   `android:roundIcon` adicionados ao `AndroidManifest.xml` (antes o app nao
   tinha nenhum icone customizado, so o padrao do AGP). Validado
   visualmente no emulador. `versionCode`/`versionName`: `3`/`0.2.0-lab`.
5. **Projeto oficial, nao mais laboratorio/POC** (FASE 11.1b): o usuario
   decidiu que este projeto passa a ser tratado como o caminho oficial de
   migracao para KMP, rodando em paralelo ao app Android atual ate
   substitui-lo — nao mais um experimento descartavel. Nome de
   pasta/pacote/`applicationId` **nao muda nesta fase** (decisao
   explicita — troca de `applicationId` exigiria novo APK assinado,
   incompativel com o instalado, e atualizar referencias em varios specs;
   fica para uma fase dedicada se o usuario pedir). Todo texto de UI/
   launcher/PWA que dizia "mock"/"demo"/"POC"/"Lab" foi trocado por
   linguagem neutra.
6. **Pendencia externa para Dropbox real na Web (FASE 11.1b)**: o fluxo
   OAuth PKCE implementado (ver FASE 11.1b na secao 3) esta correto —
   testado com Chromium headless, o popup abre com os parametros certos —
   mas o Dropbox recusa a autorizacao com `scope_not_granted`. **Duas acoes
   no Dropbox App Console, que so o dono da conta pode fazer**, faltam
   antes de testar de ponta a ponta:
   - **Permissions** → habilitar o escopo `sharing.read` para o app do
     `client_id` `5by0pkzt2bgx95g` (o mesmo App Key do fluxo ADM, que hoje
     so tem `files.content.read`/`files.content.write` habilitados).
   - **OAuth 2 → Redirect URIs** → adicionar
     `http://localhost:8080/dropbox-callback.html` (dev local; quando o PWA
     tiver host de producao, adicionar essa URI tambem).
   Mesma logica de pausa ja prevista para o MSAL Web na FASE 11.3 (secao 7):
   implementar o que for codavel e documentar exatamente o que falta, sem
   bloquear o resto do plano. **Passo a passo completo (com onde clicar):**
   `EscalaICI-KMP-Lab/docs/PENDENCIAS-EXTERNAS.md`, item 1 — esse arquivo e
   a fonte de verdade para qualquer acao externa pendente, atualizar la
   primeiro quando uma fase nova criar uma pendencia parecida (ex.: Azure
   AD na FASE 11.3).

## 7. Plano de sub-fases (retomar daqui)

| Fase | Escopo | Status |
|---|---|---|
| **11.0** | Fundacao de rede (Ktor). | **DONE** (commit `1dd02d7`) |
| **11.0b** | Icone proprio do lab (calendario, sem texto, mesma paleta), Android + PWA. | **DONE** (commit `b81adce`) |
| **11.0c** | Chave de assinatura propria (debug+release) + APK de release para instalar no celular junto do app oficial. Ver secao 10. | **DONE** (commit `2ed599b`) |
| **11.1** | Download real da escala via Dropbox: copiar `DROPBOX_SCALE_URL` para uma config do lab (`commonMain`); novo repositorio usando Ktor (`HttpClient.get(url)`) buscando o link com `dl=1`; wire no botao "Escolher arquivo"/"Procurar escalas" da aba Importar, com loading e card de erro amigavel (offline/falha nao pode quebrar a tela — vai ser demonstrado ao vivo). Bytes reais alimentam o `LabWorkbookParser` atual nas duas plataformas. | **DONE** (commit `f41c3a5` no lab). **Android: real de ponta a ponta** (testado no emulador, dados reais da producao). **Web/Wasm: bloqueado por CORS** (`net::ERR_FAILED`, testado com Chromium headless/Playwright) — o link Dropbox nao devolve `Access-Control-Allow-Origin`, limitacao de plataforma sem workaround sem proxy; a tela mostra card de erro amigavel, nao quebra. Ver secao "Validacao da FASE 11.1" no `README.md` do lab. |
| **11.1b** | Dropbox real na Web via OAuth PKCE (API oficial, `sharing/get_shared_link_file`) substituindo o link direto bloqueado por CORS; reenquadramento do projeto como oficial (remove linguagem mock/demo/POC/Lab de textos visiveis). | **DONE** (commit `9d98a0b` no lab). Testado com Chromium headless: popup abria com parametros OAuth corretos, mas Dropbox recusava com `scope_not_granted` ate o usuario cadastrar o escopo `sharing.read` + redirect URI no App Console (ver `EscalaICI-KMP-Lab/docs/ROADMAP.md`). **Confirmado funcionando de ponta a ponta pelo usuario em 2026-07-11.** Android sem mudanca de comportamento. |
| **11.2** | Refinar o parser **compartilhado** `LabWorkbookParser.kt` para bater com as regras do `ScaleWorkbookParser.kt` oficial (ver secao 4 — Android e Web ja leem bytes reais, o gap e semantico, nao de plataforma). Ganho visual mais importante: dados reais e corretos na tela em ambas as plataformas. | **DONE** (commit `ebd44c3` no lab). Ranges fixos de linha/coluna (antes auto-detectados), validacao de calendario real nas datas, assimetria de separadores replicada, rotulo nuancado `labelFor` (BH/Aniversario/Folga com status). 8 testes novos (21 no total, 0 falhas). Testado no emulador com a escala real: mesmos 30 dias/colaboradores de antes (sem regressao), `"Folga / DF"` confirmado visualmente. Limitacao conhecida documentada (atalho de data POI crua nao implementado, nao afeta o arquivo real). Ver secao "Validacao da FASE 11.2" no `README.md` do lab. |
| **11.2b** | Fidelidade visual/funcional: usuario apontou "cards a mais" nao fieis ao app real e o horario de pausa nao batendo. Auditoria tela a tela contra `EscalaSOC` (so leitura) para achar e corrigir cada divergencia real. | **DONE** (commit `e838057` no lab). 4 cards extras removidos (sem equivalente real): `"Migração KMP"` (Perfil), `"Dia sem escala"` + `"Lista do mês"` + lista dia-a-dia inteira (Escala — principal fonte do problema), aviso `"Dados de plantão (exemplo)"` (Plantão). Pausa corrigida: `"Janela permitida"` agora usa a formula real (`PauseWindow.kt`: inicio do turno +120min a +285min) por tipo de turno, em vez de repetir o offset fixo. Testado: 21 testes (0 falhas) + validacao visual no emulador. |
| **11.2c** | Testando com o Dropbox ja configurado, usuario apontou mais divergencias: falta botao de importar Plantao real, "hoje" nao vem da data real do dispositivo, resumo do periodo sem limite de ciclo 26-25, poucas sugestoes de pausa, icone do clima sem icone na Web, logo do cabecalho ainda com escudo+S do SOC. | **DONE** (commit `b022ce3` no lab). Novo `PlantaoWorkbookParser.kt` com regras portadas exatamente do parser oficial (mesma busca de cabecalho, regex de data+hora, validacoes de linha, erro exato); botao "Importar relatorio" na tela Plantao. Nova ancora de "hoje" real (`platform/CurrentDate.kt`, `todayLabDate()`) usada em `nextShift`/`nextRest` e selecao inicial da aba Escala. Resumo do periodo agora filtra para o ciclo 26-25 antes de contar. 6 sugestoes de pausa (era 1). Icone do clima virou `Icon` vetorial (era emoji). Logo do cabecalho virou mini calendario sem letra (era escudo+S, porte literal do app real). 28 testes (0 falhas) + validacao manual completa no emulador com a data real do aparelho. |
| **11.2d** | Usuario pediu atualizacao real do app (igual ao Android): baixar/instalar nova versao pelo botao "Atualizar aplicativo", reaproveitando o mesmo `version.json` ja hospedado no Dropbox do app oficial (usuario ja subiu o APK do KMP na mesma pasta). | **DONE no codigo** (commit `f6ef52a` no lab). Porte fiel do `AppUpdateManager.kt` real: mesmo `version.json` (`DropboxCloudConfig.APP_UPDATE_MANIFEST_URL`), campos novos `kmpVersionCode`/`kmpVersionName`/`kmpApkUrl`/`kmpChangelog` (confirmado por leitura do codigo real que o parser oficial ignora chaves desconhecidas, entao isso nao quebra o app oficial); mesmo algoritmo de baixar+checar permissao+instalar via `FileProvider`/`ACTION_VIEW`. Testado no emulador com o `version.json` real de producao: sem os campos `kmp*` ainda, mostrou corretamente "Você já está usando a versão mais recente." — confirma rede/parser/UI funcionando ponta a ponta. Usuario confirmou em 2026-07-11 que ja adicionou os campos `kmp*` no `version.json` real. |
| **11.2e** | Padronizar o processo de release local do EscalaICI (APK + `version.json`) sem nenhum upload automatico para o Dropbox — usuario faz isso manualmente sempre (rodar os scripts antigos do EscalaSOC dava erro para este app). | **DONE** (commit `abb8e3b` no lab; arquivos do processo de release vivem fora do repositorio, em `/home/lvergani/Downloads/dropbox_update_scripts`). Novo script `gerar_update_escalaici_local.sh` (nessa pasta): copia o APK de release ja gerado pelo Gradle para `EscalaICI-latest.apk`, confere os campos `kmp*` do `version.json` local, imprime instrucoes de upload manual — **nunca chama a API do Dropbox**. Scripts antigos do EscalaSOC (`publicar_update.sh`/`.bat`/`upload_update_dropbox.py`) ganharam avisos no topo deixando claro que nao servem para o EscalaICI. Confirmado via `apksigner verify --print-certs`: build limpa (`./gradlew clean :composeApp:assembleRelease`) continua assinada com a mesma keystore de sempre (`escalaici-kmp-lab.jks`, `CN=Escala ICI KMP Lab`); APK release reinstalado por cima do debug no emulador sem precisar desinstalar, confirmando que a mesma chave cobre debug+release. **PENDENTE**: usuario subir manualmente `EscalaICI-latest.apk` + `version.json` (ja prontos localmente) para o Dropbox — ver `EscalaICI-KMP-Lab/docs/PENDENCIAS-EXTERNAS.md`, item 2. `versionCode`/`versionName` mantidos em `10`/`0.6.0` (sem mudanca funcional, so padronizacao de processo). |
| **11.3** | Login MSAL real (Android): copiar `auth_config_single_account.json` real para `androidMain/res/raw/`; dependencia `com.microsoft.identity.client:msal` (ja no catalogo, `libs.versions.toml`, so nao usada ainda); novo `expect/actual MicrosoftAuthLauncher` (mesmo padrao do `WorkbookImportLauncher`); mapear e-mail logado para um dos membros mock (lvergani/alamancio/altaborda) como simplificacao documentada (sem diretorio real de RH no lab). Manter o "Login de teste" identico, como fallback. Web: e-mail MSAL real exige uma **nova redirect URI cadastrada pelo usuario no Microsoft Entra ID** (acao que so ele pode fazer) — implementar o que for codavel (URL de autorizacao, PKCE, parse do retorno) e documentar exatamente qual URI cadastrar, pausando essa peca especifica ate confirmacao do usuario. | PENDENTE |
| **11.4** *(stretch, baixa prioridade)* | OneDrive/Graph real (Android) para localizar a planilha automaticamente, reaproveitando as primeiras estrategias do `MicrosoftGraphClient`/`OneDriveScaleRepository` reais. So depois de 11.1–11.3 estaveis. | PENDENTE, baixa prioridade |
| **11.5** | Consolidacao: atualizar `README.md` do lab ("Fora do escopo" — tirar o que passou a ser real); `docs/ROADMAP.md` com `FASE 11.x`; tabela de paridade real por integracao x plataforma (Android/Web/iOS) com ✅/⚠️/❌ e motivo tecnico exato; atualizar a tabela da secao 8 deste spec com os caminhos reais de cada chave copiada. | PENDENTE |

Plano detalhado tambem existe em
`/home/lvergani/.claude/plans/humble-spinning-yao.md` (arquivo de plano do
Claude Code, pode nao existir/ser acessivel a outra ferramenta de IA — este
spec e a fonte de verdade autossuficiente, aquele arquivo e so um espelho
complementar).

## 8. Onde ficam as chaves reais no lab (atualizar a cada fase)

| Chave/valor | Fonte real (EscalaSOC) | Local no lab | Status |
|---|---|---|---|
| MSAL `client_id`/`tenant_id`/`redirect_uri` | `app/src/main/res/raw/auth_config_single_account.json` | (ainda nao copiado — planejado para `composeApp/src/androidMain/res/raw/auth_config_single_account.json` na FASE 11.3) | PENDENTE |
| Dropbox `DROPBOX_SCALE_URL` | `data/cloud/DropboxCloudConfig.kt` | `composeApp/src/commonMain/kotlin/.../model/RemoteScaleConfig.kt` | DONE (FASE 11.1) |
| Dropbox App Key (ADM, upload) | `data/admin/AdminConfig.kt` | (nao planejado ainda — so na FASE 11.4, stretch) | NAO INICIADO |
| Dropbox App Key (OAuth Web, leitura) | `data/admin/AdminConfig.kt` (mesmo valor, reaproveitado p/ outro fim) | `composeApp/src/commonMain/kotlin/.../model/DropboxAuthConfig.kt` | DONE no codigo (FASE 11.1b) — **PENDENTE** habilitar escopo `sharing.read` + registrar redirect URI no App Console (secao 6, item 6) |
| Link OneDrive/SharePoint ADM | `data/admin/AdminConfig.kt` | (idem ADM upload) | NAO INICIADO |

## 9. Arquivos criticos

- `EscalaICI-KMP-Lab/gradle/libs.versions.toml`,
  `EscalaICI-KMP-Lab/composeApp/build.gradle.kts` (Ktor ja adicionado; POI ja
  presente em `androidMain`; MSAL ja no catalogo, sem uso ainda)
- `EscalaICI-KMP-Lab/composeApp/src/commonMain/kotlin/.../platform/`:
  `RemoteBytesDownloader.kt` (`expect downloadBytes`) e
  `WorkbookBytesReader.kt` (`expect readWorkbookFromBytes`) ja existem
  (FASE 11.1); proximo `expect` a criar aqui e o launcher MSAL (FASE 11.3).
- `EscalaICI-KMP-Lab/composeApp/src/commonMain/kotlin/.../model/RemoteScaleConfig.kt`
  (config do link Dropbox, FASE 11.1),
  `.../model/DropboxAuthConfig.kt` (App Key/redirect URI/escopo OAuth,
  FASE 11.1b) e `.../repository/DropboxScaleRepository.kt` (repositorio
  remoto, FASE 11.1)
- `EscalaICI-KMP-Lab/composeApp/src/commonMain/kotlin/.../platform/DropboxSharedLinkFetcher.kt`
  (`expect downloadDropboxSharedLink`, FASE 11.1b) — Android delega para
  `downloadBytes` (link direto), Web/Wasm roda o fluxo OAuth completo.
- `EscalaICI-KMP-Lab/composeApp/src/androidMain/kotlin/.../platform/*.android.kt`
  (actuals reais — `RemoteBytesDownloader.android.kt`/`WorkbookBytesReader.android.kt`/
  `DropboxSharedLinkFetcher.android.kt` ja existem)
- `EscalaICI-KMP-Lab/composeApp/src/wasmJsMain/kotlin/.../platform/*.wasmJs.kt`
  + `resources/*.js` (actuals reais, ja incluindo SheetJS, `fetch` nativo via
  `remote-download.js`, e o fluxo OAuth PKCE completo em `dropbox-auth.js` +
  `resources/dropbox-callback.html`, FASE 11.1b)
- `EscalaICI-KMP-Lab/composeApp/src/commonMain/kotlin/.../model/LabWorkbookParser.kt`
  (parser compartilhado, regras alinhadas com o oficial na FASE 11.2) +
  `commonTest/.../model/LabWorkbookParserTest.kt` (8 testes, FASE 11.2)
- `EscalaICI-KMP-Lab/README.md`, `EscalaICI-KMP-Lab/docs/ROADMAP.md`
  (documentacao por sub-fase, ja com entrada da FASE 11.0)
- **So leitura, nunca escrita**:
  `EscalaSOC/app/src/main/java/.../data/cloud/DropboxCloudConfig.kt`,
  `.../data/parser/ScaleWorkbookParser.kt`,
  `.../res/raw/auth_config_single_account.json`,
  `.../data/remote/microsoft/MicrosoftAuthManager.kt`,
  `.../data/admin/AdminConfig.kt` (fontes de verdade dos valores a copiar)

## 10. APK de release do lab (paralelo ao app oficial, para instalar no celular)

O usuario quer instalar o lab **junto** com o app oficial `EscalaSOC` no
mesmo celular, para acompanhar a evolucao lado a lado. Isso ja funciona sem
nenhuma mudanca de `applicationId` — o lab usa
`br.com.leorvergani.escalaici.kmp.lab`, diferente de
`br.com.leorvergani.escalasoc` do app oficial, entao os dois convivem no
mesmo aparelho normalmente.

O que foi adicionado nesta fase foi uma **chave de assinatura propria do
lab**, para toda build (debug e release) ser sempre assinada com a mesma
chave — sem isso, cada reinstalação com uma chave diferente exige
desinstalar o app antes (Android bloqueia update com assinatura
divergente).

- Keystore gerado: `EscalaICI-KMP-Lab/escalaici-kmp-lab.jks` (raiz do
  projeto do lab, **gitignored** — nunca commitar).
- Config de senha/alias: `EscalaICI-KMP-Lab/keystore.properties` (raiz do
  projeto do lab, **gitignored** — nunca commitar, nunca imprimir o
  conteudo em log/terminal). Formato (mesmo padrão do `EscalaSOC/keystore.properties`):
  ```properties
  storeFile=<caminho absoluto para escalaici-kmp-lab.jks>
  storePassword=...
  keyAlias=escalaici-kmp-lab
  keyPassword=...
  ```
- Wiring em `composeApp/build.gradle.kts`: bloco `signingConfigs { create("lab") { ... } }`
  lendo esse `keystore.properties` (só se o arquivo existir — build sem o
  arquivo continua funcionando sem assinatura customizada), aplicado tanto
  em `buildTypes.debug` quanto `buildTypes.release` — mesma lógica do
  `EscalaSOC/app/build.gradle.kts`.
- **Certificado**: `CN=Escala ICI KMP Lab, OU=ICI, O=ICI, C=BR`, RSA 2048,
  validade 10000 dias, alias `escalaici-kmp-lab`.
- **Build:** `./gradlew :composeApp:assembleRelease` (raiz do projeto do
  lab). Saída: `composeApp/build/outputs/apk/release/composeApp-release.apk`.
- **Onde pegar o APK para instalar no celular**: copiado para
  `~/Downloads/EscalaICI-KMP-Lab-latest.apk` (local fixo — sobrescrever essa
  cópia a cada novo release, mesmo padrão do
  `EscalaSOC-latest.apk` do app oficial, mas em pasta separada — **este APK
  não faz parte do pipeline de update via Dropbox do app oficial**, é só
  para sideload manual).
- **Se o celular já tinha uma instalação anterior assinada com outra
  chave** (ex.: builds antigas deste lab, assinadas com a chave debug
  padrão do AGP antes desta fase): `adb uninstall br.com.leorvergani.escalaici.kmp.lab`
  antes de instalar a nova, senão a instalação falha com
  `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. Depois desta fase isso não deve mais
  acontecer, pois toda build (debug/release) usa a mesma chave.
- **A cada novo release**: subir `versionCode`/`versionName` (seção 2),
  rodar `assembleRelease`, copiar para `~/Downloads/EscalaICI-KMP-Lab-latest.apk`.

## 11. Como validar cada sub-fase

```bash
cd /home/lvergani/AndroidStudioProjects/EscalaICI-KMP-Lab
./gradlew :composeApp:assembleDebug :composeApp:wasmJsBrowserDistribution
./gradlew :composeApp:testDebugUnitTest   # quando a fase tocar model/
```
- Instalar o APK no emulador (`adb install -r` + `adb shell am start`) e
  testar o fluxo real alterado na fase.
- Subir `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`, testar em
  `http://localhost:8080/`, parar o processo ao final.
- Conferir `git status`/`git diff` em `EscalaSOC` — deve continuar limpo.
- Confirmar que `versionCode`/`versionName` subiram (secao 2).
- Commit por sub-fase: `FASE 11.N: <resumo>`.

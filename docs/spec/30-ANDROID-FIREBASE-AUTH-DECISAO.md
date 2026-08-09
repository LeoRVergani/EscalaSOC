# Decisão técnica: Firebase Auth no Android

> Este documento é **spec-only**. Nenhuma fase aqui descrita autoriza
> alterar código, Gradle, Firebase Console ou Firestore Rules. É a
> continuação das specs 22 (`docs/spec/22-FIREBASE-SEGURANCA-RULES-E-AUTH.md`)
> e 23 (`docs/spec/23-FIREBASE-AUTH-MSAL-VIABILIDADE.md`), agora cruzando
> aquela análise com o estado real do dashboard (FASE 8g-0/8g-0.1/8g-0.2, no
> repositório separado do coordinator-dashboard).
>
> **Nota de atualização (FASE 7K-3C, `CHECKPOINT-FASE-7K-3C-FIREBASE-MICROSOFT-AUTH.md`)**:
> a recomendação de curto prazo desta spec (seção 5, "Opção A: manter
> Android sem Firebase Auth") e o plano de fases da seção 6 (POC isolada de
> Firebase Auth Microsoft em branch/módulo separado, "sem tocar em
> `MicrosoftAuthManager` nem nas telas existentes", antes de qualquer
> integração real) não são mais o estado vigente a partir da FASE 7K-3C —
> por decisão humana explícita, o Android já ganhou Firebase Auth (fases
> 7k-3a/b, contrato `usuarios/{login}` validado contra o Firebase Emulator)
> e, na FASE 7K-3C, o provedor Microsoft do Firebase Auth foi integrado
> direto em `LoginScreen`, sem a POC isolada que esta seção recomendava. A
> análise de riscos (seção 7) continua válida como referência — em
> particular, a preocupação com duplo login/duas sessões Microsoft e com
> regressão no fluxo OneDrive/Graph segue real e deve ser reavaliada quando
> o tenant Microsoft/Entra for configurado e o fluxo puder ser testado de
> verdade (hoje ele fica inerte, `MICROSOFT_TENANT_PENDENTE`). `MSAL`,
> `MicrosoftGraphClient`, `OneDriveScaleRepository` e `AdminOneDriveRepository`
> continuam intocados na FASE 7K-3C — o risco central que esta spec
> sinalizava (precisar reescrevê-los) não se concretizou porque não estava
> no escopo.

## Nota sobre numeração

A spec 23 (seção 9) já havia proposto uma sequência própria de fases
(7i-2 = spec 23; 7i-3 = protótipo isolado; 7i-4 = Cloud Function piloto de
publicação; 7i-5 = Cloud Function piloto de troca; 7i-6 = Rules em teste;
7i-7 = aplicar em produção). Este documento **reaproveita o rótulo "FASE
7i-3"** para a decisão em si (a pedido explícito desta tarefa), o que
diverge do que a spec 23 havia chamado de 7i-3 (que era o protótipo, não a
decisão). Ver seção 6 para o plano de fases revisado que resolve essa
sobreposição.

## 1. Problema

- O app Android usa **MSAL** (`MicrosoftAuthManager`) para login Microsoft
  corporativo — identidade do usuário comum, fluxo ADM de OneDrive/Graph, e
  leitura de arquivos da escala oficial via Microsoft Graph.
- MSAL resolve a identidade **para o app** (quem está logado, quais escopos
  Microsoft Graph ele tem), mas **não cria nenhuma sessão no Firebase
  Auth**. São dois sistemas de identidade completamente separados.
- Firestore Rules só enxergam `request.auth` quando existe uma sessão ativa
  do **Firebase Auth** no cliente que fez a requisição — não importa se o
  usuário está "logado" em outro sistema (MSAL, neste caso).
- Confirmado por auditoria de código (FASE 8g-0, ver
  `docs/29-FIRESTORE-RULES-DASHBOARD-PLANO-TESTE.md` no repositório do
  dashboard): `app/build.gradle.kts` só depende de `firebase-firestore`, não
  de `firebase-auth`; não há nenhuma chamada a `FirebaseAuth`,
  `signInWithCustomToken` ou `signInWithCredential` em todo o módulo `app`.
- **Hoje, toda requisição do app Android ao Firestore roda com
  `request.auth == null`.**
- Qualquer Firestore Rule que exija `isSignedIn()` (ou qualquer variação de
  `request.auth != null`) bloquearia essas requisições por completo.

## 2. Impacto

Se as Firestore Rules restritivas baseadas em `isSignedIn()` (o draft da
FASE 8g-0, `docs/firestore-rules-dashboard-draft.rules` no repo do
dashboard) fossem publicadas hoje no projeto `escalaici`:

- Android deixa de ler `members`;
- Android deixa de ler `teams`;
- Android deixa de ler `schedule_periods`;
- Android deixa de ler `schedule_assignments`;
- Android deixa de ler `oncall_periods`;
- Android deixa de ler `oncall_assignments`;
- Android deixa de criar/listar `shift_swap_requests` (solicitações de
  troca);
- o cache local/fallback offline (`ActiveScheduleGateway`) pode continuar
  funcionando com o último dado sincronizado, mas a sincronização com o
  Firebase quebra por completo, silenciosamente ou com erro de permissão
  dependendo da tela.

**Conclusão: não publicar Rules restritivas ainda.** Isso já era a
conclusão da FASE 8g-0 e permanece válida.

## 3. Estado do Dashboard

Para contraste, o dashboard web (repositório separado,
`coordinator-dashboard-functional-v4-dragdrop-main`) já resolveu o lado dele
dessa equação:

- Dashboard já autentica via Firebase Auth com provedor Microsoft/Entra ID
  (`signInWithMicrosoft`, FASE 8f).
- Dashboard usa `getDashboardAccessForEmail` para decidir acesso, lendo
  `system_admins`/`teams`/`members` diretamente do Firestore com
  `request.auth` preenchido (FASE 8f-1, testado em produção).
- `system_admins/lvergani@ici.tec.br` (formato compatível com Firestore
  Rules — `{emailExato}` como ID do documento) foi criado e validado em
  produção (FASE 8g-0.1/8g-0.2).
- Dashboard está, portanto, **pronto** para operar sob Firestore Rules reais
  baseadas em `request.auth`.
- **O único lado que ainda bloqueia a publicação das Rules é o Android.**

## 4. Opções técnicas

As opções B e C abaixo **correspondem, em ordem invertida de letra, às
Opções A e B já analisadas em profundidade na spec 23**
(`docs/spec/23-FIREBASE-AUTH-MSAL-VIABILIDADE.md`). Este documento resume o
essencial; a spec 23 tem o detalhamento técnico completo (fluxo de
`OAuthProvider.newBuilder("microsoft.com")`, `createCustomToken`,
comparativo linha a linha) e **não foi refeita aqui** — só referenciada.

### Opção A — Manter Android sem Firebase Auth por enquanto

**Descrição:** não muda o Android agora; Firestore Rules restritivas ficam
pausadas; continua funcionando como está (equivalente à "Opção D" da spec
23: client-side, sem `request.auth`).

**Vantagens:** menor risco imediato; não quebra o app 1.20.1 em produção;
permite avançar dashboard, importação e publicação sem depender do Android.

**Desvantagens:** segurança real do Firestore fica limitada (qualquer
cliente com as credenciais do projeto Firebase ainda lê/escreve livremente,
como já registrado na spec 22, seção 3); as Rules do dashboard continuam
sendo só um modelo-alvo, não aplicável; o banco precisa continuar
permissivo especificamente por causa do Android.

**Indicação:** curto prazo, se o foco for terminar o dashboard e o fluxo
funcional de importação/publicação.

### Opção B — Android também fazer login no Firebase Auth Microsoft

**Descrição:** além do MSAL atual, o app Android cria uma sessão paralela
no Firebase Auth usando o provedor OAuth Microsoft nativo do Firebase
(`OAuthProvider.newBuilder("microsoft.com")`, fluxo via Custom Chrome Tab).
Depois disso, o Firestore passa a enxergar `request.auth` nas requisições
do app. **Esta opção corresponde à "Opção A" da spec 23.**

**Vantagens:** permite Firestore Rules reais; alinha o modelo de
autenticação do Android com o que o dashboard já usa; não exige backend
próprio (o fluxo de authorization code + PKCE do provedor Firebase é
cliente público, sem client secret no app).

**Desvantagens (detalhadas na spec 23, seção 3):**
- é um **segundo fluxo de login Microsoft em paralelo** ao MSAL — não
  substitui automaticamente o MSAL, e ter dois fluxos de
  consentimento/login Microsoft na mesma tela é ruim de experiência e de
  manutenção;
- para não duplicar o login, seria necessário **reescrever** a camada que
  hoje depende dos tokens do MSAL para OneDrive/Graph
  (`MicrosoftGraphClient`, `OneDriveScaleRepository`,
  `AdminOneDriveRepository`) para usar o token do novo provedor — não é uma
  troca simples de biblioteca, é reescrever o fluxo de auth ADM inteiro;
- exige configuração paralela no Entra ID (redirect URI diferente da que o
  MSAL já usa) e no Firebase Console;
- risco real de quebrar o fluxo ADM de OneDrive/Graph, que já está em
  produção e testado, se a reescrita não for cuidadosa;
- **a spec 23 (seção 8) recomenda explicitamente NÃO seguir por este
  caminho**, "a menos que haja prova concreta de que o fluxo OneDrive/Graph
  ADM continuaria funcionando sem reescrita", justamente por esse risco de
  regressão.

**Indicação:** caminho tecnicamente viável para alinhar Android e
dashboard, mas com custo de retrabalho e risco de regressão maiores do que
a Opção C — só faz sentido depois de uma POC isolada que prove que o fluxo
OneDrive/Graph sobrevive sem reescrita (ver seção 6).

### Opção C — Custom Token com backend

**Descrição:** o app continua usando o MSAL exatamente como hoje (login,
OneDrive, Graph — nada muda). O app envia o token Microsoft para um
backend/Cloud Function; o backend valida esse token contra as chaves
públicas do Entra ID do tenant; se válido, usa o Firebase Admin SDK para
emitir um **custom token** (`createCustomToken`); o app chama
`signInWithCustomToken(...)` no Firebase Auth. **Esta opção corresponde à
"Opção B" da spec 23.**

**Vantagens:** preserva 100% o login MSAL e o fluxo OneDrive/Graph atuais —
nada muda em `MicrosoftAuthManager` nem nas telas existentes; não coloca
segredo nenhum no app (a chave do Admin SDK fica só no backend); o backend
pode validar o domínio corporativo antes de emitir o token; é a base mais
natural para servir **dashboard e Android com o mesmo backend**.

**Desvantagens:** exige backend/Cloud Function rodando de fato (código novo
para manter, não é só configuração); Cloud Functions exigem o **plano
Blaze** (pay-as-you-go — o Spark não dá acesso a Cloud Functions); mais uma
peça de infraestrutura para manter no ar.

**Indicação:** melhor caminho arquiteturalmente (é o que a spec 23 já
recomendava como médio prazo, combinado com a Opção C dela — Cloud
Functions para ações sensíveis, ver observação abaixo), mas fora do
objetivo de manter tudo no plano gratuito **enquanto isso não for
necessário**.

### Opção D — Manter dashboard protegido, mas Android com regras abertas específicas

**Descrição:** Firestore Rules tentam permitir algumas leituras anônimas
(sem `request.auth`) especificamente para o que o Android precisa, e
restringir o resto (o que o dashboard usa) a `isSignedIn()`.

**Vantagens:** evita mexer no Android agora.

**Desvantagens:** difícil (na prática, impossível de forma segura) escopar
uma leitura anônima por `teamId` sem alguma forma de identidade — qualquer
regra "leitura anônima liberada para estas coleções" libera para **qualquer
cliente na internet com o `projectId`**, não só o app Android legítimo;
expõe dados de escala/plantão/troca de todos os times para leitura
irrestrita; não resolve escrita (criar `shift_swap_requests`, por exemplo,
precisaria ficar aberta também). Não recomendado para produção.

**Indicação:** evitar, salvo uma regra temporária **muito** limitada e
explicitamente aceita como risco (ex.: só leitura de `schedule_assignments`
com `active == true`, ainda assim sem conseguir restringir por `teamId` de
forma real) — não é o caminho recomendado por este documento.

## ⚠️ Divergência com a spec 23 — leitura necessária antes de decidir

A recomendação pedida para este documento (seção 5) propõe uma POC de
**Opção B** (Firebase Auth Microsoft direto) como caminho de médio prazo.
Isso é **diferente** da recomendação de médio prazo já registrada na spec
23 (seção 8), que recomenda **Cloud Functions para ações sensíveis** (a
"Opção C" *daquela* spec — publicar/desativar período, aprovar/recusar
troca — que **não tem correspondente direto** entre as opções A–D
enumeradas aqui, porque essa opção não exige resolver `request.auth` de
leitura, só protege escrita sensível) e recomenda **explicitamente não
seguir** pela Opção A dela (= Opção B daqui) sem antes provar, numa POC
isolada, que o fluxo OneDrive/Graph sobrevive.

As duas specs não estão de fato contraditórias no fundo — **ambas exigem
uma POC isolada antes de qualquer integração real** (é exatamente o que a
seção 6 abaixo propõe) — mas a spec 23 é mais cautelosa quanto ao
**resultado esperado** dessa POC: ela trata a Opção B/A como último recurso,
não como a aposta principal de médio prazo. Este documento regista a
recomendação pedida (seção 5) como a decisão vigente para as próximas
fases, mas deixa explícito que ela é **mais otimista** que a spec 23 quanto
ao risco de regressão no fluxo ADM de OneDrive/Graph — quem revisar este
documento depois deve ler a spec 23 completa antes de aprovar a FASE 7i-4
(POC), e a POC deve ser desenhada para responder exatamente à dúvida que a
spec 23 levanta: o fluxo Graph/OneDrive sobrevive sem reescrita, ou não?

## 5. Recomendação

**Curto prazo:** escolher a **Opção A** (manter Android sem Firebase Auth
por enquanto); não publicar Rules restritivas; continuar evoluindo o
dashboard até ter importação/publicação real funcionando; manter o draft
das Rules (`docs/firestore-rules-dashboard-draft.rules`, no repo do
dashboard) como modelo-alvo, não como algo pronto para aplicar.

**Médio prazo:** fazer uma **POC pequena da Opção B**, em branch separada,
totalmente isolada do fluxo principal — Firebase Auth Microsoft rodando ao
lado do MSAL, sem tocar em `MicrosoftAuthManager` nem nas telas existentes,
só para provar (ou refutar) se o fluxo convive com o OneDrive/Graph sem
reescrita. Se a POC confirmar que não convive bem (o risco que a spec 23
já sinaliza), a Opção C passa a ser o caminho de médio prazo em vez da B.

**Longo prazo:** avaliar a **Opção C** (custom token com backend) se for
necessário controle corporativo forte, ou se a POC da Opção B mostrar que
duplicar o login Microsoft é inviável na prática.

## 6. Plano seguro (fases)

- **FASE 7i-3** — este documento (decisão técnica). Só documentação.
- **FASE 7i-4** — POC isolada de Firebase Auth Android Microsoft (Opção B),
  em branch/módulo separado, **sem** integrar ao app principal. Objetivo
  específico: responder se o fluxo OneDrive/Graph do MSAL sobrevive sem
  reescrita quando um segundo provedor de login Microsoft (Firebase Auth)
  também está ativo no mesmo app.
- **FASE 7i-5** — se a POC funcionar bem (sem quebrar OneDrive/Graph),
  conectar o Firebase Auth ao fluxo de login existente com cuidado,
  garantindo que `UserSession`/`UserSessionStorage` continuem funcionando
  exatamente como hoje para o resto do app.
- **FASE 7i-6** — testar o Android lendo/escrevendo Firestore com
  `request.auth != null` de fato, contra um projeto de teste (nunca contra
  `escalaici` de produção nesta fase).
- **FASE 8g-1** — ajustar as Firestore Rules do dashboard
  (`docs/firestore-rules-dashboard-draft.rules`) com base no Android já
  autenticado (remover as ressalvas do Achado crítico #1 da FASE 8g-0).
- **FASE 8g-2** — testar as Rules ajustadas no Firestore Emulator, cobrindo
  os cenários do dashboard **e** do Android autenticado juntos.
- **FASE 8g-3** — deploy controlado das Rules reais, com backup do
  `firestore.rules` anterior e plano de rollback definido, seguindo também
  o checklist de segurança já existente na spec 22, seção 7.

Se a POC da FASE 7i-4 mostrar que a Opção B não é viável sem reescrever
OneDrive/Graph, a FASE 7i-5 muda de escopo para "POC da Opção C" em vez de
"conectar Opção B", e o restante do plano (7i-6 em diante) segue igual,
só trocando a origem do `request.auth`.

## 7. Riscos

- Duplicidade MSAL × Firebase Auth: dois fluxos de login Microsoft
  coexistindo no mesmo app, com dois caches de token e dois consentimentos.
- Login duplo do ponto de vista do usuário (entrar duas vezes com a mesma
  conta Microsoft, para dois "apps" possivelmente distintos no Entra ID).
- Sessão expirada de um lado e ativa do outro (ex.: token Firebase expira,
  MSAL continua válido, ou vice-versa) — pode gerar estados inconsistentes
  difíceis de depurar.
- Configuração de tenant Entra ID: se o App Registration usado pelo
  provedor Firebase for single-tenant (como já foi visto no próprio
  dashboard, FASE 8f-1 — erro `AADSTS50194`), precisa do Tenant ID
  explícito, não do endpoint `/common`.
- Redirect URI incorreta entre Firebase e Entra ID (mesmo tipo de erro
  `auth/configuration-not-found` já visto no dashboard).
- Provedor Microsoft mal configurado no Firebase Console (client secret
  trocado por secret ID — erro já visto e documentado no dashboard,
  `AADSTS7000215`, ver `docs/28-DASHBOARD-AUTH-SEM-CLOUD-FUNCTIONS.md` no
  repo do dashboard).
- Regressão no fluxo OneDrive/Graph ADM (`MicrosoftGraphClient`,
  `OneDriveScaleRepository`, `AdminOneDriveRepository`) se a Opção B for
  integrada sem isolar bem os dois provedores — risco já sinalizado na
  spec 23 como o maior motivo para não escolher essa opção sem prova
  prévia.
- Rules publicadas cedo demais (antes do Android ter `request.auth` de
  verdade) — bloquearia 100% da sincronização Firebase do app, como
  detalhado na seção 2.

## 8. Decisão temporária

- Firestore Rules restritivas ficam **pausadas** — não publicar.
- Android 1.20.1 continua como está, sem nenhuma alteração de auth.
- Dashboard continua evoluindo normalmente (já está pronto do lado dele).
- KMP Lab continua pausado (fora do escopo desta decisão).
- Nenhum deploy de Firestore Rules até o Android ter `request.auth`
  funcional e validado — seja pela Opção B, seja pela Opção C.

## Regras desta tarefa

- somente documentação — nenhum código, Gradle, Firestore Rule ou
  configuração do Firebase Console foi criada ou alterada;
- não mudar versão, não gerar APK, não rodar build;
- não mexer no dashboard nem no KMP Lab (repositórios separados, só
  referenciados aqui para contexto).

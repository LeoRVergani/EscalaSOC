# Viabilidade: MSAL → Firebase Auth

> Este documento é **spec-only**, de estudo técnico. Nenhuma fase aqui descrita autoriza alterar código, Firestore rules, Firebase Console ou criar Cloud Functions. É a continuação da spec 22 (`docs/spec/22-FIREBASE-SEGURANCA-RULES-E-AUTH.md`), aprofundando a Opção B ali levantada.
>
> **Nota de atualização (FASE 7K-3C, `CHECKPOINT-FASE-7K-3C-FIREBASE-MICROSOFT-AUTH.md`)**:
> a análise técnica das Opções A-D abaixo continua válida e não está
> desatualizada. O que foi conscientemente divergido, com decisão humana
> explícita registrada no checkpoint citado, foi a recomendação de
> **processo** da seção 9 (fazer uma POC isolada em branch/módulo separado
> antes de integrar a Opção A/Firebase Auth Microsoft ao app principal): a
> FASE 7K-3C integrou o provedor Microsoft do Firebase Auth direto em
> `LoginScreen`, sem essa POC isolada prévia. A justificativa registrada é
> que o risco central que esta spec aponta (precisar reescrever
> `MicrosoftGraphClient`/`OneDriveScaleRepository`/`AdminOneDriveRepository`)
> não se aplica ao escopo real da FASE 7K-3C, que usa o novo login só para
> identidade (`usuarios/{login}`), nunca para token de Graph/OneDrive — o
> MSAL permanece o único responsável por Graph/OneDrive, intocado. O plano
> de fases desta seção 9 (7i-2 a 7i-7) não é mais o plano vigente; a
> sequência real seguida foi a das FASES 7k-3a/7k-3b/7k-3c.

## 1. Estado atual

- O app usa **MSAL** (`MicrosoftAuthManager`) para três finalidades: identidade do usuário comum (`identitySignIn()`/`DefaultScopes`), fluxo ADM de OneDrive/Graph (`adminSignIn()`/`AdminScopes`), e leitura de arquivos da escala oficial via Microsoft Graph.
- O app **não está autenticado no Firebase Auth** hoje. O SDK do Firestore é usado direto, sem `FirebaseAuth.currentUser`, e (pelo que a spec 14 já registrava) sem sequer um login anônimo confirmado em produção.
- O Firestore recebe leitura/escrita **direta do app cliente** para todas as coleções listadas na spec 22 (`teams`, `members`, `work_patterns`, `shift_definitions`, `schedule_periods`, `schedule_assignments`, `oncall_periods`, `oncall_assignments`, `source_files`, `import_jobs`, `shift_swap_requests`).
- **Firestore Rules finais ainda não existem.** Sem `request.auth`, regras que dependam de identidade não têm como funcionar hoje — é por isso que esta spec existe antes da 7i-3 (rules em ambiente de teste).
- Os papéis (usuário comum, aprovador, ADM) são controlados hoje só pelo app e por dados no próprio Firestore (`AdminConfig.ALLOWED_ADMIN_EMAILS`, `TeamConfig.approverEmails`/`adminEmails`), sem nenhuma validação server-side — exatamente o risco já documentado na spec 22, seção 3.

## 2. Objetivo desejado

Estado futuro ideal:

- o usuário continua entrando com a conta corporativa Microsoft (não muda a experiência de login);
- o app **também** fica autenticado no Firebase Auth, para que o Firestore veja um `request.auth` real;
- as Firestore Rules passam a poder usar `request.auth.uid`/`request.auth.token` para checar identidade;
- permissões podem ser aplicadas por e-mail, `teamId`, papel — via custom claims ou lookup seguro (ex.: a regra consulta o documento `teams/{teamId}` para ver se `request.auth.token.email` está em `approverEmails`);
- ações mais sensíveis (publicar escala/plantão, aprovar troca, editar times/membros) podem migrar para Cloud Functions, que validam o papel antes de escrever.

## 3. Opção A — Firebase Auth com provedor Microsoft direto

O Firebase Auth tem um provedor OAuth genérico para Microsoft (`OAuthProvider.newBuilder("microsoft.com")`), documentado em [Authenticate Using Microsoft on Android | Firebase](https://firebase.google.com/docs/auth/android/microsoft-oauth). No Android, o fluxo abre uma Custom Chrome Tab para o login Microsoft e, ao voltar, entrega ao app um `AuthResult` do Firebase com `request.auth` já preenchido — inclusive dá para extrair o `OAuthCredential.getAccessToken()` Microsoft de dentro desse resultado, se escopos adicionais forem pedidos via `addScopes(...)`.

**Isso substitui o MSAL?** Não seria automático — é um provedor de login **paralelo**, com fluxo de UI próprio (Custom Chrome Tab, não o SDK MSAL), configurado como um app registration separado (ou o mesmo, mas apontado de forma diferente) no Entra ID. Substituir o MSAL por esse provedor exigiria refazer todo o fluxo de login (`identitySignIn`, `adminSignIn`) e, principalmente, resolver o problema abaixo.

**Isso convive com o MSAL?** Tecnicamente sim — nada impede o app de ter dois provedores de login Microsoft distintos rodando em paralelo — mas isso significa **dois fluxos de consentimento/login Microsoft diferentes na mesma tela**, o que é ruim de experiência (o usuário loga duas vezes, para dois "apps" Microsoft possivelmente diferentes) e ruim de manutenção (duas bibliotecas de auth Microsoft no mesmo projeto).

**Isso permite continuar baixando arquivo via Graph/OneDrive?** Só se os escopos certos (`Files.Read.All`, `Sites.Read.All`, etc.) forem solicitados via `addScopes(...)` no provedor Firebase, e mesmo assim o token resultante vem de um fluxo de consentimento e cache de token **diferentes** do MSAL — ou seja, na prática seria preciso reescrever `MicrosoftGraphClient`/`OneDriveScaleRepository`/`AdminOneDriveRepository` para usar esse token novo em vez do token do `MicrosoftAuthManager` atual. Não é uma troca simples de biblioteca; é reescrever o fluxo de auth inteiro do app.

**Precisa de app registration separado?** Não necessariamente um registro novo, mas precisa configurar esse provedor no Firebase Console com um Client ID/Tenant ID do Entra ID, e o fluxo de redirect/callback do Firebase Auth é diferente do que o MSAL já usa hoje (`auth_config_single_account.xml`, redirect URI do MSAL) — são configurações paralelas, não a mesma.

**Precisa de client secret? Se sim, não pode ficar no app.** O fluxo padrão do Firebase Auth Microsoft provider no Android **não exige client secret no app** (é um fluxo de authorization code com PKCE via Custom Chrome Tab, fluxo de cliente público) — nesse ponto específico é seguro. O risco de client secret aparece nas Opções B/C (custom token, OBO), não aqui.

**Conclusão da Opção A**: tecnicamente viável, mas cara em retrabalho (duplica login, exige reescrever a camada Graph/OneDrive) e não resolve por si só a necessidade de validar `teamId`/papel — ainda seria preciso custom claims ou lookup nas regras.

## 4. Opção B — MSAL atual + backend que gera Firebase custom token

Fluxo: o app continua usando o MSAL exatamente como hoje (login, OneDrive, Graph — nada muda). O app envia o token Microsoft (id_token ou access_token) para um backend/Cloud Function; o backend valida esse token (assinatura, `iss`, `aud`, `tid`, expiração — contra as chaves públicas do Entra ID do tenant); se válido, o backend usa o **Firebase Admin SDK** para gerar um **custom token** (`createCustomToken(uid, claims)`); o app recebe esse custom token e chama `signInWithCustomToken(...)` no Firebase Auth; a partir daí, `request.auth` existe e pode carregar `claims` (ex.: `teamId`, `role`) definidos pelo próprio backend a partir do e-mail validado.

Confirmado pela documentação oficial ([Create Custom Tokens | Firebase Authentication](https://firebase.google.com/docs/auth/admin/create-custom-tokens)): `createCustomToken` **exige a chave privada de uma conta de serviço do Google** (arquivo de credencial do Admin SDK, ou uma conta de serviço com a role `roles/iam.serviceAccountTokenCreator` rodando num ambiente gerenciado pelo Google) — **isso nunca pode rodar no app Android**, só em backend confiável (Cloud Function, ou outro servidor sob nosso controle). O token gerado expira em 1 hora, mas o `signInWithCustomToken` mantém a sessão Firebase renovável no cliente depois disso.

**Vantagens**: preserva 100% o login MSAL e o fluxo OneDrive/Graph atuais (nada muda para o usuário nem para o código de `MicrosoftAuthManager`); não coloca segredo no app (a chave do Admin SDK fica só no backend); o backend pode validar o domínio corporativo (`@ici.tec.br`) antes de emitir o custom token; é a base mais natural para um dashboard futuro (o mesmo backend pode servir o dashboard web).

**Desvantagens**: exige backend/Cloud Function rodando (não é "só configuração", é código novo para manter); Cloud Functions no Firebase exigem o **plano Blaze** (pay-as-you-go — confirmado em [Firebase Pricing Plans](https://firebase.google.com/docs/projects/billing/firebase-pricing-plans), que lista "Access to Cloud Functions" como benefício exclusivo do Blaze; há cota gratuita mensal antes de cobrança, mas o plano em si precisa deixar de ser Spark); aumenta a superfície de manutenção (mais um serviço para ficar de pé).

## 5. Opção C — Manter MSAL só no app, Cloud Functions para ações sensíveis

Fluxo: o app não busca autenticação forte no Firebase para *tudo* — continua como hoje para leitura. Só as ações sensíveis (publicar escala/plantão, desativar período, aprovar/recusar troca) passam a ser chamadas de uma Cloud Function em vez de escritas diretas no Firestore. A Function recebe o token Microsoft do usuário, valida (mesma validação de assinatura/claims da Opção B, sem precisar necessariamente emitir um custom token do Firebase), confere se o e-mail validado tem o papel necessário (consultando `teams`/`AdminConfig` equivalente no backend), e só então escreve no Firestore usando as credenciais de administrador do Admin SDK (que ignoram as Rules do cliente).

**Vantagens**: centraliza exatamente as ações que a spec 22 já apontou como mais sensíveis (publicar, aprovar); reduz o risco de um APK adulterado (ou alguém com acesso direto ao Firestore) publicar uma escala falsa, porque a escrita real só acontece dentro da Function, não fica exposta via Rules abertas; não exige resolver Firebase Auth completo antes de começar — só a validação do token Microsoft dentro da Function.

**Desvantagens**: ainda precisa de alguma validação de identidade no backend (a mesma lógica de validar `id_token`/`access_token` Microsoft da Opção B); leitura por `teamId` continua sem `request.auth` se nada mudar do lado de leitura — ou seja, esta opção resolve **escrita sensível**, não resolve sozinha o problema de "Rules de leitura por time" (que precisaria da Opção A ou B, ou de regras de leitura mais permissivas aceitando o risco documentado na spec 22).

## 6. Opção D — Continuar client-side temporariamente

Mesma conclusão já registrada na spec 22, seção 4: aceitável só para o momento atual de testes internos, com ADM supervisionando e revertendo manualmente se algo sair errado (como já foi feito nesta sessão, ao testar e desfazer a publicação de um período). Não é adequado como arquitetura final — nenhuma ação é necessária aqui além de continuar sabendo que isso é temporário.

## 7. Comparativo

| Critério | A — Firebase Auth Microsoft direto | B — MSAL + custom token via backend | C — MSAL + Cloud Function para ações sensíveis | D — Client-side (atual) |
|---|---|---|---|---|
| Segurança de leitura por identidade | Alta (`request.auth` nativo) | Alta (`request.auth` via custom token) | Baixa/média (leitura ainda sem `request.auth`, a não ser que combinada com B) | Nenhuma |
| Segurança de escrita sensível | Depende só de Rules (ainda arriscado sem custom claims bem desenhadas) | Alta, se combinada com Rules que checam claims | Alta (Function é a única porta de escrita sensível) | Nenhuma |
| Complexidade de implementação | Alta (novo fluxo de login paralelo) | Média/alta (backend novo + Rules novas) | Média (backend novo, mas leitura não muda) | Nenhuma (já é o estado atual) |
| Custo | Sem custo extra de plano | Exige Blaze (Cloud Function) | Exige Blaze (Cloud Function) | Sem custo extra |
| Impacto no app atual | Alto (duplica/substitui parte do MSAL) | Nenhum no login/Graph; só adiciona uma chamada de rede extra no boot | Nenhum no login/Graph; só troca escrita direta por chamada de Function nas telas ADM | Nenhum |
| Impacto no OneDrive/Graph ADM | Risco real de precisar reescrever `MicrosoftGraphClient`/`OneDriveScaleRepository` | Nenhum | Nenhum | Nenhum |
| Compatibilidade com dashboard futuro | Média (dashboard web precisaria do mesmo provedor Firebase Auth Microsoft) | Alta (mesmo backend serve app e dashboard) | Alta (mesmo backend serve app e dashboard) | Baixa (dashboard herdaria o mesmo problema de segurança) |
| Facilita Firestore Rules | Sim, diretamente | Sim, diretamente | Só para as coleções cobertas por Function; leitura continua sem `request.auth` | Não |
| Risco de quebrar fluxo atual | Alto | Baixo | Baixo | Nenhum (é o que já existe) |

## 8. Recomendação

Não é objetivo desta spec travar uma decisão definitiva, mas a leitura dos dados acima aponta um caminho:

- **Curto prazo (agora)**: manter o app como está (Opção D), exatamente como a spec 22 já recomendava — teste interno, ADM supervisionando.
- **Médio prazo**: Opção C — Cloud Functions para as ações mais sensíveis já identificadas (publicar/desativar período, aprovar/recusar troca), validando o token Microsoft na própria Function, sem precisar resolver Firebase Auth completo antes. Isso já elimina o maior risco concreto (publicação indevida) com o menor retrabalho.
- **Longo prazo**: se/quando for necessário que as Firestore Rules também protejam **leitura** por `teamId` de forma forte (não só escrita), evoluir a Opção C para incluir a emissão de custom token da Opção B — ou seja, B e C não são mutuamente exclusivas, B pode ser construída em cima do mesmo backend que já valida o token Microsoft para C.
- **Não considerar a Opção A** (substituir/duplicar com Firebase Auth Microsoft direto) a menos que haja prova concreta de que o fluxo OneDrive/Graph ADM continuaria funcionando sem reescrita — o risco de regressão no fluxo ADM (já testado e em produção) supera o benefício frente à Opção B, que entrega o mesmo resultado de `request.auth` sem tocar no MSAL.

## 9. Plano de fases sugerido

- **FASE 7i-2** — este documento (estudo de viabilidade). Só documentação.
- **FASE 7i-3** — protótipo isolado de custom token (Opção B) ou do provedor Firebase Auth Microsoft (Opção A), **fora do app principal** — um projeto/módulo de teste separado, sem tocar em `MicrosoftAuthManager` nem nas telas existentes, só para provar o fluxo ponta a ponta antes de decidir.
- **FASE 7i-4** — Cloud Function piloto para publicar/desativar período: o app passa a chamar a Function em vez de `SchedulePublishService` escrever direto no Firestore (a Function pode inclusive reaproveitar a mesma lógica hoje em `SchedulePublishService`, só movida para o backend).
- **FASE 7i-5** — Cloud Function piloto para aprovar/recusar troca (`shift_swap_requests`), mesma lógica, movendo a validação de aprovador para o backend.
- **FASE 7i-6** — Firestore Rules em ambiente de teste (Firebase Emulator Suite ou projeto separado), cobrindo tanto o que passou a ser protegido por Function quanto o que continua sendo lido/escrito direto.
- **FASE 7i-7** — aplicar em produção, com o checklist da spec 22 (seção 7) rodado antes e depois, e plano de rollback definido.

## 10. Regras desta tarefa

- somente documentação — nenhum código, Firestore rule, Cloud Function ou configuração do Firebase Console foi criada ou alterada;
- não alterar `MicrosoftAuthManager.kt` nem qualquer fluxo de login existente;
- não mudar `app/build.gradle.kts`, não mudar versão, não rodar build.

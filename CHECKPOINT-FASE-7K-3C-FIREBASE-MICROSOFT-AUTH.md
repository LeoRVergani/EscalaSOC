# CHECKPOINT — FASE 7K-3C: Firebase Authentication Microsoft/Entra ID + Acesso administrativo

Checkpoint de origem: branch `feature/escalasoc-firebase-atual`, commit
`b9ccf1f` ("feat: integra escala atual do Firebase no EscalaSOC"), working
tree limpo. Esta fase trabalhou em `feature/fase-7k3c-firebase-microsoft-auth`,
criada a partir desse commit.

## 1. Divergência documentada com as specs 23/30 (decisão registrada)

Estrutura exigida pela revisão 7K-3C-R1 — regra antiga, divergência,
motivo, veredito, fonte de verdade:

**Regra antiga** (`docs/spec/23-FIREBASE-AUTH-MSAL-VIABILIDADE.md` §8-9,
`docs/spec/30-ANDROID-FIREBASE-AUTH-DECISAO.md` §5-6): antes de integrar o
provedor Firebase Auth Microsoft (`OAuthProvider "microsoft.com"`, "Opção
A"/"Opção B" respectivamente) a qualquer tela real do app, fazer uma **POC
isolada em branch/módulo separado**, "sem tocar em `MicrosoftAuthManager`
nem nas telas existentes", com o objetivo específico de provar que o fluxo
OneDrive/Graph do MSAL sobrevive sem reescrita quando um segundo provedor
de login Microsoft também está ativo no mesmo app. A spec 23 (§8) chega a
recomendar explicitamente **não** seguir por esse caminho como aposta de
médio prazo, preferindo Cloud Functions (Opção C).

**Comportamento atual**: a FASE 7K-3C integrou o login Microsoft-via-Firebase
direto em `LoginScreen`, no app principal, sem POC isolada prévia.

**Por que divergiu** (motivos avaliados e confirmados pelo usuário antes de
codificar, não presumidos):
1. o risco central que as specs apontam — precisar reescrever
   `MicrosoftGraphClient`/`OneDriveScaleRepository`/`AdminOneDriveRepository`
   para usar o token do novo provedor — não se aplica ao escopo real desta
   fase: o login Firebase-Microsoft novo é usado **só** para identidade
   (resolver `usuarios/{login}`), nunca para obter token de Graph/OneDrive;
   o MSAL continua sendo o único responsável por Graph/OneDrive, 100%
   intocado (confirmado por `git diff --stat` — nenhum desses arquivos
   aparece);
2. o tenant Microsoft/Entra ainda não está configurado
   (`MICROSOFT_TENANT_PENDENTE`) — o botão novo fica estruturalmente pronto
   mas inerte (nunca abre um fluxo OAuth real), então não existe hoje
   nenhum cenário real de "dois popups Microsoft" ou duplo consentimento
   acontecendo de fato;
3. o contexto mudou desde que as specs foram escritas: o contrato Firestore
   (`usuarios/{login}`, Rules baseadas em `loginDoAuth()`) já está
   consolidado e validado contra o Firebase Emulator (fases 7k-3a/b),
   diferente do momento da spec 23/30, anterior até a existência de
   Firestore Rules reais.

**Veredito — spec obsoleta ou código incorreto?** Nenhum dos dois. A
**análise técnica** das specs 23/30 (comparativo de opções, riscos de duplo
login, necessidade de tenant específico, SHA/redirect URI) continua válida
e não está errada — nada nela foi contrariado por esta fase. O que ficou
para trás foi a **recomendação de processo** ("POC isolada antes de
integrar"), conscientemente divergida nesta fase porque as condições que
tornavam essa cautela necessária (risco de mexer em Graph/OneDrive; tenant
já configurado e sessão realmente concorrente) não se aplicam ao escopo
real executado.

**Fonte de verdade daqui em diante**: este checkpoint
(`CHECKPOINT-FASE-7K-3C-FIREBASE-MICROSOFT-AUTH.md`) é a referência vigente
sobre **como** o Firebase Auth Microsoft foi de fato integrado (direto no
app principal, escopo restrito a identidade, Graph/OneDrive nunca tocados).
As specs 23/30 continuam válidas como referência da **análise de opções e
riscos** — não foram apagadas, só marcadas com uma nota de atualização
apontando para cá — mas o **plano de fases** delas (specs 23 §9, 30 §6) não
é mais o plano seguido a partir daqui; a sequência real foi a das FASES
7k-3a/7k-3b/7k-3c.

Este registro cumpre a exigência de "PARE, documente e pergunte antes de
improvisar" citada no próprio prompt desta fase — a decisão foi perguntada
e confirmada, não presumida (ver também revisão 7K-3C-R1, que pediu esta
seção detalhada antes do commit).

## 2. Branch

`feature/fase-7k3c-firebase-microsoft-auth` (a partir de `b9ccf1f`).

## 3. Arquitetura implementada

```
Firebase Auth
    │
    ├── Microsoft (provider "microsoft.com", tenant Entra ID) ──┐
    │                                                           │
    └── Email/Password (Acesso administrativo) ─────────────────┤
                                                                 ▼
                                                          FirebaseUser
                                                                 │
                                                               email
                                                                 │
                                                                 ▼
                                                    EscalaIciLogin.normalize()
                                                                 │
                                                                 ▼
                                                UsuarioAutenticadoResolver
                                                        (usuarios/{login})
                                                                 │
                                                                 ▼
                                                     autorizarAcesso(...)
                                                     (perfil ADMIN_SISTEMA
                                                      só exigido no fluxo
                                                      administrativo)
                                                                 │
                                                                 ▼
                                                   EscalaIciAuthCoordinator
                                                     (EscalaIciAuthState)
                                                                 │
                                                                 ▼
                                              UserSession / UserSessionStorage
                                                                 │
                                                                 ▼
                                                    Hoje / Escala (inalterado)
```

Autenticação (`EscalaIciAuthManager`) e autorização (`autorizarAcesso`) são
funções/classes separadas — nenhuma decide a outra.

## 4. Microsoft Authentication

- **Provider**: `microsoft.com`, via `OAuthProvider.newBuilder("microsoft.com", auth)`
  e `FirebaseAuth.startActivityForSignInWithProvider(...)` (API oficial do
  Firebase Android SDK — sem WebView próprio, sem OAuth manual, sem Custom
  Token).
- **Tenant**: lido de `MicrosoftEntraConfig.tenantId`, sourced de
  `entra.properties` (gitignored, `entra.properties.example` documenta o
  formato). **Nunca `tenant = common`.**
- **Estado da configuração**: `MICROSOFT_TENANT_PENDENTE` — sem
  `entra.properties`, `tenantId` é `null` e `EscalaIciAuthCoordinator`
  entra em `ConfigurationMissing` antes de qualquer chamada ao Firebase.
- **O que depende de ação manual**: App Registration dedicado no Microsoft
  Entra Admin Center, Client ID/Secret configurados no Firebase Console,
  Redirect URI sincronizada entre os dois, SHA-1 do app cadastrado no
  projeto Firebase — passo a passo completo em `docs/FIREBASE-MICROSOFT-AUTH.md`.

### 4.1 `pendingAuthResult` e recriação da Activity (revisão 7K-3C-R1)

O fluxo Microsoft abre uma Custom Chrome Tab e coloca a Activity em
background — ela pode ser recriada (rotação, processo encerrado) antes do
redirect voltar. Tratamento implementado:

- `EscalaIciAuthManager.resumePendingMicrosoftSignIn()` consulta
  `FirebaseAuth.pendingAuthResult` **sem** abrir nenhuma UI; retorna `null`
  quando não há nada pendente (caso comum). Não guarda nenhuma referência de
  `Activity` de vida longa — a única `Activity` recebida é a passada por
  parâmetro no momento do toque no botão.
- `signInWithMicrosoft(activity)` sempre chama
  `resumePendingMicrosoftSignIn()` **primeiro**; só chama
  `startActivityForSignInWithProvider(...)` (abre um Custom Chrome Tab novo)
  quando não havia nada pendente — evita dois popups Microsoft concorrentes
  quando o usuário toca o botão de novo depois de a Activity ser recriada e
  o resultado já estar disponível.
- `LoginScreen` chama `authCoordinator.resumePendingMicrosoftSignIn()` uma
  vez em `LaunchedEffect(Unit)` ao entrar na tela — cobre o caso de o
  redirect ter voltado **enquanto** a Activity estava recriada, sem exigir
  um novo toque no botão.
- Um flag `microsoftSignInInFlight` (`rememberSaveable`, sobrevive à
  recriação da Activity via `SavedStateRegistry`) desabilita o botão
  enquanto um fluxo Microsoft pode estar em andamento — mitiga (não
  elimina com 100% de certeza, ver limitação abaixo) o cenário de dois
  popups sendo abertos por dois toques em Activities diferentes antes do
  primeiro `pendingAuthResult` ficar disponível.

**Limitação conhecida, documentada e não corrigida nesta revisão**: se o
usuário tocar o botão de novo **enquanto a primeira Custom Chrome Tab ainda
está aberta** (antes de qualquer redirect voltar), `microsoftSignInInFlight`
já deveria bloquear o segundo toque na mesma instância de Activity/Compose,
mas isso não foi validado contra um dispositivo/emulador real com o tenant
configurado (só compilação + testes unitários da lógica pura nesta fase).
Não foi feita nenhuma refatoração de lifecycle maior (ex.: mover a lógica
para a `Activity`/`ViewModel` com escopo de processo) — decisão deliberada
para não expandir o escopo desta revisão além do pedido.

## 5. Acesso administrativo

- Email/Password via `EscalaIciAuthManager.signIn()` (mesmo método já usado
  pelo botão de teste da fase anterior).
- **Autorização**: `autorizarAcesso(resolucao, exigirAdmin = true)` exige
  `usuario.perfil == UsuarioEscalaIci.PerfilAdminSistema` — qualquer outro
  perfil (`ANALISTA_SOC`, `GESTOR_EQUIPE`, nulo, etc.) é negado com
  `"Esta conta não possui permissão para acesso administrativo."` e a sessão
  Firebase é encerrada (`signOut()`) imediatamente.
- **Confirmado por teste** (`EscalaIciAuthorizationTest`): autenticar com
  sucesso via e-mail+senha **nunca** concede admin sozinho — o perfil é
  sempre conferido.
- Tela dedicada nova: `AdminAccessScreen.kt` (não é mais um `AlertDialog`
  genérico) — e-mail, senha com mostrar/ocultar, loading, erro, botão
  voltar.

## 6. `usuarios/{login}` — confirmado, sem uso de UID

`FirebaseUser.email → EscalaIciLogin.normalize() → usuarios/{login}`.
Nenhum código usa `FirebaseUser.uid` como chave de documento. A normalização
foi centralizada em `EscalaIciLogin.normalize()` (antes duplicada
inline em `EscalaIciScheduleGateway`) e é usada por
`UsuarioAutenticadoResolver`, que agora é o único ponto de resolução
`e-mail → usuario`, reaproveitado tanto pelo login Microsoft quanto pelo
acesso administrativo **e** pelo `EscalaIciScheduleGateway` (refatorado
nesta fase para delegar a ele, eliminando a duplicação que existia).

## 7. MSAL legado

**Intocado.** `MicrosoftAuthManager.kt`, `MicrosoftGraphClient.kt`,
`OneDriveScaleRepository`, `AdminOneDriveRepository` — nenhum desses
arquivos aparece no diff desta fase. O botão "Login" (MSAL,
`identitySignIn()`) continua exatamente como estava, na mesma tela, sem
nenhuma alteração de comportamento — ver decisão da seção 8 abaixo.

## 8. Decisão sobre o botão MSAL atual (registrada, confirmada pelo usuário)

O mockup da FASE 7K-3C mostra apenas "Entrar com Microsoft" +
"Acesso administrativo", sem o botão "Login" (MSAL) atual. Decisão
confirmada: **manter o botão MSAL "Login" visível e funcional**, já que é o
único caminho de login corporativo que realmente funciona hoje (o
Microsoft-via-Firebase está com tenant pendente). Os dois botões novos
aparecem adicionalmente, abaixo do "Login" existente, com um separador
"ou". Nada foi removido da tela; apenas adicionado.

## 9. UI/UX

- `LoginScreen.kt`: mantém "Login" (MSAL) inalterado; adiciona "Entrar com
  Microsoft" (chama `EscalaIciAuthCoordinator.signInWithMicrosoft`, mostra
  loading e mensagem de configuração ausente) e "Acesso administrativo"
  (abre `AdminAccessScreen`); o botão de debug "Firebase ICI (teste)" e
  "Modo Demo" foram movidos para um rótulo "Opções de desenvolvimento"
  (ainda `BuildConfig.DEBUG`-only, comportamento inalterado).
- `AdminAccessScreen.kt`: tela nova, cabeçalho com voltar, campos e-mail
  (teclado tipo e-mail) e senha (mostrar/ocultar), loading, erro inline,
  botão bloqueado durante envio.
- Estados modelados em `EscalaIciAuthState` (sealed class) — evita
  combinações impossíveis de booleans soltos.

## 10. Segurança

- Nenhum Client Secret em nenhum arquivo do repositório (`entra.properties`
  só guarda `tenantId`, que não é segredo).
- Nenhuma senha/token logado em nenhum arquivo novo (conferido por grep
  antes de finalizar).
- Autorização sempre decidida por `usuarios/{login}.perfil`, nunca por
  método de login ou por estado local (`SharedPreferences`/`DataStore`).
- Cancelamento do popup Microsoft tratado como `AuthenticationCancelled`,
  não como erro crítico (best-effort — não validável sem tenant real
  configurado; ver pendências).

## 11. Arquivos alterados/criados

Novos:
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/EscalaIciLogin.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/UsuarioAutenticadoResolver.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/EscalaIciAuthorization.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/EscalaIciAuthState.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/EscalaIciAuthCoordinator.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/MicrosoftEntraConfig.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/auth/AdminAccessScreen.kt`
- `entra.properties.example`
- `docs/FIREBASE-MICROSOFT-AUTH.md`
- Testes: `EscalaIciLoginTest.kt`, `UsuarioAutenticadoResolverTest.kt`,
  `EscalaIciAuthorizationTest.kt`, `MicrosoftEntraConfigTest.kt`

Modificados:
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/UsuarioEscalaIci.kt`
  (constante `PerfilAdminSistema`)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/EscalaIciAuthManager.kt`
  (`signInWithMicrosoft`, `resumePendingMicrosoftSignIn`, `isCancellation`)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/EscalaIciAuthCoordinator.kt`
  (revisão 7K-3C-R1: método `resumePendingMicrosoftSignIn`)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/escalaici/EscalaIciScheduleGateway.kt`
  (usa `UsuarioAutenticadoResolver` em vez de resolução inline)
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/auth/LoginScreen.kt`
  (revisão 7K-3C-R1: `LaunchedEffect(Unit)` para retomar login pendente,
  flag `microsoftSignInInFlight` com `rememberSaveable`)
- `app/build.gradle.kts` (leitura de `entra.properties`, `buildConfigField`)
- `.gitignore` (`/entra.properties`)
- `docs/spec/23-FIREBASE-AUTH-MSAL-VIABILIDADE.md` (nota de atualização,
  não altera a análise técnica original)
- `docs/spec/30-ANDROID-FIREBASE-AUTH-DECISAO.md` (idem)
- `docs/FIREBASE-MICROSOFT-AUTH.md` (revisão 7K-3C-R1: seção SHA-1, estado
  transitório dos três botões, limitação do cancelamento)

## 12. Testes

| Comando | Resultado |
|---|---|
| `./gradlew test` | ✅ (36 testes novos, todos passando) |
| `./gradlew assembleDebug` | ✅ |
| `./gradlew assembleRelease` | ✅ |
| `./gradlew validateSigningRelease` | ✅ |

## 13. Emulator

**NÃO EXECUTADO** nesta fase — não necessário (lógica nova coberta por
testes unitários puros; Emulator não simula o provedor OAuth Microsoft de
verdade de qualquer forma) e evitado propositalmente pela limitação de
memória da máquina, conforme instruído.

## 14. Staging

Não conectado. Falta, no mínimo: `entra.properties` real, App Registration
dedicado no Entra, provedor Microsoft habilitado no Firebase Console com
Client ID/Secret, contas de teste ADMIN_SISTEMA/não-admin criadas em
staging. Passo a passo em `docs/FIREBASE-MICROSOFT-AUTH.md`.

## 15. Produção

Não alterada.

## 16. Versão

`versionCode = 33`, `versionName = "1.20.4"` — inalterados.

## 17. APK

Nenhum APK preparado para distribuição.

## 18. version.json

Não alterado.

## 19. Pendências

- `MICROSOFT_TENANT_PENDENTE` — sem Tenant ID configurado.
- `STAGING_AUTH_VALIDACAO_PENDENTE` — fluxo Microsoft real não validável
  sem tenant configurado e sem projeto de staging conectado.
- `AUTH_PRODUCAO_PENDENTE` — permanece; refinamento acima não o resolve,
  apenas dá o próximo passo concreto (configurar tenant + validar staging).

## 20. Riscos

- Cancelamento do popup Microsoft (`isCancellation`) foi implementado
  best-effort a partir da documentação do Firebase (`ERROR_WEB_CONTEXT_CANCELED`)
  — não validado contra um fluxo Microsoft real (exige tenant configurado).
- `startActivityForSignInWithProvider` e `pendingAuthResult` não foram
  exercitados em dispositivo/emulador Android nesta fase (só compilação +
  testes unitários da lógica pura).
- Divergência com as specs 23/30 registrada na seção 1 — risco aceito e
  documentado, não risco novo introduzido silenciosamente.
- Dois botões de login Microsoft na mesma tela (MSAL "Login" + "Entrar com
  Microsoft") podem confundir um usuário real antes do tenant estar
  configurado — mitigado por o segundo mostrar claramente "ainda não
  configurado" em vez de tentar autenticar.

## 21. Funcionalidades preservadas

MSAL, Graph, OneDrive, Modo Demo, Hoje, Escala, Plantão, Trocas, parser/
importação XLS, Alertas, updater — todos intocados (confirmado por
`git diff --stat`, nenhum desses arquivos aparece na lista).

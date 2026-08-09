# Firebase Authentication — Microsoft/Entra ID + acesso administrativo

> Documento da FASE 7K-3C. Descreve exclusivamente **ações manuais** que o
> proprietário do projeto precisa realizar no Firebase Console e no
> Microsoft Entra Admin Center para o login "Entrar com Microsoft" (provedor
> `microsoft.com` do Firebase Auth) funcionar de verdade. **Nada aqui foi
> executado automaticamente** — o código já está pronto para consumir essa
> configuração assim que ela existir (`MicrosoftEntraConfig`,
> `entra.properties.example`), mas enquanto essas etapas não forem feitas o
> app trata o provedor como `MICROSOFT_TENANT_PENDENTE` e não tenta abrir o
> fluxo Microsoft.

## 0. ESTADO TRANSITÓRIO DA MIGRAÇÃO — três botões de login

A tela de login hoje mostra **três** métodos:

- **Login** (MSAL legado, `identitySignIn()`) — único caminho de login
  corporativo que funciona de verdade hoje;
- **Entrar com Microsoft** (Firebase, este documento) — inerte enquanto
  `MICROSOFT_TENANT_PENDENTE`;
- **Acesso administrativo** (Firebase e-mail+senha).

Isso é **intencional e transitório**, não o desenho final. O objetivo da
tela, quando o Firebase Microsoft Auth estiver validado em staging e as
dependências de Microsoft Graph/OneDrive tiverem sido avaliadas/migradas
(FASE futura, fora do escopo aqui), é:

```
[ Entrar com Microsoft ]

          ou

[ Acesso administrativo ]
```

sem o botão MSAL legado. **Não criar um quarto método de login.** O botão
MSAL legado permanece visível nesta fase porque é o único login corporativo
funcional — removê-lo antes do Firebase Microsoft Auth estar configurado e
validado deixaria o app sem nenhum login corporativo utilizável.

## 1. Por que um App Registration novo (não o do MSAL)

O MSAL (`MicrosoftAuthManager`, usado hoje para login legado + Microsoft
Graph/OneDrive) e o provedor Microsoft do Firebase Auth são dois sistemas de
autenticação **completamente separados**, com fluxos de OAuth/redirect
diferentes. A recomendação (seção 29 da FASE 7K-3C, também já registrada nas
specs 23/30) é **não reaproveitar cegamente** o App Registration do MSAL —
criar um App Registration dedicado, por exemplo:

```
Escala ICI - Firebase Authentication
```

Isso evita que uma configuração de redirect URI ou de escopos de um sistema
quebre o outro.

## 2. Microsoft Entra Admin Center

1. Acessar **Microsoft Entra Admin Center** → **App registrations** → **New
   registration**.
2. Nome: `Escala ICI - Firebase Authentication` (ou equivalente).
3. **Tenant**: usar o tenant corporativo específico — **nunca** deixar como
   multi-tenant "common" para o uso em produção (seção 7/8 da FASE 7K-3C).
   Anotar o **Tenant ID** (GUID).
4. **Redirect URI**: usar **exatamente** a URI que o Firebase Console exibir
   ao habilitar o provedor Microsoft (passo 3 abaixo) — não adivinhar. O
   formato típico é:
   ```
   https://<PROJETO>.firebaseapp.com/__/auth/handler
   ```
5. Gerar um **Client Secret** em **Certificates & secrets**. Copiar o valor
   imediatamente (não é exibido de novo depois).
6. Anotar o **Client ID** (Application ID) do App Registration.

**O Client Secret nunca deve ser colado em nenhum arquivo deste repositório,
nem em `entra.properties`, nem em nenhum lugar do Android.** Ele só existe
dentro da configuração do provedor Microsoft no Firebase Console (passo 3).

## 3. SHA-1 do app no Firebase Console

Provedores OAuth (Microsoft, Google, etc.) no Firebase Auth Android
precisam do **SHA certificate fingerprint** do app cadastrado no projeto
Firebase, senão o redirect de volta ao app falha:

```
Firebase Console
→ Project Settings
→ General
→ (seção "Your apps") → app Android br.com.leorvergani.escalasoc
→ SHA certificate fingerprints
→ Add fingerprint
```

Para descobrir o SHA-1/SHA-256 do keystore usado no build (debug ou o
keystore histórico de release, conforme `keystore.properties`):

```bash
./gradlew signingReport
```

Isso lista os fingerprints de todas as variantes configuradas
(`debug`/`release`) sem alterar keystore nem assinatura nenhuma — é só
leitura. **Não documentado aqui como valor real**: cada máquina/keystore
gera um SHA diferente; rodar o comando acima no ambiente que vai autenticar
contra staging e colar o SHA-1 correspondente na tela acima antes de testar
o login Microsoft de verdade.

## 4. Firebase Console — provedores de login

1. **Authentication** → **Sign-in method** → **Microsoft** → **Enable**.
2. Preencher:
   - **Client ID**: o do App Registration criado no passo 2.
   - **Client Secret**: `<MICROSOFT_CLIENT_SECRET>` (o valor gerado no passo
     2.5 — nunca documentar o valor real aqui).
3. Copiar a **Redirect URI** exibida nesta tela e usá-la **exatamente** como
   está no App Registration do Entra (passo 2.4) — uma URI incorreta produz
   o erro `auth/configuration-not-found` (já visto no dashboard, ver spec
   30, seção 7).
4. Também habilitar, na mesma tela **Sign-in method**:
   **Email/Password** → **Enable** — necessário para o fluxo de **Acesso
   administrativo** (e-mail+senha).

## 5. Configuração local no Android (não-secreta)

Depois que o Tenant ID existir:

```bash
cp entra.properties.example entra.properties
```

Editar `entra.properties`:

```properties
tenantId=<ENTRA_TENANT_ID>
```

Este arquivo é gitignored (`.gitignore` → `/entra.properties`) — nunca deve
ser commitado. O Tenant ID não é segredo, mas ainda assim fica fora do
controle de versão para manter uma fonte única e explícita por ambiente
(dev local vs. staging vs. produção podem usar tenants diferentes).

Sem este arquivo, `MicrosoftEntraConfig.tenantId` é `null` e o app nunca
tenta abrir o fluxo Microsoft — mostra "Login Microsoft (Firebase) ainda não
configurado neste ambiente" em vez de falhar de forma confusa.

## 6. Contas de teste do acesso administrativo

Criar manualmente, em **Authentication → Users** do projeto correto
(Emulator ou staging — nunca produção nesta fase):

- uma conta de teste com e-mail+senha cujo `usuarios/{login}` correspondente
  tenha `perfil: "ADMIN_SISTEMA"` (deve autenticar e obter acesso
  administrativo);
- pelo menos uma conta de teste com outro perfil (`ANALISTA_SOC` ou
  `GESTOR_EQUIPE`) para confirmar que o acesso administrativo é negado
  mesmo com login bem-sucedido.

## 7. O que NÃO fazer

- Não usar tenant `common` em produção.
- Não reaproveitar o App Registration do MSAL sem avaliação separada.
- Não colocar Client Secret no Android (BuildConfig, strings.xml, Kotlin,
  assets, `local.properties` commitado, ou qualquer arquivo versionado).
- Não habilitar o provedor Microsoft em produção antes de validar o fluxo
  completo em staging.
- Não pular a validação de que uma conta Microsoft **fora** do tenant
  corporativo é rejeitada — isso só é garantido depois do tenant específico
  estar configurado (nunca com `common`).

## 8. Pendências registradas

- `MICROSOFT_TENANT_PENDENTE` — sem Tenant ID configurado, o botão "Entrar
  com Microsoft" fica inerte (mostra mensagem de configuração ausente, não
  tenta autenticar).
- `STAGING_AUTH_VALIDACAO_PENDENTE` — o fluxo Microsoft real só pode ser
  validado depois desta configuração existir em staging; o Firebase Emulator
  não simula o provedor OAuth Microsoft de verdade.
- `AUTH_PRODUCAO_PENDENTE` — mesmo depois de validado em staging, ativar em
  produção é uma decisão humana separada (gate da seção 40 da FASE 7K-3C).

## 9. Limitação conhecida — detecção de cancelamento

`EscalaIciAuthManager.isCancellation()` reconhece cancelamento do popup
Microsoft pelos códigos de erro documentados do Firebase
(`ERROR_WEB_CONTEXT_CANCELED`/`ERROR_USER_CANCELLED`). Isso é **best-effort**:
não foi possível validar contra um fluxo Microsoft real (exige tenant
configurado + staging), então não há confirmação de que o Firebase Android
SDK atual sempre usa exatamente esses códigos em todo cenário de
cancelamento. Se, na validação em staging, um cancelamento aparecer como
`AuthenticationFailed` genérico em vez de `AuthenticationCancelled`, ajustar
`isCancellation()` com o código real observado — não é uma falha de
arquitetura, só um mapeamento de código de erro a refinar com dado real.

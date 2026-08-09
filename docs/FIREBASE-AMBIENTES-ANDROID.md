# Firebase Android — Ambientes (staging vs. produção histórica)

> Complementa `docs/FIREBASE-MICROSOFT-AUTH.md` (configuração do provedor
> Microsoft em si). Este documento é sobre **qual projeto Firebase** um
> build Android realmente usa — especificamente por que um APK `release`
> pode acidentalmente apontar para o projeto errado sem nenhum erro de
> compilação, só uma falha de login confusa em tempo de execução.

## O problema

`google-services.json` decide, no momento da compilação, para qual projeto
Firebase o app fala (Auth, Firestore, etc.). Este projeto tem dois arquivos:

```
app/src/debug/google-services.json   → só usado pelo build type `debug`
app/google-services.json             → fallback do módulo (usado por
                                        QUALQUER outro build type, incluindo
                                        `release`, que não tem override
                                        próprio de sourceSet)
```

**Os dois são gitignored e local-only** (`.gitignore` → `/app/google-services.json`,
`/app/src/debug/google-services.json`) — nunca aparecem em `git status`,
nunca são commitados, e o conteúdo (incluindo `project_id`) não deve ser
colado em documentação, checkpoint, commit ou qualquer lugar versionado.

## Desenvolvimento/teste atual (2026-08-09 em diante)

```
app/google-services.json        → escala-ici-staging
app/src/debug/google-services.json → escala-ici-staging
FIREBASE_USE_EMULATOR=false     → Firebase real de staging, não Emulator
```

Ou seja: **hoje, debug e release apontam para o mesmo projeto** —
`escala-ici-staging` — deliberadamente, enquanto esta fase de
desenvolvimento/teste durar. Isso é uma decisão explícita do usuário
(2026-08-09), não o padrão histórico do repositório.

## Produção histórica (ainda existe, não é o alvo dos testes atuais)

```
Projeto: escalaici
```

Esse projeto continua existindo (é o mesmo compartilhado com EscalaICI-KMP-Lab/
Escala-ICI para as coleções legadas do EscalaSOC), mas o provedor Microsoft
do Firebase Auth **nunca foi configurado nele** — só em `escala-ici-staging`.

## Por que isso importa — o incidente

Um APK `release` compilado com `app/google-services.json` apontando para
`escalaici` (produção histórica) **compila e abre normalmente** — o app
inicia sem nenhum erro visível. Só ao tocar **"Entrar com Microsoft"** é que
a falha aparece, como uma mensagem genérica:

```
Não foi possível autenticar. Tente novamente.
```

sem nenhuma pista de que a causa é "Firebase apontando para o projeto
errado" — porque, do ponto de vista do SDK, é uma falha de OAuth normal
(o provedor Microsoft simplesmente não existe configurado naquele projeto).
Isso já se repetiu mais de uma vez na mesma sessão de trabalho porque o
sintoma é indistinguível, na tela, de um problema real de credenciais
Microsoft/Azure — só o log sanitizado (`adb logcat -s EscalaIciAuth:W`,
ver `EscalaIciAuthCoordinator.logAuthFailure()`) ou a inspeção do
`google-services.json` efetivo revelam a diferença.

## Regra — antes de gerar qualquer APK release para teste

Rodar o guard antes do build (ele falha alto e explica o que fazer se o
alvo estiver errado):

```bash
./scripts/verify-firebase-target.sh
# ou, para gerar o APK direto já com o guard embutido:
./scripts/build-release-staging.sh
```

Por padrão os dois scripts esperam `EXPECTED_FIREBASE_PROJECT=escala-ici-staging`
(a fase atual). Isso é configurável via variável de ambiente — não é uma
decisão hard-coded permanente:

```bash
EXPECTED_FIREBASE_PROJECT=escalaici ./scripts/verify-firebase-target.sh
```

## Produção futura (`RELEASE_FIREBASE_MIGRACAO_PENDENTE`)

Este documento **não** resolve produção. Antes de qualquer release oficial
real (não teste), será necessário, como decisão humana separada:

- decidir/confirmar qual é o projeto Firebase de produção definitivo
  (`escalaici` ou um novo projeto dedicado);
- configurar Microsoft Auth de produção nesse projeto (App Registration,
  Client Secret, SHA-1 do keystore de release real — ver
  `docs/FIREBASE-MICROSOFT-AUTH.md`);
- trocar `app/google-services.json` local para o arquivo do projeto de
  produção **antes** de rodar `./gradlew assembleRelease` para distribuição
  real (`scripts/build-release-staging.sh` é só para teste — nunca usar
  para gerar o APK que será publicado);
- decidir FCM, `versionCode`/`versionName` de lançamento e o fluxo de
  publicação (`docs/spec/09-RELEASE-E-VERSIONAMENTO.md`).

Nada disso é resolvido aqui — só documentado como pendência explícita para
não ser esquecido quando esse momento chegar.

## O que NUNCA fazer

- Nunca commitar `app/google-services.json` ou `app/src/debug/google-services.json`
  (`.gitignore` já cobre isso — não remover a entrada, não usar `git add -f`).
- Nunca colar `project_id`, API key, App ID ou qualquer trecho do
  `google-services.json` em commit, PR, issue ou documento versionado —
  exceto o nome do projeto (`escala-ici-staging`/`escalaici`), que não é
  segredo e é usado neste documento só para diferenciar os dois ambientes.
- Nunca gerar um APK release para distribuição real sem antes confirmar
  explicitamente qual `google-services.json` está ativo.

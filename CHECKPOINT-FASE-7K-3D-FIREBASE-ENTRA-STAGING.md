# CHECKPOINT — FASE 7K-3D — Firebase Staging real + Microsoft Entra ID

Criado retroativamente na revisão 7K-3E-R1 (2026-08-09), consolidando o
histórico já concluído e validado nesta mesma conversa, para que o
histórico do projeto não dependa da conversa em si.

Branch: `feature/fase-7k3d-firebase-entra-staging` (criada a partir de
`dc22f16`, commit da FASE 7K-3C).

## 1. Objetivo da fase

Configurar e validar, ponta a ponta, login corporativo real via Microsoft
Entra ID → Firebase Authentication → Firestore real (staging), substituindo
o `AUTH_PRODUCAO_PENDENTE` por um ambiente de staging totalmente funcional
para testes — sem tocar produção.

## 2. Projeto Firebase

```
Projeto:    escala-ici-staging
project_number: 270279596773
Android:    br.com.leorvergani.escalasoc (google-services.json em app/src/debug/, gitignored)
```

Identificado por auditoria (não criado por engano) — o Firebase CLI usado
nesta máquina está autenticado numa conta que não enxerga
`escala-ici-staging` diretamente; a existência e os dados do projeto foram
confirmados pelo usuário via Console (App Android "Escala SOC (staging)" e
Web "Escala ICI PWA Staging" já registrados).

## 3. Microsoft Entra ID

```
Provider Firebase: microsoft.com
App Registration:  reaproveitada (já existente, "Escala ICI")
Tenant ID:          em entra.properties (gitignored) — NUNCA "common"
Client Secret:      configurado manualmente no Firebase Console — NUNCA no
                    código, no Git ou registrado nesta conversa
```

## 4. Contrato de identidade (inalterado desde a auditoria original)

```
FirebaseUser.email
→ login = email.trim().lowercase().substringBefore("@")
→ usuarios/{login}
→ equipeId
→ tiposTurno (da equipe)
→ turnosMes PUBLICADA (da equipe/competência vigente)
→ Hoje / Escala
```

`usuarios/{login}` — nunca `usuarios/{uid}` (contrato confirmado contra
`Escala-ICI/main`, ver `CHECKPOINT-PRE-MIGRACAO-ESCALASOC-FIREBASE-ATUAL.md`).

## 5. Configuração local (arquivos gitignored, nunca commitados)

- `entra.properties` — `tenantId=<Directory (tenant) ID real>`.
- `firebase-env.properties` — `FIREBASE_USE_EMULATOR=false` (staging real;
  `true` é o default quando o arquivo não existe — nenhum dev precisa criar
  o arquivo para usar o Emulator).
- `app/src/debug/google-services.json` — baixado do Console do projeto
  `escala-ici-staging`.

Templates versionados (sem segredo): `entra.properties.example`,
`firebase-env.properties.example`.

`BuildConfig.FIREBASE_USE_EMULATOR` e `BuildConfig.MICROSOFT_ENTRA_TENANT_ID`
lidos desses arquivos em `app/build.gradle.kts`, decoupled de
`BuildConfig.DEBUG` — a mesma build debug pode apontar para Emulator ou
staging real conforme o arquivo local, sem novo build type/flavor (decisão
explícita da fase: nada de build type dedicado).

## 6. Login real validado (checklist ponta a ponta)

```
MICROSOFT_UI_OPENED       ✅
ENTRA_LOGIN_SUCCESS       ✅
FIREBASE_AUTH_SUCCESS     ✅
FIREBASE_EMAIL_OK         ✅
LOGIN_NORMALIZED          ✅
USUARIO_FIRESTORE_FOUND   ✅
USUARIO_ACTIVE            ✅
EQUIPE_RESOLVED           ✅
TIPOS_TURNO_LOADED        ✅
TURNOS_MES_LOADED         ✅
HOJE_RENDERED             ✅
ESCALA_RENDERED           ✅
```

Validado com usuário real (Leonardo Vergani / `lvergani`), dados reais de
`escala-ici-staging`: Hoje mostrando turno M 07:00–13:00 de segunda-feira,
Escala mostrando o calendário completo do período operacional (26/07 a
25/08/2026). Log confirmando sessão real:
`FirebaseAuth: Notifying id token listeners about user (...)`.

Erro real encontrado e corrigido no meio do processo:
`AADSTS7000215: Invalid client secret provided` — causa raiz: Secret ID
informado no Firebase Console em vez do Secret Value. Diagnosticado só pela
mensagem de erro sanitizada (nunca o segredo em si) depois de adicionar
logging de diagnóstico em `EscalaIciAuthCoordinator.logAuthFailure()`
(classe da exceção + `errorCode` + mensagem, nunca token/senha/segredo).
Corrigido manualmente pelo usuário no Console; segundo teste confirmou
sucesso total.

## 7. Observação não bloqueante

O card de Hoje/Escala mostrava "Equipe não localizada na escala" mesmo com
login bem-sucedido — investigado e corrigido na **FASE 7K-3E** (migração de
"Quem trabalha nesse dia" para o Firebase atual). Não fazia parte do escopo
funcional desta fase (autenticação), só foi observado durante a validação.

## 8. Arquivos desta fase

`.gitignore`, `app/build.gradle.kts`,
`data/escalaici/EscalaIciAuthCoordinator.kt` (logging de diagnóstico),
`data/escalaici/EscalaIciFirebaseConfig.kt` (`FIREBASE_USE_EMULATOR`),
`test/.../MicrosoftEntraConfigTest.kt` (reescrito para testar a lógica de
mapeamento em vez de assumir tenant nulo), `firebase-env.properties.example`
(novo, template).

## 9. Segurança

Confirmado por auditoria de `.gitignore` e `git status`: `entra.properties`,
`firebase-env.properties` e `app/src/debug/google-services.json` nunca
entraram no Git. Nenhum Client Secret, senha ou token foi registrado em
código, commit, checkpoint ou nesta conversa.

## 10. Pendências desta fase (não bloqueiam a 7K-3E)

- Testes adicionais previstos no prompt mestre original (cancelamento de
  login Microsoft em andamento, logout/relogin, restauração de sessão após
  restart do app, conta fora do tenant configurado, acesso administrativo
  negativo, MSAL legado ainda funcionando) — listados no prompt da fase mas
  não executados nesta sessão; ficam como validação manual futura.
- `AUTH_PRODUCAO_PENDENTE` continua em aberto — este checkpoint cobre
  staging, não produção.

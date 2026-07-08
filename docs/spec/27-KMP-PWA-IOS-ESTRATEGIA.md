# 27 — Estrategia KMP/PWA/iOS para o Escala ICI

**Fase:** 9a — Spec tecnica KMP/PWA/iOS com baixo risco
**Status:** Documentacao apenas. Nenhum codigo, Gradle, Firebase, MSAL, parser XLS, versao ou estrutura de pastas foi alterado nesta fase.

---

## 1. Contexto do app atual

O Escala ICI hoje e um app Android nativo em Kotlin com Jetpack Compose.

Funcionalidades atuais relevantes para uma futura estrategia multiplataforma:

- login Microsoft via MSAL;
- LoginGate obrigatorio antes do uso do app;
- identidade travada pelo usuario logado;
- Firebase como fonte estruturada de escala, membros, times e plantao;
- escala por time, com leitura por `teamId`/`member`;
- sync global pos-login;
- cache local da escala Firebase para abrir rapido e resistir a falhas de rede;
- importacao XLS;
- publicacao Firebase;
- plantao por `teamId`;
- alertas;
- troca de escala;
- dashboard web separado em React/Vite;
- atualizacao Android fora da Play Store via APK/Dropbox.

O app Android atual deve continuar sendo a base funcional. Esta spec nao autoriza reescrita, migracao de codigo, mudanca de build, criacao de modulo KMP ou alteracao de comportamento.

## 2. Objetivo multiplataforma

O objetivo futuro e evoluir o produto para:

- manter o Android atual funcionando;
- criar uma experiencia Web/PWA para uso antes das lojas;
- criar iOS em fase posterior;
- reaproveitar o maximo possivel de logica em Kotlin;
- evitar reescrever regra de negocio em multiplas linguagens;
- evitar reescrita total do app funcional.

Kotlin Multiplatform nao deve ser tratado como "big bang rewrite". A migracao recomendada e gradual: primeiro documentar, depois fazer laboratorio isolado, depois extrair modelos e regras puras, e so entao integrar com o app real.

## 3. Estado atual da tecnologia

Fontes oficiais consultadas:

- Kotlin Multiplatform: <https://kotlinlang.org/multiplatform/>
- Android Developers sobre KMP: <https://developer.android.com/kotlin/multiplatform>
- Kotlin/Wasm overview: <https://kotlinlang.org/docs/wasm-overview.html>
- Kotlin/Wasm + Compose Multiplatform get started: <https://kotlinlang.org/docs/wasm-get-started.html>
- Compose Multiplatform 1.9.0 / Web Beta: <https://blog.jetbrains.com/kotlin/2025/09/compose-multiplatform-1-9-0-compose-for-web-beta/>
- Compose Multiplatform GitHub: <https://github.com/JetBrains/compose-multiplatform>
- PWA manifest: <https://web.dev/learn/pwa/web-app-manifest>
- PWA service workers: <https://web.dev/learn/pwa/service-workers>
- MDN Progressive Web Apps: <https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps>

Estado observado nessas fontes:

- Kotlin Multiplatform e production-ready para as plataformas suportadas.
- O Android Developers documenta KMP como estavel e production-ready, com suporte oficial do Google para compartilhar logica de negocio entre Android e iOS.
- Compose Multiplatform esta estavel para Android, iOS e desktop.
- Compose Multiplatform para Web/Wasm esta em Beta.
- Kotlin/Wasm pode gerar artefatos web publicaveis como site.
- PWA exige, no minimo, manifest web, service worker, estrategia de cache/offline e HTTPS para uma experiencia instalavel e confiavel.

Conclusao:

- KMP e viavel para compartilhar logica entre Android e iOS.
- Compose Multiplatform e uma opcao real para Android/iOS no futuro, mas nao deve substituir a UI Android atual sem fase propria.
- Web/PWA com Compose Multiplatform Web/Wasm e promissor, mas deve iniciar como POC por ainda estar em Beta.
- O dashboard React/Vite atual continua sendo a opcao web mais segura no curto prazo.

## 4. O que pode ir para `commonMain`

O primeiro alvo de compartilhamento deve ser logica pura, sem SDK de plataforma.

### Modelos

- `Team`
- `Member`
- `SchedulePeriod`
- `ScheduleAssignment`
- `OnCallPeriod`
- `OnCallAssignment`
- `ShiftSwapRequest`
- `ImportJob`
- `SourceFileRecord`

### Regras

- calculo de turno;
- turno que cruza meia-noite;
- descanso minimo de 11h;
- regra 6x1;
- alertas de inconsistencia;
- resumo da semana;
- proximo turno;
- selecao por usuario logado;
- logica `email -> member -> teamId -> escala`;
- logica `member.email -> teamId -> scaleName`;
- filtros por tecnico/time;
- filtros de escala por membro/time;
- mapeamento de status.

### Contratos

- `ScheduleRepository`
- `MemberRepository`
- `TeamRepository`
- `OnCallRepository`
- `ShiftSwapRepository`
- `AuthSessionRepository`
- `LocalCacheRepository`

Esses contratos devem ser interfaces multiplataforma. As implementacoes concretas ficam em `androidMain`, `iosMain` ou `wasmJsMain`.

## 5. O que nao deve ir para `commonMain`

### Android

- MSAL Android;
- Firebase Android SDK;
- notificacoes Android;
- file picker Android;
- leitura de arquivos locais Android;
- XLS local;
- update APK;
- update APK/Dropbox;
- permissoes Android;
- UI atual Jetpack Compose, ate haver migracao controlada.

### iOS futuro

- autenticacao Microsoft no iOS;
- Firebase iOS ou implementacao propria;
- notificacoes iOS;
- file picker iOS;
- iOS/Xcode;
- publicacao na App Store.

### Web/PWA

- Firebase JS SDK ou API web;
- login Microsoft/Firebase Web;
- `manifest.json`;
- PWA service worker;
- IndexedDB/localStorage/cache;
- browser file picker;
- limitacoes de navegador.

## 6. Arquitetura recomendada

Estrutura futura possivel:

```text
shared/
  commonMain/
    domain/
    model/
    usecase/
    repository/
    validation/
    sync/
  androidMain/
    firebase/
    msal/
    storage/
  iosMain/
    auth/
    firebase/
    storage/
  wasmJsMain/
    firebase/
    pwa/
    storage/

androidApp/
  app Android atual

webApp/
  PWA futura ou Compose Web POC

iosApp/
  app iOS futuro
```

Regra importante: a primeira fase real nao deve mover o app Android atual para dentro dessa estrutura. O caminho seguro e criar laboratorio separado, validar build e so depois planejar a extracao.

## 7. Estrategia PWA

### Opcao A — PWA com Compose Multiplatform Web/Wasm

Vantagens:

- usa Kotlin/Compose;
- aproxima a UI futura do mesmo ecossistema do app;
- pode reaproveitar parte da logica KMP diretamente.

Desvantagens:

- Compose Multiplatform Web/Wasm ainda esta em Beta;
- integracoes de browser, Firebase Web, MSAL/Firebase Auth Web, service worker e cache precisam ser validadas;
- nao deve ser a primeira aposta para fluxo critico de producao.

Uso recomendado: POC do app do tecnico.

### Opcao B — manter dashboard React/Vite como PWA

Vantagens:

- ja existe;
- ja tem estrutura web madura;
- ja importa/exporta XLS;
- pode consumir o mesmo Firebase;
- e mais estavel para Web no curto prazo.

Desvantagens:

- regras em TypeScript continuam duplicadas ate haver compartilhamento formal;
- nao reaproveita UI Kotlin/Compose.

Uso recomendado: web/PWA administrativo no curto prazo. O dashboard React deve permanecer como a opcao web administrativa mais segura enquanto Compose Web/Wasm amadurece em POC.

### Recomendacao

- Curto prazo: dashboard React/Vite como web/PWA administrativo.
- Medio prazo: POC Compose Multiplatform Web/Wasm para app do tecnico.
- Longo prazo: decidir se o PWA final sera Compose Web ou React, com base em POC, estabilidade, custo de manutencao e experiencia real em aparelhos.

## 8. Estrategia iOS

KMP/Compose Multiplatform e viavel para iOS, mas iOS deve ser fase futura.

Pontos obrigatorios antes de iniciar:

- ambiente macOS/Xcode para compilar e publicar;
- decisao sobre autenticacao Microsoft no iOS;
- decisao sobre Firebase iOS ou API propria;
- estrategia de notificacao iOS;
- publicacao futura na App Store, com conta Apple Developer paga salvo eventual isencao aplicavel;
- logica compartilhada ja estabilizada em `commonMain`.

Nao tentar iOS antes de estabilizar modelos, regras e contratos compartilhados. O primeiro app iOS deve ser minimo: login, leitura de escala e uma tela simples, nao paridade completa.

## 9. Plano de fases

| Fase | Escopo |
|---|---|
| 9a | Criar esta spec estrategica KMP/PWA/iOS. |
| 9b | Criar projeto KMP laboratorio separado, sem mexer no Android atual. |
| 9c | Extrair modelos e regras puras para `shared/commonMain`. |
| 9d | Portar regras de alertas e resumo da semana para `commonMain`. |
| 9e | Criar contratos de repository em `commonMain`. |
| 9f | POC Web/Wasm com tela simples: login fake ou mock, lista de escala, calendario simples, sem MSAL real. |
| 9g | PWA real: `manifest.json`, service worker, cache offline e build web. |
| 9h | Estudo iOS: app minimo, login e leitura Firebase. |

Cada fase precisa ser pequena, revisavel e reversivel. Nenhuma fase 9 deve remover Dropbox, dashboard React, app Android atual, MSAL, Firebase Android SDK ou parser XLS sem spec propria e confirmacao explicita.

## 10. Riscos

### Risco: reescrita grande demais

Mitigacao: laboratorio separado na FASE 9b e extracao gradual de logica pura.

### Risco: Web/Wasm ainda Beta

Mitigacao: tratar Compose Web como POC, nao como substituto imediato do dashboard React.

### Risco: SDKs diferentes por plataforma

Mitigacao: contratos em `commonMain`; implementacoes por plataforma em `androidMain`, `iosMain` e `wasmJsMain`.

### Risco: autenticacao Microsoft variar por plataforma

Mitigacao: `AuthSessionRepository` comum deve expor apenas sessao/usuario; MSAL Android, auth web e auth iOS ficam fora do common.

### Risco: parser XLS dependente de JVM/Android

Mitigacao: nao mover parser XLS no inicio. Primeiro compartilhar modelos e regras. Depois avaliar parser multiplataforma ou manter importacao por plataforma/dashboard.

### Risco: regra de negocio duplicada no dashboard React

Mitigacao: curto prazo aceita duplicacao controlada; medio prazo pode gerar fixtures/testes compartilhados ou consumir endpoints/artefatos derivados do `shared`.

## 11. Criterios para iniciar implementacao real

Antes de sair de spec para codigo:

- confirmar qual sera o objetivo da FASE 9b;
- criar laboratorio isolado sem tocar no app Android atual;
- definir qual conjunto minimo de modelos vai primeiro para `commonMain`;
- criar testes unitarios para regras puras antes de integrar com UI;
- manter `./gradlew clean assembleDebug` do Android atual passando em toda fase que tocar codigo.

## 12. Regras desta fase

- docs-only;
- criar apenas `docs/spec/27-KMP-PWA-IOS-ESTRATEGIA.md`;
- nao alterar codigo do app Android;
- nao alterar Gradle;
- nao mover arquivos;
- nao criar projeto KMP;
- nao alterar Firebase;
- nao alterar MSAL;
- nao alterar parser XLS;
- nao alterar versao;
- nao gerar APK;
- nao publicar Dropbox.

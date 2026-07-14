# 40 — EscalaICI: PWA, Web/Wasm e iOS futuro

**Fase:** planejamento multiplataforma — spec-only.
**Status:** PROPOSTA. Nenhum target, Gradle, código Kotlin, JavaScript,
manifest, service worker, ícone, parser, dashboard ou script de release é
alterado por este documento.

Este spec registra a estratégia por plataforma do Escala ICI KMP/PWA, separando
o que já existe hoje do que é proposta futura.

## 1. Objetivo

Documentar o estado atual do `EscalaICI-KMP-Lab` em Android e Web/Wasm, os
limites técnicos conhecidos de PWA/Web e a forma correta de tratar iOS como
alvo futuro.

Este documento não promete data para iOS e não autoriza criar target Apple em
ambiente Linux.

## 2. O que já existe hoje no KMP/Web

| Área | Estado real |
|---|---|
| UI | Compose Multiplatform em `commonMain`, com targets Android e Web/Wasm. |
| Web/Wasm | Build e dev server Wasm já funcionam. |
| Dropbox Android | Download real da escala por link direto. |
| Dropbox Web | Download real via OAuth PKCE, popup e API oficial do Dropbox. |
| Parser de escala | Parser semântico compartilhado em `commonMain`, alinhado com regras do app oficial na FASE 11.2. |
| Parser de Plantão | Importação real de relatório de Plantão implementada no lab. |
| XLS Android | Apache POI em `androidMain`. |
| XLS Web/Wasm | SheetJS carregado por CDN e chamado via JavaScript. |
| PWA | `manifest.json`, `service-worker.js`, ícones e metatags já existem. |
| Login | "Login de teste" continua sendo o caminho real hoje; MSAL real ainda não existe no KMP lab. |
| Update APK | Android tem atualização via APK/Dropbox; Web retorna não suportado para instalação de APK. |

O KMP lab já deixou de ser uma POC descartável na linguagem de produto: o app
visível é tratado como **Escala ICI**, embora o repositório, pacote e
`applicationId` mantenham o histórico `kmp.lab`.

## 3. O que é compartilhado, Android-only e Web-only

| Camada | Onde vive | Exemplos |
|---|---|---|
| Compartilhado | `commonMain` | UI Compose, modelos, parsers semânticos, regras de escala, navegação, contratos `expect`. |
| Android-only | `androidMain` | `MainActivity`, `AndroidManifest.xml`, Apache POI, Ktor Android, FileProvider, instalação de APK, futura MSAL Android. |
| Web-only | `wasmJsMain` + resources JS/HTML | Entry point Wasm, SheetJS, Dropbox OAuth PKCE, popup/callback, service worker, manifest PWA. |

`commonMain` deve continuar contendo regra de negócio e UI que não dependem de
SDK nativo. Diferenças de plataforma devem ficar atrás de `expect/actual` ou
wrappers de recurso Web.

## 4. `expect/actual` já existentes

Os pontos de plataforma já isolados no lab são:

| Contrato | Android atual | Web/Wasm atual | iOS futuro |
|---|---|---|---|
| `rememberAppUpdateChecker()` | Verifica manifesto, baixa APK e abre instalador. | Retorna `NotSupported`. | Provavelmente `NotSupported` ou link de loja, se um dia existir publicação iOS. |
| `todayLabDate()` | `java.time.LocalDate.now()`. | `new Date()` via JS. | `Foundation.Date` ou biblioteca multiplataforma de data. |
| `readWorkbookFromBytes()` | Apache POI. | SheetJS via JS. | Precisa de decisão técnica; POI não serve. |
| `rememberWorkbookImportLauncher()` | Seletor de documento Android. | `<input type=file>`/browser. | `UIDocumentPicker`/SwiftUI/UIKit via actual Apple. |
| `downloadDropboxSharedLink()` | Link direto/HTTP. | OAuth PKCE + API Dropbox. | OAuth nativo ou PKCE via `ASWebAuthenticationSession`. |
| `downloadBytes()` | Ktor/streaming conforme uso. | `fetch` nativo via JS. | `NSURLSession`/Ktor Native, a validar em Mac. |

Qualquer target iOS futuro precisa implementar esses actuals antes de ser
considerado compilável.

## 5. Limitações dos parsers XLS

### 5.1 Android — Apache POI

Apache POI é a implementação real usada no Android do lab para ler `.xls` e
`.xlsx`.

Limites:

- é solução JVM/Android, não portátil para iOS;
- aumenta tamanho/complexidade do APK;
- diferenças de formatação Excel ainda podem aparecer antes de chegar ao
  parser semântico compartilhado;
- continua correto para o estado atual do Android.

### 5.2 Web/Wasm — SheetJS via CDN

No Web/Wasm, SheetJS é carregado por CDN no `index.html` e usado pelo
JavaScript do app para transformar bytes de planilha em linhas.

Limites:

- não está empacotado localmente pelo Gradle/NPM;
- depende de rede/cache para a primeira carga, salvo se o service worker já
  tiver cacheado os assets necessários;
- política de CDN, CSP e integridade precisam ser revisitadas antes de uma
  distribuição pública mais rígida;
- não resolve iOS nativo.

### 5.3 Parser semântico compartilhado

Depois que cada plataforma transforma o arquivo em linhas/células, a regra de
interpretação fica em `commonMain`. Isso é correto e deve ser preservado:
melhorias de regra beneficiam Android e Web ao mesmo tempo.

## 6. Dropbox por plataforma

| Plataforma | Estratégia real |
|---|---|
| Android | Link direto do Dropbox, sem CORS de navegador. |
| Web/Wasm | OAuth PKCE com popup e `sharing/get_shared_link_file`, porque link direto é bloqueado por CORS. |
| iOS futuro | Precisa de actual próprio; não deve assumir que o fluxo Android ou Web copia diretamente. |

O fluxo Web já provou um padrão útil para integrações OAuth no PWA: wrapper JS,
PKCE, callback estática e retorno controlado ao Kotlin. MSAL Web pode seguir
um padrão parecido se MSAL.js não for adotado.

## 7. MSAL por plataforma

| Plataforma | Estratégia |
|---|---|
| Android | MSAL nativo Android, reaproveitando `client_id`/`tenant_id` reais e redirect URI do `applicationId` + hash de assinatura. |
| Web/PWA | MSAL.js ou OAuth PKCE próprio em fase futura; requer redirect URI Web própria no Entra ID. |
| iOS futuro | MSAL Apple ou fluxo OAuth nativo, somente quando houver target iOS e Mac para validar. |

MSAL não deve ser tratado como uma implementação única compartilhada. O que
pode ser compartilhado é o contrato de sessão autenticada:

```text
AuthSession(email, displayName, provider, tenantId, expiresAt?)
```

Os tokens e detalhes de SDK ficam por plataforma.

## 8. Estratégia para PWA mais maduro

O PWA atual é funcional e básico. Uma fase futura pode amadurecer sem alterar
a identidade do app Android.

Melhorias recomendadas:

- revisar `manifest.json` com `id`, `scope`, `start_url`, `display`,
  `theme_color`, `background_color`, screenshots e categorias, conforme host
  real;
- garantir ícones `any` e `maskable` em tamanhos suficientes;
- versionar service worker com estratégia explícita de atualização;
- cachear app shell, ícones, WASM/JS e callback HTML de forma previsível;
- tratar atualização de service worker na UI sem quebrar estado em uso;
- estudar cache local de dados importados sem expor tokens;
- decidir se SheetJS continua via CDN ou passa a ser empacotado localmente;
- testar instalação em Chrome/Edge desktop, Android Chrome e navegadores
  móveis relevantes;
- documentar limites offline: escala já carregada pode ser vista; login OAuth
  e downloads remotos dependem de rede.

O PWA maduro não substitui automaticamente APK Android nem resolve iOS nativo.
É uma distribuição Web instalável com limitações próprias.

## 9. Limitações atuais de iOS

iOS ainda não existe como target no projeto.

Limitações reais:

- não há `iosMain`;
- não há `iosArm64()`/`iosSimulatorArm64()` no Gradle;
- o ambiente usado até aqui é Linux;
- Linux não compila nem testa targets Apple;
- Xcode/macOS são necessários para validar build, assinatura, simulador e
  integração com APIs Apple;
- não há estratégia de distribuição iOS definida;
- não há MSAL iOS configurado;
- não há parser XLS iOS definido.

Portanto, iOS é alvo futuro. Não há data prometida e não deve haver fase de
implementação sem Mac disponível.

## 10. Módulos que precisariam de implementação Apple

Uma fase iOS futura deve, no mínimo, tratar estes pontos:

| Área | Trabalho Apple futuro |
|---|---|
| Gradle/KMP | Adicionar target iOS apenas em ambiente capaz de compilar. |
| App entry point | Criar host Compose para iOS. |
| `WorkbookImportLauncher` | Abrir seletor de arquivos iOS. |
| `WorkbookBytesReader` | Definir parser XLS viável fora da JVM. |
| `RemoteBytesDownloader` | Baixar bytes com stack compatível iOS. |
| `DropboxSharedLinkFetcher` | Adaptar OAuth/PKCE ou link remoto para iOS. |
| `CurrentDate` | Implementar data atual Apple. |
| `AppUpdateChecker` | Definir comportamento sem APK; possivelmente `NotSupported`. |
| MSAL | Implementar auth Apple ou fluxo OAuth aprovado. |
| Armazenamento local | Validar cache, tokens e dados locais com APIs iOS. |
| Ícones/nome | Criar assets iOS próprios, se houver distribuição. |
| Assinatura | Exigir Apple Developer account/certificados/perfis, fora do alcance de IA. |

Parser XLS é o ponto técnico mais incerto para iOS. Apache POI não deve ser
assumido como solução Apple.

## 11. O que não deve ser prometido

- Não prometer publicação em App Store.
- Não prometer prazo para iOS.
- Não dizer que PWA é igual a app nativo iOS.
- Não dizer que MSAL Android cobre Web ou iOS.
- Não dizer que SheetJS via CDN é uma solução final de compliance.
- Não criar target Apple em Linux e chamar isso de suporte iOS.
- Não mover lógica para plataforma específica se ela pode continuar em
  `commonMain`.

## 12. Checklist de validação

- [ ] O documento separa Android, Web/Wasm, PWA e iOS.
- [ ] O documento deixa claro que Android e Web/Wasm já existem.
- [ ] O documento deixa claro que iOS ainda não tem target.
- [ ] O documento afirma que Linux não compila/testa Apple targets.
- [ ] O documento registra Apache POI como Android-only.
- [ ] O documento registra SheetJS como Web-only e via CDN.
- [ ] O documento registra Dropbox Web via OAuth PKCE como real.
- [ ] O documento registra PWA básico como real.
- [ ] O documento não promete data para iOS.
- [ ] O documento lista os `expect/actual` que precisariam de actual Apple.
- [ ] O documento separa MSAL Android, MSAL Web e MSAL iOS futuro.
- [ ] O documento deixa claro que melhorias de PWA são futuras.

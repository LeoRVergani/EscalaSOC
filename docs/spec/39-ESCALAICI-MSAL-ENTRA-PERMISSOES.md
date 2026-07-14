# 39 — EscalaICI: MSAL, Entra ID e permissões

**Fase:** planejamento de autenticação e autorização — spec-only.
**Status:** PROPOSTA. Nenhum código Kotlin, Gradle, Firebase Rules,
dashboard, script de release, Entra ID ou Firebase Console é alterado por
este documento.

Este spec complementa:

- `docs/spec/23-FIREBASE-AUTH-MSAL-VIABILIDADE.md`, sobre MSAL e Firebase Auth.
- `docs/spec/33-KMP-LAB-INTEGRACOES-REAIS.md`, sobre integrações reais do KMP.
- `docs/spec/35-ESCALAICI-FIRESTORE-UNIVERSAL.md`, sobre o schema universal.
- `EscalaICI-KMP-Lab/docs/PENDENCIAS-EXTERNAS.md`, fonte de verdade das ações
  manuais em consoles externos.

## 1. Objetivo

Documentar como o login Microsoft/Entra ID deve se encaixar no Escala ICI
KMP/PWA e como a identidade autenticada se relaciona com permissões do
dashboard e com o schema universal.

O objetivo não é implementar MSAL agora. O objetivo é registrar:

- o que já é real no app Android oficial `EscalaSOC`;
- o que ainda falta no `EscalaICI-KMP-Lab`;
- quais valores do Entra ID já existem e podem ser reaproveitados;
- onde termina o trabalho codável e começa uma ação manual do dono da conta;
- a diferença entre cargo/função exibida no app e papel de permissão do
  dashboard.

## 2. Estado real hoje

| Item | Estado real |
|---|---|
| `EscalaSOC` Android oficial | Já tem login MSAL real funcionando. |
| `EscalaICI-KMP-Lab` Android | Ainda não tem MSAL real; hoje entra por "Login de teste" com colaboradores mock. |
| `EscalaICI-KMP-Lab` Web/Wasm | Ainda não tem MSAL real; já tem Dropbox real via OAuth PKCE. |
| Firebase Auth | Não está resolvido como arquitetura final para o app real; spec 23 descreve opções. |
| `dashboard_permissions` | Existe como coleção proposta na spec 35; ainda não é permissão real aplicada por Rules/dashboard. |
| iOS | Não existe target iOS no lab; autenticação Apple/MSAL iOS fica para fase futura com Mac disponível. |

Conclusão: o app Android oficial prova que a autenticação Microsoft real é
viável no Android. O KMP lab ainda precisa de uma fase própria para ligar
MSAL real, começando pelo Android.

## 3. Entra ID Android — valores reais e pendência manual

O app registration Microsoft/Entra ID já existe e deve ser reaproveitado:

| Campo | Valor real |
|---|---|
| `client_id` | `e5b5154d-e65e-4605-b221-73d7ee570580` |
| `tenant_id` | `d2d23346-e737-4cac-96ec-fb25e7889f01` |
| `applicationId` do KMP lab | `br.com.leorvergani.escalaici.kmp.lab` |
| keystore do KMP lab | `escalaici-kmp-lab.jks` |
| hash de assinatura documentado | `CNEvyhyc8lYTPFcNPDJzzJe1XyI=` |
| redirect URI Android documentada | `msauth://br.com.leorvergani.escalaici.kmp.lab/CNEvyhyc8lYTPFcNPDJzzJe1XyI%3D` |

A pendência real é cadastrar essa redirect URI Android no Entra admin center,
no app registration existente. Isso não é codável por IA nem por script local:
exige acesso ao portal do dono da conta.

Regra importante: a redirect URI Android é derivada de dois valores que não
podem ser tratados como intercambiáveis:

```text
package/applicationId + hash do certificado de assinatura
```

Por isso:

- o `applicationId` do lab não pode ser trocado como detalhe mecânico;
- o keystore `escalaici-kmp-lab.jks` não pode ser recriado;
- o keystore do `EscalaSOC` não deve ser usado no KMP lab;
- a redirect URI do app oficial `EscalaSOC` não serve para o KMP lab.

## 4. Fluxo Android proposto para a FASE 11.3

A FASE 11.3 deve ligar MSAL real no Android do KMP lab sem remover o "Login de
teste".

Fluxo esperado:

```text
Usuário toca Login
-> MSAL Android abre broker/navegador
-> Entra ID autentica no tenant real
-> app recebe conta/token MSAL
-> app normaliza e-mail do usuário
-> app resolve membro/equipe no modelo local/Firebase futuro
-> sessão do app é criada
```

Regras:

- usar os `client_id`/`tenant_id` reais já documentados;
- usar redirect URI Android do KMP lab, não a do `EscalaSOC`;
- manter "Login de teste" como fallback operacional;
- não colocar client secret no app;
- não bloquear o app inteiro se a rede/MSAL falhar durante uma apresentação;
- documentar claramente o que ainda é mock até o Firestore universal estar
  conectado.

## 5. Estratégia PWA/Web para MSAL

O MSAL Web ainda não está planejado em detalhe. A direção realista é uma das
duas opções abaixo, em fase própria:

| Opção | Descrição | Observação |
|---|---|---|
| MSAL.js (`@azure/msal-browser`) | Wrapper JavaScript chamado pelo Compose/Wasm para login, cache de conta e renovação silenciosa quando possível. | Preferível se encaixar bem no bundle Web/Wasm e no ciclo do PWA. |
| OAuth 2.0 Authorization Code + PKCE | Fluxo próprio semelhante ao Dropbox Web já implementado: popup/callback, `code_verifier`, troca de código por token e storage controlado. | Útil se MSAL.js pesar demais ou conflitar com o ambiente Wasm. |

Pontos obrigatórios para Web/PWA:

- Web precisa de uma plataforma própria no Entra ID, normalmente do tipo SPA.
- Web não usa redirect URI Android `msauth://...`.
- A redirect URI Web depende do host real do PWA e ainda não foi definida.
- `localhost` de desenvolvimento e host de produção são configurações
  diferentes.
- Nenhuma sessão futura deve inventar uma URI Web e tratá-la como real sem o
  usuário aprovar o host e cadastrá-la no Entra admin center.

Fluxo conceitual:

```text
Compose/Wasm
-> chama wrapper JS de autenticação
-> popup ou redirect controlado
-> Entra ID retorna code/token para uma callback Web cadastrada
-> wrapper JS entrega e-mail/conta ao Kotlin
-> commonMain trabalha só com AuthSession, nunca com detalhes MSAL.js
```

## 6. Identidade não é permissão

O login Microsoft responde "quem é o usuário". Ele não responde sozinho "o que
esse usuário pode fazer no dashboard".

A identidade autenticada deve produzir, no mínimo:

- e-mail normalizado em lowercase;
- tenant esperado;
- nome de exibição, quando disponível;
- identificador Microsoft estável, se for útil em fase futura;
- token Microsoft apenas pelo tempo necessário ao fluxo autorizado.

A autorização deve vir de dados próprios do Escala ICI, principalmente
`dashboard_permissions`, `members` e `member_team_memberships`.

## 7. Permissões por e-mail, domínio e grupo

Existem três níveis possíveis de autorização. Eles não têm o mesmo peso.

| Estratégia | Uso recomendado | Risco/limite |
|---|---|---|
| E-mail explícito | Conceder acesso direto a uma pessoa em `dashboard_permissions.principalEmail`. | Mais simples e auditável para o início. |
| Domínio/tenant | Permitir login apenas de contas corporativas esperadas. | Serve como filtro de entrada, não como permissão de edição. |
| Grupo Entra ID | Mapear grupos corporativos para permissões do dashboard. | Exige configuração/consentimento no Entra e cuidado com tokens sem lista completa de grupos. |

Modelo inicial recomendado:

1. Login aceita apenas tenant/domínio aprovado.
2. Dashboard consulta `dashboard_permissions` por e-mail.
3. Permissões por grupo entram só depois de uma fase específica, com decisão
   sobre quais grupos do Entra serão fonte de verdade.

Se grupos forem adotados, o schema da spec 35 pode ser estendido de forma
aditiva com algo como `principalGroupId`/`principalGroupName`, mas isso não
existe como contrato real hoje e não deve ser inventado numa implementação
apressada.

## 8. Papéis de permissão do dashboard

Os papéis abaixo são papéis de autorização operacional. Eles dizem o que uma
pessoa pode fazer no dashboard ou nas ações administrativas.

| Papel de permissão | Escopo típico | Capacidades típicas |
|---|---|---|
| `admin` | Organização inteira ou configuração global. | Administrar cadastros, permissões, perfis, importações e publicação. |
| `coordenador` | Unidade organizacional ou equipe. | Gerenciar membros/perfis da área, importar e publicar escalas. |
| `supervisor` | Equipe. | Importar, revisar, corrigir escala e acompanhar membros da equipe. |
| `leitor` | Organização, unidade ou equipe. | Ver dados sem editar/publicar. |
| `colaborador` | Próprio membro e suas equipes. | Ver própria escala, plantão e solicitações permitidas pelo app. |

Relação com `dashboard_permissions`:

| Campo da spec 35 | Como entra aqui |
|---|---|
| `principalEmail` | E-mail autenticado pelo MSAL. |
| `scopeType` | `ORGANIZATION`, `ORG_UNIT` ou `TEAM`. |
| `organizationId`/`orgUnitId`/`teamId` | Limite onde o papel vale. |
| `permissions` | Lista granular: `READ`, `EDIT_MEMBERS`, `EDIT_PROFILES`, `IMPORT`, `PUBLISH`, `ADMIN`. |
| `validFrom`/`validUntil` | Vigência da autorização. |

Os nomes `admin`, `coordenador`, `supervisor`, `leitor` e `colaborador`
podem ser uma camada amigável sobre a lista granular de permissões, mas a
fonte auditável deve ser a lista de permissões e o escopo.

## 9. Diferença entre `roles` e papéis de permissão

Esta distinção é obrigatória:

| Conceito | Fonte no schema | Exemplo | Responde |
|---|---|---|---|
| Cargo/função exibida no app | `roles` + `member_team_memberships.roleId` | `Analista`, `Técnico de TI` | "Qual função essa pessoa exerce?" |
| Papel de permissão | `dashboard_permissions.permissions` ou camada derivada | `admin`, `coordenador`, `supervisor`, `leitor`, `colaborador` | "O que essa pessoa pode fazer?" |

Exemplos:

- Uma pessoa pode ter cargo `Técnico de TI` e papel de permissão
  `supervisor` no dashboard do N1.
- Uma pessoa pode ter cargo `Analista de SOC` e papel `leitor` fora da sua
  equipe principal.
- Uma pessoa pode ser `admin` do dashboard sem que `admin` apareça como cargo
  no card da escala.

Portanto, futuras implementações não devem usar `roles` como substituto de
permissão. `roles` é domínio organizacional e visual. Permissão é autorização
de ação.

## 10. Relação com `member_team_memberships`

Depois do login, o app deve resolver a pessoa e seus vínculos:

```text
e-mail MSAL
-> members.email
-> member_team_memberships ativos
-> roles do vínculo, para exibição
-> dashboard_permissions, para autorização administrativa
```

`member_team_memberships` responde a quais equipes a pessoa pertence e qual
cargo/função ela exerce em cada equipe. `dashboard_permissions` responde se
ela pode administrar algo.

Isso permite múltiplas equipes por usuário sem confundir:

- equipe preferida no app;
- cargo exibido antes do nome;
- permissão administrativa no dashboard;
- escopo de leitura/publicação.

## 11. Configurações manuais fora do alcance da IA

Estas ações dependem do dono da conta ou de alguém com acesso administrativo:

| Console | Ação manual |
|---|---|
| Entra admin center | Cadastrar redirect URI Android do KMP lab. |
| Entra admin center | Cadastrar futura plataforma Web/SPA quando o host do PWA for decidido. |
| Entra admin center | Aprovar escopos/consentimentos extras, se MSAL Web ou grupos forem usados. |
| Entra admin center | Configurar claims de grupo, se a arquitetura adotar grupos. |
| Firebase Console | Escolher/ativar estratégia de Firebase Auth, se a opção da spec 23 for executada. |
| Firebase Console | Publicar Firestore Rules reais, somente em fase aprovada. |
| Firebase Console/Google Cloud | Criar Cloud Functions ou serviço de custom token, se a arquitetura escolhida exigir backend. |
| Firestore/dashboard | Popular `dashboard_permissions` reais, quando o dashboard existir. |

Nenhuma dessas ações deve ser simulada em documentação como se já tivesse
sido feita.

## 12. Pontos em que uma IA deve parar e pedir ação humana

Uma sessão futura de Claude/Codex deve parar e pedir ação humana quando:

- precisar entrar no Entra admin center;
- precisar entrar no Firebase Console;
- precisar senha de keystore, conta Microsoft, token ou credencial real;
- precisar cadastrar ou aprovar redirect URI;
- precisar decidir host público do PWA;
- precisar escolher entre MSAL.js e fluxo PKCE próprio;
- precisar decidir se grupos Entra ID serão fonte de permissão;
- precisar publicar Firestore Rules em produção;
- precisar transformar `dashboard_permissions` de proposta em dado real;
- encontrar divergência entre esta spec e `PENDENCIAS-EXTERNAS.md`.

Regra prática: console externo, credencial, escopo de segurança ou decisão de
produto não é tarefa autônoma de IA.

## 13. Checklist de validação

- [ ] O documento deixa claro que `EscalaSOC` já tem MSAL Android real.
- [ ] O documento deixa claro que o KMP lab ainda não tem MSAL real.
- [ ] O `client_id` real é `e5b5154d-e65e-4605-b221-73d7ee570580`.
- [ ] O `tenant_id` real é `d2d23346-e737-4cac-96ec-fb25e7889f01`.
- [ ] A redirect URI Android citada é a já documentada em `PENDENCIAS-EXTERNAS.md`.
- [ ] Nenhuma redirect URI Web concreta foi inventada.
- [ ] A ação no Entra admin center está marcada como manual.
- [ ] A estratégia Web/PWA é proposta, não implementação.
- [ ] `dashboard_permissions` está ligado a e-mail/escopo/permissões.
- [ ] `roles` foi separado de papéis de permissão.
- [ ] `member_team_memberships` foi explicado como vínculo equipe/função.
- [ ] A spec lista quando uma IA deve parar e pedir ação humana.

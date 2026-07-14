# 45 — EscalaICI: roadmap até o MVP oficial

**Fase:** roadmap macro — spec-only.
**Status:** PROPOSTA. Nenhum código, Gradle, Firebase, dashboard real, parser,
MSAL, APK, script de release, upload ou dado de produção é alterado por este
documento.

Este spec organiza as fases macro para transformar o **Escala ICI** no app
oficial completo, sem desligar o `EscalaSOC` abruptamente e sem reabrir as
decisões já tomadas nas specs 34-44.

## 1. Objetivo

Registrar o caminho do modelo universal até o MVP oficial:

- o que cada fase deve entregar;
- quais arquivos provavelmente entram no escopo;
- o que pode e não pode ser alterado;
- validações esperadas;
- quando parar e pedir ação humana.

Este roadmap não autoriza implementação automática. Cada fase precisa ser
pedida e aprovada individualmente.

## 2. Regras globais do roadmap

- `EscalaSOC` continua existindo e funcionando.
- Escala ICI evolui em paralelo.
- N1/GST/CCS/SD não é subordinado a SOC/GEDSI/COSI.
- Códigos `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` e `AUS` são
  exclusivos do N1 no contexto atual.
- Firestore universal real deve começar em projeto de teste/emulador, nunca
  produção.
- Upload do Escala ICI continua manual.
- `applicationId`, keystore, nome de pacote, ícone final e identidade final
  exigem aprovação explícita.
- Nenhuma UI real conectada ao Firestore universal existe hoje.

## 3. FASE 12c — specs e Firestore universal

| Item | Definição |
|---|---|
| Objetivo | Fechar documentação do schema universal e contratos de migração. |
| Arquivos prováveis | `docs/spec/34-...` até `docs/spec/45-...`; eventualmente docs do KMP lab. |
| Pode alterar | Documentação de spec/roadmap aprovada. |
| Não pode alterar | Código, Gradle, Firebase Rules, Firestore real, dashboard, parser, release. |
| Validações | Specs coerentes entre si; hierarquias SOC e N1 separadas; regra aditiva preservada. |
| Parar para ajuda humana | Ao encontrar contradição com decisão anterior, risco de dado real ou pedido de mexer em produção. |

## 4. FASE 12d — dashboard universal: áreas, siglas, equipes e membros

| Item | Definição |
|---|---|
| Objetivo | Criar/adequar dashboard para cadastrar `organizations`, `org_units`, `teams`, `members`, `roles` e `member_team_memberships`. |
| Arquivos prováveis | Dashboard React/Vite/TypeScript auditado nas specs 24/25; serviços Firebase do dashboard; testes do dashboard; possivelmente modelos KMP se `OrgUnitType.SUPERVISION` for implementado junto. |
| Pode alterar | Código do dashboard em ambiente seguro; modelos/adaptadores necessários; testes. |
| Não pode alterar | Firestore produção, Rules produção, app `EscalaSOC`, release APK, parsers SOC/Plantão. |
| Validações | Cadastrar GEDSI/COSI/SOC e GST/CCS/SD/N1; impedir N1 sob GEDSI/COSI; criar membership com cargo. |
| Parar para ajuda humana | Ao precisar criar projeto Firebase, acessar console, escolher dados reais de pessoas ou gravar em produção. |

## 5. FASE 12e — dashboard universal: perfis de escala e códigos

| Item | Definição |
|---|---|
| Objetivo | Permitir cadastro de `schedule_profiles`, `ScheduleUiConfig`, `shift_templates`/`shift_definitions` e `activity_codes`. |
| Arquivos prováveis | Telas/forms do dashboard; repositórios Firestore; validações; testes de UI/serviço. |
| Pode alterar | Dashboard e testes; seeds/dev data em ambiente seguro. |
| Não pode alterar | Produção, `EscalaSOC`, parsers, app mobile/PWA sem fase própria. |
| Validações | SOC com card de atividade desligado; N1 com card ligado; unicidade `(teamId, scheduleProfileId, code)`; códigos N1 bloqueados fora do N1. |
| Parar para ajuda humana | Ao precisar confirmar significado real de `M1`/`M2`/`M3`/`M4`/`E`/`G`/`T` ou publicar cadastro real. |

## 6. FASE 12f — importador/preview N1 Service Desk

| Item | Definição |
|---|---|
| Objetivo | Implementar parser real da planilha `Escalas Equipe N1.xls` e preview universal. |
| Arquivos prováveis | Novo parser N1 em módulo adequado; modelos de importação; conversor para `schedule_assignments`; testes de parser; preview no dashboard, se a fase incluir UI. |
| Pode alterar | Parser novo ao lado dos existentes; testes; preview em ambiente seguro. |
| Não pode alterar | `ScaleWorkbookParser.kt`/`LabWorkbookParser.kt` para virar parser N1; `PlantaoWorkbookParser.kt`; produção. |
| Validações | Abas mensais, subgrupos, datas, ano bissexto, códigos N1, `countsAsWork`, warnings/erros e preview sem publicação automática. |
| Parar para ajuda humana | Ao precisar planilha real sensível, confirmar labels de códigos, publicar escala real ou resolver dado ambíguo de pessoa/matrícula. |

## 7. FASE 12g — Firestore universal em modo seguro/dev

| Item | Definição |
|---|---|
| Objetivo | Criar conexão Firestore universal em projeto de teste ou emulador local. |
| Arquivos prováveis | Configuração Firebase dev; repositórios; serializadores; seeds; testes de integração; documentação de ambiente. |
| Pode alterar | Código de acesso a dados em ambiente dev; testes; config local não sensível. |
| Não pode alterar | Projeto Firebase de produção, Rules produção, dados reais, credenciais commitadas. |
| Validações | Seeds SOC/N1 separados; leitura por `teamId`/`scheduleProfileId`; rascunhos não visíveis; códigos N1 restritos. |
| Parar para ajuda humana | Ao precisar criar projeto Firebase, baixar config real, autenticar no console, publicar Rules ou usar produção. |

## 8. FASE 12h — app Escala ICI lê Firestore universal

| Item | Definição |
|---|---|
| Objetivo | Fazer o app ler `members`, memberships, equipe, perfil, período e assignments do Firestore universal, mantendo fallback local. |
| Arquivos prováveis | Repositórios KMP; camada de sessão; modelos/adaptadores; UI de estados vazios; testes. |
| Pode alterar | App Escala ICI em KMP; repositórios; fallback; testes. |
| Não pode alterar | Remover importação XLS/local/mock autorizado; substituir produção; `EscalaSOC`. |
| Validações | SOC e N1 filtrados corretamente; sem mistura de equipes; fallback funciona sem rede; Firestore dev/emulador. |
| Parar para ajuda humana | Ao precisar login real, credencial Firebase, projeto produção ou decidir desligar fallback. |

## 9. FASE 12i — cards configuráveis reais no app

| Item | Definição |
|---|---|
| Objetivo | Implementar UI real do card Atividade do Dia e cargo/função conforme `ScheduleUiConfig`. |
| Arquivos prováveis | `TodayTab.kt`, componentes de card, modelos de UI, testes de função/renderização quando possível. |
| Pode alterar | UI Compose do Escala ICI; mapeadores de estado; testes. |
| Não pode alterar | Hardcode por `teamId`; códigos N1 fora do N1; nomenclatura de UI com "KMP"/"mock"/"lab". |
| Validações | SOC sem card de atividade; N1 com card; `Analista: Leonardo`; `Técnico: João`; cor por `colorHex`; ordenação por `sortOrder`. |
| Parar para ajuda humana | Ao precisar decidir texto visual final de produto, redesign amplo ou mudança de identidade. |

## 10. FASE 12j — Plantão COSI universal

| Item | Definição |
|---|---|
| Objetivo | Generalizar `oncall_periods`/`oncall_assignments` para plantão de qualquer equipe. |
| Arquivos prováveis | Modelos/repositórios de plantão; parser/conversor Plantão; UI Plantão; dashboard de cadastro/publicação. |
| Pode alterar | Camada universal de plantão; testes de intervalos; UI para equipe selecionada. |
| Não pode alterar | Fundir plantão com escala diária; remover Plantão COSI existente; quebrar parser atual. |
| Validações | Plantão COSI continua funcionando; equipe futura usa `teamId` próprio; intervalos ordenados; fim > início. |
| Parar para ajuda humana | Ao precisar publicar plantão real, escolher equipe real ou corrigir dado de produção. |

## 11. FASE 12k — 12x36 e horário comercial reais

| Item | Definição |
|---|---|
| Objetivo | Transformar 12x36 e segunda a sexta/horário comercial em perfis funcionais reais, não apenas documentados. |
| Arquivos prováveis | `ScheduleProfile`, regras de escala, dashboard de perfil, materialização de assignments, testes. |
| Pode alterar | Modelos/regras do Escala ICI; dashboard de configuração; testes. |
| Não pode alterar | Assumir arquivo real inexistente; aplicar regra 6x1 globalmente; reutilizar códigos N1. |
| Validações | 12 trabalhadas/36 descanso; dias úteis 08:00-18:00 com intervalo; feriados/exceções quando houver dados; alertas coerentes. |
| Parar para ajuda humana | Ao precisar layout real de planilha, política de feriados, regra trabalhista específica ou validação jurídica/operacional. |

## 12. FASE 12l — múltiplas equipes por usuário

| Item | Definição |
|---|---|
| Objetivo | Permitir seleção de equipe quando o usuário tem mais de uma membership ativa. |
| Arquivos prováveis | UI de seleção; repositório de `member_team_memberships`; `app_user_preferences`; cache por equipe/perfil. |
| Pode alterar | UX do Escala ICI; cache/preferências; testes. |
| Não pode alterar | Misturar assignments de equipes; inferir hierarquia entre SOC e N1; sobrescrever preferência sem ação do usuário. |
| Validações | Uma equipe seleciona direto; múltiplas exigem escolha/preferência; cache separado por `teamId`/`scheduleProfileId`. |
| Parar para ajuda humana | Ao precisar política de equipe primária real, dados de RH, ou resolver conflito de memberships reais. |

## 13. FASE 13a — identidade oficial final

| Item | Definição |
|---|---|
| Objetivo | Decidir identidade final de produto: pacote, ícone, nome definitivo, loja e estratégia de migração. |
| Arquivos prováveis | `composeApp/build.gradle.kts`, `AndroidManifest.xml`, `manifest.json`, ícones Android/PWA, README, docs de release. |
| Pode alterar | Somente depois de aprovação explícita: label, assets, possivelmente pacote/manifest. |
| Não pode alterar | `applicationId`, keystore, pacote, redirect URI ou ícone final por decisão autônoma. |
| Validações | Update in-place entendido; MSAL redirect impactado; dados locais preservados; rollback documentado. |
| Parar para ajuda humana | Sempre antes de alterar `applicationId`, keystore, nome de pacote, ícone final, loja ou estratégia de migração. |

## 14. FASE 13b — MSAL/Entra real no KMP lab

| Item | Definição |
|---|---|
| Objetivo | Ligar login Microsoft/Entra real no Escala ICI, começando pelo Android e planejando Web/PWA. |
| Arquivos prováveis | Camada `AuthSession`; `androidMain` MSAL; wrappers Web se aprovados; docs de pendências externas. |
| Pode alterar | Código de autenticação do Escala ICI; UI de login; testes/fakes. |
| Não pode alterar | Client secret no app; redirect URI inventada; remover login de teste antes de fallback seguro; `EscalaSOC`. |
| Validações | `client_id`/`tenant_id` corretos; e-mail normalizado; falha controlada; sessão alimenta `members.email`. |
| Parar para ajuda humana | Ao precisar Entra admin center, redirect URI, credencial, consentimento, host Web ou decisão MSAL.js vs PKCE. |

## 15. FASE 13c — permissões reais no dashboard

| Item | Definição |
|---|---|
| Objetivo | Aplicar `dashboard_permissions` com escopo e permissões granulares no dashboard. |
| Arquivos prováveis | Dashboard auth guard; serviços de autorização; Firestore Rules dev; testes de permissão; seeds. |
| Pode alterar | Dashboard e regras em ambiente dev/teste; modelos de permissão; testes. |
| Não pode alterar | Rules produção sem aprovação; usar `roles` como permissão; liberar admin global por domínio. |
| Validações | `READ`, `EDIT_MEMBERS`, `EDIT_PROFILES`, `IMPORT`, `PUBLISH`, `ADMIN` por escopo; usuário sem permissão bloqueado. |
| Parar para ajuda humana | Ao precisar publicar Rules, cadastrar permissões reais, decidir grupos Entra ou mexer em produção. |

## 16. FASE 13d — release beta interno

| Item | Definição |
|---|---|
| Objetivo | Publicar beta interno do Escala ICI para grupo pequeno de usuários reais. |
| Arquivos prováveis | `versionCode`/`versionName`, `AppVersion.kt`, changelog, build release, `version.json` local, docs de release. |
| Pode alterar | Versão do Escala ICI e APK beta quando a fase for explicitamente release. |
| Não pode alterar | Campos `version*` do `EscalaSOC`; upload automático Dropbox; keystore; `applicationId` sem aprovação. |
| Validações | Testes passando; APK assinado com mesma chave; install/update in-place; changelog correto; rollback para `EscalaSOC`. |
| Parar para ajuda humana | Ao pedir senha de keystore, publicar APK, subir Dropbox, escolher usuários reais ou alterar `version.json` remoto. |

## 17. FASE 13e — testes com usuários reais

| Item | Definição |
|---|---|
| Objetivo | Coletar feedback de uso real, corrigir bugs e validar operação antes do MVP amplo. |
| Arquivos prováveis | Issues/roadmap; logs anonimizados; correções pontuais em app/dashboard; docs de feedback. |
| Pode alterar | Bugs e ajustes aprovados; documentação; testes adicionais. |
| Não pode alterar | Dados reais diretamente; identidade final; desligar `EscalaSOC`; ampliar público sem critério. |
| Validações | Sem incidente crítico por período definido; feedback triado; regressões corrigidas; suporte/rollback entendido. |
| Parar para ajuda humana | Ao receber dado sensível, incidente em produção, pedido de apagar dados reais ou decisão de ampliar grupo. |

## 18. FASE 13f — MVP oficial

| Item | Definição |
|---|---|
| Objetivo | Declarar o Escala ICI pronto para uso amplo como app principal, mantendo plano de rollback. |
| Arquivos prováveis | App KMP, dashboard, docs de release, docs de operação, checklist de suporte, roadmap. |
| Pode alterar | Status de produto, documentação, release final aprovado, comunicação de adoção. |
| Não pode alterar | Remover `EscalaSOC` ou dados antigos sem fase própria; trocar pacote/keystore sem plano; apagar backups. |
| Validações | Paridade funcional, MSAL real, Firestore real, dashboard universal, permissões, testes, beta estável, suporte e rollback. |
| Parar para ajuda humana | Sempre antes de anunciar substituição total, aposentar `EscalaSOC`, migrar produção em massa ou apagar qualquer legado. |

## 19. Critério objetivo de MVP oficial

O MVP oficial só deve ser considerado pronto quando:

- usuários SOC conseguem cumprir o fluxo atual do `EscalaSOC` no Escala ICI;
- equipes novas, como N1, têm fluxo validado conforme seu processo real;
- MSAL real funciona no alvo principal;
- Firestore universal real está conectado com segurança;
- dashboard universal cadastra equipes, perfis, códigos e permissões;
- parsers necessários têm preview e testes;
- cards configuráveis funcionam por `ScheduleUiConfig`;
- fallback/rollback está documentado e testado;
- beta interno passou pelo período definido sem incidente crítico;
- nenhuma decisão pendente de identidade técnica está implícita.

## 20. Checklist de validação

- [ ] Todas as fases 12c a 13f estão listadas.
- [ ] Cada fase tem objetivo.
- [ ] Cada fase tem arquivos prováveis.
- [ ] Cada fase diz o que pode alterar.
- [ ] Cada fase diz o que não pode alterar.
- [ ] Cada fase tem validações esperadas.
- [ ] Cada fase define quando parar para pedir ajuda humana.
- [ ] Fases com Firebase usam ambiente seguro/dev antes de produção.
- [ ] Fases com Entra/MSAL param em console externo, credencial ou redirect URI.
- [ ] Fases de release respeitam keystore, `applicationId` e upload manual.
- [ ] A identidade oficial final exige aprovação explícita.
- [ ] O `EscalaSOC` não é desligado ou apagado por este roadmap.
- [ ] O critério de MVP oficial é objetivo e não depende de decisão implícita.

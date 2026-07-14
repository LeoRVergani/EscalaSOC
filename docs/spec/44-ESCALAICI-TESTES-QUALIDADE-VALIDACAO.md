# 44 — EscalaICI: testes, qualidade e validação

**Fase:** planejamento de qualidade — spec-only.
**Status:** PROPOSTA. Nenhum teste, código Kotlin, Gradle, Firebase,
dashboard, parser, APK, MSAL ou script de release é alterado por este
documento.

Este spec consolida o estado atual de testes do **Escala ICI** e define
critérios de validação para as próximas fases do modelo universal.

## 1. Objetivo

Documentar:

- testes unitários existentes hoje no KMP lab;
- cobertura atual de parsers, modelos, regras e repositórios mock;
- lacunas de qualidade ainda abertas;
- validações manuais em Android e PWA;
- critérios objetivos para considerar uma fase concluída.

Este documento não executa Gradle e não cria novos testes.

## 2. Estado atual dos testes

O KMP lab tem hoje 5 arquivos de teste e 39 testes unitários passando,
conforme histórico da release `0.6.3`.

| Arquivo | Quantidade | Cobertura principal |
|---|---:|---|
| `UniversalOrgModelsTest.kt` | 11 | Hierarquia ICI/GEDSI/COSI/SOC, separação N1, códigos N1, `ScheduleUiConfig`, `formatMemberWithRole()`. |
| `ScheduleRulesTest.kt` | 6 | Resumo semanal, descanso menor que 11h, regra 6x1, inconsistências, turno indefinido. |
| `LabWorkbookParserTest.kt` | 8 | Parser SOC do lab alinhado ao oficial: abas, ranges fixos, separadores, datas inválidas, ano bissexto, labels. |
| `PlantaoWorkbookParserTest.kt` | 7 | Parser Plantão COSI: cabeçalhos oficiais, data/hora, linha incompleta, fim <= início, ordenação, linhas vazias. |
| `MockRepositoriesTest.kt` | 7 | Repositórios mock de escala, membros, equipe, plantão, trocas, sessão e cache local. |

Total:

```text
11 + 6 + 8 + 7 + 7 = 39 testes
```

## 3. Testes de parser SOC

Cobertura existente em `LabWorkbookParserTest.kt`:

- nomes de abas comparados ignorando caixa e acentos;
- range fixo de colunas da aba `Escalistas`;
- range fixo de linhas da aba `Escala`;
- rejeição de datas inválidas como `31/02`;
- aceitação de `29/02` apenas em ano bissexto;
- assimetria de separadores entre localizar colaborador e extrair equipe;
- labels compatíveis com o parser oficial, como `Banco de horas`,
  `Folga aniversário` e `Folga / DF`;
- inconsistência quando há trabalho sem turno localizado.

Critérios futuros para parser SOC:

- não adaptar o parser SOC para interpretar códigos N1;
- manter testes de ranges fixos antes de qualquer refatoração;
- adicionar casos reais novos somente como regressão controlada;
- comparar preview contra planilha real antes de publicar.

## 4. Testes de parser Plantão COSI

Cobertura existente em `PlantaoWorkbookParserTest.kt`:

- cabeçalhos `Plantonista Segurança`, `Data Início`, `Data Fim`;
- data/hora com e sem hífen entre data e hora;
- linha incompleta gerando warning;
- fim menor ou igual ao início sendo ignorado;
- mensagem oficial quando nada é encontrado;
- ordenação por início e nome;
- linhas vazias ignoradas sem warning.

Critérios futuros:

- preservar `oncall_periods`/`oncall_assignments`;
- não converter plantão em `schedule_assignments`;
- testar timezone/formato de data antes de qualquer leitura real universal;
- validar plantão por equipe quando 12j generalizar Plantão COSI.

## 5. Testes de parser N1 futuro

O parser N1 ainda não existe. Quando a FASE 12f for implementada, os testes
mínimos devem cobrir:

| Tema | Critério mínimo |
|---|---|
| Abas mensais | Detectar abas como `Janeiro_25` e ignorar auxiliares quando apropriado. |
| Matriz | Ler linhas de colaboradores e colunas de dias do mês. |
| Subgrupos | Ignorar separadores/linhas em branco sem perder colaboradores. |
| Datas | Aceitar número serial Excel e texto quando o layout permitir. |
| Ano | Inferir ano pelo nome da aba/período selecionado, sem hardcode. |
| Ano bissexto | Aceitar 29/02 só em ano bissexto. |
| Datas inválidas | Rejeitar datas impossíveis com warning/erro. |
| Códigos | Resolver `activity_codes` por `teamId` + `scheduleProfileId` + `code`. |
| Exclusividade | Bloquear `M1`/`M2`/`M3`/`M4`/`E`/`G`/`T`/`F`/`X`/`AUS` fora do N1. |
| Contagem de trabalho | Usar `activityCode.countsAsWork`, não enum global. |

O teste N1 não deve depender de Firestore de produção. Deve usar workbook
fixture local ou estrutura sintética equivalente, com dados anonimizados
quando necessário.

## 6. Testes de modelos universais

Cobertura existente em `UniversalOrgModelsTest.kt`:

- ICI/GEDSI/COSI/SOC representados como hierarquia;
- N1 sem relação hierárquica com COSI;
- membership ligando membro a equipe;
- `ScheduleUiConfig` habilitando card de atividade no N1;
- SOC e Administrativo sem card de atividade;
- `M1`-`M4` associados somente ao perfil N1;
- `M1`/`M2`/`M3`/`M4`/`E`/`G`/`T`/`F`/`X`/`AUS` fora do perfil SOC;
- `formatMemberWithRole()` mostrando ou escondendo cargo.

Lacunas quando o schema universal virar Firestore real:

- validação de `OrgUnitType.SUPERVISION`;
- integridade entre `teams.orgUnitId` e `org_units`;
- unicidade lógica de `(teamId, scheduleProfileId, code)`;
- `member_team_memberships` com vigência e múltiplos vínculos ativos;
- leitura de `dashboard_permissions` por escopo;
- mapeamento entre `shift_templates` e a coleção real `shift_definitions`;
- serialização/deserialização real de documentos Firestore.

## 7. Testes de regras de escala

Cobertura existente em `ScheduleRulesTest.kt`:

- resumo semanal conta dias trabalhados, folgas e horas;
- descanso menor que 11h gera alerta crítico;
- sequência acima de 6 dias trabalhados gera alerta crítico;
- inconsistência de escala gera alerta de atenção;
- turno indefinido gera alerta informativo;
- entrada vazia não gera alertas.

Critérios futuros:

- SOC usa turnos e horários reais;
- N1 usa `activity_codes.countsAsWork`;
- 12x36 não deve reaproveitar limite 6x1 sem regra de perfil;
- horário comercial deve considerar dias úteis, feriados e intervalo quando
  existirem dados;
- alertas devem indicar equipe/perfil/período de origem.

## 8. Testes de update APK

A FASE 12a-2 corrigiu crash real de `OutOfMemoryError` no download de
atualização do Escala ICI.

Validação feita na época:

- bug reproduzido no emulador com logcat;
- causa confirmada: APK de aproximadamente 66 MB carregado inteiro em
  `ByteArray`;
- correção: download em streaming direto para arquivo;
- `catch (Throwable)` usado para não derrubar processo em falhas graves;
- fluxo corrigido abriu o instalador real do Android.

Lacuna atual:

- ainda não existem testes automatizados que simulem download grande de APK;
- a cobertura é manual/emulador/logcat;
- uma fase futura pode criar teste instrumental ou fake de downloader para
  garantir que arquivos grandes nunca sejam carregados inteiros em memória.

## 9. Testes Android

Validações Android usadas em fases anteriores:

- build debug/release quando a fase exigia;
- instalação com `adb install -r`;
- abertura por `adb shell am start`;
- reprodução de crash com logcat;
- inspeção de diálogo real de atualização;
- validação visual no emulador;
- testes unitários via Gradle quando a fase alterava código.

Checklist mínimo para fases Android futuras:

```text
assembleDebug
testDebugUnitTest
instalar no emulador/celular
abrir app
validar fluxo afetado
capturar logcat se houver erro
confirmar git diff esperado
```

Para tarefas spec-only, como esta, não se deve gerar APK nem rodar Gradle.

## 10. Testes PWA/Web

Validações Web/Wasm usadas em fases anteriores:

- `wasmJsBrowserDevelopmentRun` para dev server local;
- abertura em `http://localhost:8080/`;
- Chromium headless via Playwright;
- validação de popup OAuth Dropbox;
- confirmação de parâmetros de OAuth e callback;
- testes de build/distribution quando a fase exigia.

Checklist mínimo para fases PWA futuras:

```text
wasmJsBrowserDevelopmentRun
abrir navegador real ou Chromium headless
validar navegação principal
validar importação XLS Web quando afetada
validar fluxo OAuth quando afetado
validar service worker/PWA quando afetado
```

MSAL Web ainda não existe. Qualquer teste de OAuth Microsoft depende de
redirect URI Web real aprovada no Entra admin center.

## 11. Testes de cache/offline

Lacuna atual:

- ainda não existem testes automatizados de cache/offline universal;
- fallback local/importado existe como conceito e fluxo, mas o cache
  universal por `memberId` + `teamId` + `scheduleProfileId` + `periodId`
  ainda não foi implementado de verdade.

Quando o fallback local universal existir, testar:

- carregar Firestore e salvar cache;
- abrir sem rede e ler cache correto;
- trocar equipe sem misturar dados;
- invalidar cache por período/perfil;
- preservar XLS local/importado quando Firestore falhar;
- não armazenar tokens junto dos dados da escala.

## 12. Testes de Firestore

Ainda não existem testes de Firestore universal.

Critérios obrigatórios para a fase de conexão real:

- usar projeto Firebase de teste ou emulador local;
- nunca testar contra produção;
- carregar seeds mínimos de `organizations`, `org_units`, `teams`,
  `members`, `member_team_memberships`, `roles`, `schedule_profiles`,
  `activity_codes`, `schedule_periods` e `schedule_assignments`;
- testar SOC e N1 separados;
- testar que códigos N1 não aparecem no SOC;
- testar que rascunhos `active = false` não aparecem para usuário comum;
- testar fallback quando Firestore falha;
- testar serialização de campos opcionais/legados.

Publicar Firestore Rules reais é ponto de parada humana.

## 13. Testes de dashboard

Ainda não existem testes do dashboard universal no schema da spec 35.

Quando o dashboard for generalizado, testar:

- CRUD de `organizations` e `org_units`;
- impedir N1 sob GEDSI/COSI;
- CRUD de equipes, membros, cargos e memberships;
- cadastro de `schedule_profiles`;
- cadastro de `activity_codes` por equipe/perfil;
- unicidade de `(teamId, scheduleProfileId, code)`;
- preview antes de publicação;
- bloqueio de publicação com erro crítico;
- `dashboard_permissions` por escopo;
- auditoria em `schedule_change_events`.

Dashboard nunca deve ser testado contra produção real sem aprovação explícita.

## 14. Checklist manual no celular

Roteiro recomendado para fases que afetam Android:

1. Instalar por cima da versão anterior, sem desinstalar.
2. Abrir app e confirmar nome visível **Escala ICI**.
3. Entrar pelo fluxo válido da fase.
4. Conferir aba Hoje: próximo turno/atividade, resumo, eventos e pausa.
5. Conferir aba Escala: calendário e quem trabalha no dia.
6. Conferir Plantão quando a fase afetar sobreaviso.
7. Conferir Perfil: versão, armazenamento local e update.
8. Testar importação XLS quando parser ou fallback for alterado.
9. Testar atualização de APK quando release/update for alterado.
10. Capturar logcat se houver crash, travamento ou comportamento divergente.

## 15. Checklist manual no navegador

Roteiro recomendado para fases que afetam Web/PWA:

1. Rodar dev server Web/Wasm.
2. Abrir em Chromium/Chrome/Edge.
3. Confirmar título/manifest como **Escala ICI**.
4. Validar navegação Hoje, Escala, Importar, Alertas, Perfil e Plantão.
5. Testar importação XLS Web quando aplicável.
6. Testar OAuth Dropbox/MSAL somente quando a fase for de autenticação.
7. Recarregar página para verificar persistência básica.
8. Testar instalação PWA quando manifest/service worker forem alterados.
9. Conferir console do navegador sem erro crítico.

## 16. Critérios para concluir uma fase

Uma fase só deve ser considerada concluída quando:

| Critério | Exigência |
|---|---|
| Escopo | A mudança feita corresponde ao pedido da fase. |
| Build | Alvos afetados compilam. Para KMP com app e Web, Android e Web/Wasm devem ser considerados quando a fase toca código compartilhado. |
| Testes | Testes relevantes passam; novos testes cobrem comportamento novo de risco. |
| Manual | Fluxo principal afetado foi validado manualmente quando houver UI/plataforma. |
| Dados | Nenhum dado real de produção foi usado indevidamente. |
| Compatibilidade | `EscalaSOC` não foi quebrado nem alterado sem autorização. |
| Diff | `git diff` mostra somente arquivos esperados. |
| Release | `versionCode`, APK e Dropbox só mudam quando a fase é release. |
| Documentação | Lacunas e pendências externas ficam registradas. |

## 17. Checklist de validação

- [ ] O documento lista os 5 arquivos de teste reais do KMP lab.
- [ ] O documento registra os 39 testes atuais.
- [ ] Parser SOC, Plantão e N1 futuro têm critérios de teste.
- [ ] Modelos universais e lacunas Firestore estão documentados.
- [ ] Descanso mínimo de 11h e regra 6x1 aparecem nos testes de regras.
- [ ] O crash de `OutOfMemoryError` da FASE 12a-2 está documentado.
- [ ] A lacuna de teste automatizado para download grande está explícita.
- [ ] Testes Android com emulador/adb/logcat estão descritos.
- [ ] Testes PWA/Web com dev server e Playwright estão descritos.
- [ ] Cache/offline, Firestore e dashboard aparecem como lacunas futuras.
- [ ] Há checklist manual no celular.
- [ ] Há checklist manual no navegador.
- [ ] Há critérios objetivos para concluir uma fase.
- [ ] O documento não afirma que Firestore/dashboard universal já têm testes reais.

# 42 — EscalaICI: Migração controlada do EscalaSOC para o Escala ICI

**Fase:** planejamento de migração — spec-only.
**Status:** PROPOSTA. Nenhum código Kotlin, Gradle, Firebase Rules,
dashboard, parser, script de release, APK, MSAL ou dado real é alterado por
este documento.

Este spec fecha a visão de transição entre o app Android antigo/oficial
`EscalaSOC` e o app novo **Escala ICI** (`EscalaICI-KMP-Lab`, Kotlin
Multiplatform + Compose + PWA), mantendo a regra de ouro da série 34-41:
**estender, nunca substituir abruptamente**.

## 1. Objetivo

Definir como o `EscalaSOC` deve continuar funcionando enquanto o **Escala ICI**
evolui em paralelo até atingir paridade funcional, autenticação real, leitura
real de dados e suporte universal a múltiplos setores.

A migração não é um evento único. Ela deve acontecer por fases verificáveis,
com grupos pequenos de usuários, rollback claro e preservação dos dados reais
de produção.

## 2. Estado real hoje

| Item | Estado atual |
|---|---|
| `EscalaSOC` | App Android antigo/oficial do SOC, Kotlin puro, em produção. |
| Escala ICI | App novo no repositório `EscalaICI-KMP-Lab`, Android + Web/Wasm/PWA. |
| Nome visível do app novo | `Escala ICI`, sem "KMP", "mock" ou "laboratório" em texto de UI. |
| `applicationId` do app novo | `br.com.leorvergani.escalaici.kmp.lab`. |
| Versão atual do app novo | `versionCode 13`, `versionName 0.6.3`. |
| Testes atuais do app novo | 39 testes passando no KMP lab. |
| Firestore universal no app novo | Ainda não conectado como fonte real. |
| MSAL real no app novo | Ainda não portado. |
| Dashboard universal | Ainda não implementado. |

O `EscalaSOC` continua sendo o app oficial em uso enquanto o Escala ICI não
cumprir os critérios de substituição definidos neste documento.

## 3. Princípios de migração

1. **O `EscalaSOC` não é desligado abruptamente.** Ele continua instalável,
   atualizável e funcional durante toda a transição.
2. **O Escala ICI evolui em paralelo.** Cada funcionalidade é portada,
   validada e liberada por fase.
3. **Dados de produção são preservados.** Coleções reais já usadas pelo
   `EscalaSOC` continuam existindo.
4. **Compatibilidade vem antes da limpeza.** Campos e coleções legadas só
   podem ser removidos depois de fase própria e aprovação explícita.
5. **Fallback local/importado continua existindo no Escala ICI.** A leitura
   universal do Firestore não pode apagar os fluxos já validados.
6. **Ninguém decide identidade final automaticamente.** Nome de pacote,
   ícone definitivo, keystore e abandono do sufixo `kmp.lab` exigem aprovação
   explícita do usuário.

## 4. O que continua igual no EscalaSOC

Durante a migração, o `EscalaSOC` deve continuar:

- lendo os dados reais que já lê hoje;
- usando seu pacote, keystore, processo de release e campos próprios do
  `version.json`;
- usando seus parsers oficiais de SOC e Plantão COSI;
- mantendo login MSAL real já existente;
- funcionando mesmo que o Escala ICI tenha uma falha, rollback ou fase
  incompleta.

Nenhuma fase desta série autoriza alterar código do `EscalaSOC` por efeito
colateral. Se algum ajuste nele for necessário no futuro, deve ser uma tarefa
separada, explicitamente aprovada.

## 5. Evolução paralela do Escala ICI

O Escala ICI deve ganhar funcionalidade por camadas:

```text
modelos universais puros
-> dashboard universal de cadastro
-> importadores novos com preview
-> Firestore universal seguro/dev
-> leitura Firestore universal no app
-> cards configuráveis reais
-> MSAL real
-> permissões reais
-> beta interno
-> MVP oficial
```

Essa ordem permite validar uma capacidade antes de depender dela em produção.
O app novo pode ter funcionalidades universais que o app antigo nunca terá,
como múltiplos setores, múltiplas equipes por usuário e perfis por código,
mas isso só pode substituir o fluxo antigo depois de paridade mínima.

## 6. Migração funcional item a item

| Funcionalidade | Estado no `EscalaSOC` | Estado no Escala ICI hoje | Direção de migração |
|---|---|---|---|
| Parser SOC | Oficial, real, em produção. | Já portado no KMP lab como parser semântico compartilhado (`LabWorkbookParser.kt`), alinhado por testes ao parser oficial, mas não substitui o parser do app antigo. | Manter os dois até o Escala ICI ler/publicar com segurança. |
| Parser Plantão COSI | Oficial, real, em produção. | Já portado no KMP lab (`PlantaoWorkbookParser.kt`) com testes. | Generalizar no futuro para `oncall_periods`/`oncall_assignments` por qualquer equipe, sem fundir com escala diária. |
| Parser N1 | Não existe no `EscalaSOC`. | Ainda não portado. | Criar parser novo para `Escalas Equipe N1.xls`, sem alterar parsers SOC/Plantão. |
| MSAL | Real no `EscalaSOC`. | Ainda não portado no KMP lab; login atual é de teste. | Implementar MSAL Android/Web em fase própria, dependendo de ação manual no Entra admin center. |
| Firestore real | Real no `EscalaSOC`, com coleções já existentes. | Ainda não conectado ao schema universal. | Ligar primeiro em projeto de teste/emulador; depois leitura segura no app, preservando fallback. |
| Dashboard | Existe dashboard React legado auditado, mas não universal. | Dashboard universal ainda não portado. | Generalizar cadastro, perfis, códigos, importação, preview e permissões conforme specs 36/39. |
| Notificações | Existem conceitos/telas no ecossistema atual, conforme app antigo e UI do lab. | Ainda não há notificação real universal por plataforma. | Implementar por fase, separando Android, PWA e permissões de navegador. |
| Scripts automáticos de upload do `EscalaSOC` | Pertencem ao app antigo. | Não devem ter equivalente automático para o Escala ICI. | Escala ICI mantém upload manual via Dropbox, conforme spec 41. |

## 7. Compatibilidade de dados

Quando o Escala ICI passar a ler Firestore real, a regra deve ser:

- coleções reais existentes continuam existindo;
- campos novos são opcionais e aditivos;
- dados legados continuam preenchidos enquanto o `EscalaSOC` depender deles;
- `members.teamId` pode continuar como atalho/legado;
- `shift_definitions` não é renomeada silenciosamente para
  `shift_templates`;
- `schedule_assignments.shiftId` continua existindo para SOC;
- `schedule_assignments.activityCodeId` entra como campo novo para perfis por
  código, como N1;
- `oncall_periods` e `oncall_assignments` continuam separados de escala
  diária.

Durante a transição, os dois apps podem ler os mesmos dados reais quando o
Escala ICI estiver autorizado a isso. O app novo nunca deve gravar ou migrar
produção sem fase segura/dev, validação e aprovação explícita.

## 8. Critérios para substituir por grupo

O Escala ICI só pode começar a substituir o `EscalaSOC` para um grupo real de
usuários quando todos os critérios aplicáveis estiverem cumpridos:

| Critério | Exigência mínima |
|---|---|
| Paridade funcional | O grupo consegue fazer no Escala ICI tudo que fazia no `EscalaSOC` para sua escala. |
| MSAL real | Login corporativo real funcionando no alvo da fase, sem remover fallback autorizado. |
| Firestore real | Leitura real dos dados corretos da equipe/perfil, sem depender de mock como fonte principal. |
| Dados consistentes | Mesmos períodos, membros, turnos/plantões e alertas esperados no app antigo. |
| Testes automatizados | Testes unitários relevantes passando; parser/regra/modelo cobertos para a fase. |
| Teste manual | Roteiro em celular real/emulador e navegador, quando PWA entrar no escopo. |
| Piloto controlado | Grupo pequeno usando por período combinado antes de ampliar. |
| Estabilidade | Mínimo recomendado de 2 semanas sem incidente crítico; para SOC, idealmente cobrir um ciclo 26→25 antes de substituir todo o time. |
| Rollback validado | Usuários conseguem voltar ao `EscalaSOC` sem perda de dados. |

Para equipes novas, como N1, o critério não é "paridade com `EscalaSOC`" e sim
paridade com o processo operacional real da equipe: planilha, preview,
publicação, leitura, cargos, códigos e regras validadas com responsáveis.

## 9. Substituição gradual

Sequência recomendada:

1. Validar Escala ICI com dados locais/importados.
2. Ligar Firestore universal em ambiente seguro/dev.
3. Testar leitura de uma equipe sem afetar produção.
4. Liberar piloto interno para 1 equipe ou subgrupo.
5. Comparar resultados com o app antigo/processo vigente.
6. Ampliar para mais usuários da mesma equipe.
7. Só depois avaliar substituição completa daquele grupo.

O `EscalaSOC` continua instalado e disponível até o fim do processo. Mesmo
quando uma equipe adotar o Escala ICI como principal, o app antigo permanece
como rollback enquanto houver risco operacional.

## 10. Riscos principais

| Risco | Impacto | Mitigação |
|---|---|---|
| Perda de dados locais | Usuário perde cache, escala importada ou estado de sessão. | Não trocar `applicationId`/keystore sem plano; preservar fallback; testar update in-place. |
| Usuários confusos com dois apps | Uso do app errado durante piloto. | Comunicação clara: `EscalaSOC` é antigo/oficial; `Escala ICI` é o novo app em migração. |
| Divergência de versão | Um app mostra dado diferente do outro. | Comparar períodos, versão de parser, `source_files` e `import_jobs`. |
| Regressão funcional | Escala ICI perde comportamento que o `EscalaSOC` já tinha. | Checklist de paridade, testes e piloto controlado. |
| Escrita indevida em produção | Dados reais alterados por fase incompleta. | Usar projeto Firebase de teste/emulador antes de produção; nunca testar contra produção. |
| Códigos N1 vazando para SOC | UI ou importador mostra `M1`/`AUS` fora do N1. | Filtrar sempre por `teamId` + `scheduleProfileId`; testar exclusividade. |
| Identidade técnica alterada | Update in-place quebra e usuários precisam reinstalar. | Não alterar `applicationId`, keystore ou nome de pacote sem aprovação explícita. |

## 11. Plano de rollback

Se o Escala ICI tiver problema sério em produção:

1. Pausar ampliação do piloto.
2. Orientar usuários afetados a voltar para o `EscalaSOC`.
3. Manter dados reais intocados; não rodar migração corretiva apressada.
4. Desativar apenas a feature nova, quando houver flag/configuração segura.
5. Preservar logs, `source_files`, `import_jobs` e evidências do erro.
6. Corrigir em ambiente seguro.
7. Revalidar com o mesmo checklist antes de retomar.

Rollback só funciona porque o `EscalaSOC` não foi desligado. Por isso nenhuma
fase deve remover app antigo, dados antigos ou processo antigo antes de uma
decisão humana explícita.

## 12. O que nunca deve ser apagado sem confirmação explícita

Não apagar, recriar ou substituir sem autorização clara do usuário:

- dados reais de produção no Firestore;
- coleções reais atuais (`teams`, `members`, `work_patterns`,
  `shift_definitions`, `schedule_periods`, `schedule_assignments`,
  `oncall_periods`, `oncall_assignments`, `source_files`, `import_jobs`);
- o repositório/app `EscalaSOC`;
- keystore do `EscalaSOC`;
- keystore `escalaici-kmp-lab.jks`;
- `keystore.properties` e senhas;
- backups de planilhas, APKs e `version.json`;
- scripts de release existentes;
- campos `version*` do `EscalaSOC` e campos `kmp*` do Escala ICI;
- `applicationId` do Escala ICI;
- redirect URIs MSAL cadastradas ou documentadas.

## 13. Pontos de parada humana

Uma sessão futura deve parar e pedir ajuda quando a migração exigir:

- alterar `applicationId`, nome de pacote, ícone definitivo ou keystore;
- entrar no Entra admin center;
- cadastrar redirect URI;
- entrar no Firebase Console;
- publicar Firestore Rules;
- tocar dados reais de produção;
- pedir senha de keystore, token Dropbox, conta Microsoft ou credencial;
- escolher grupo real de piloto;
- decidir que o `EscalaSOC` pode ser removido, escondido ou abandonado;
- alterar processo de release/upload manual do Escala ICI.

## 14. Checklist de validação

- [ ] O documento afirma que o `EscalaSOC` continua existindo e funcionando.
- [ ] O documento não autoriza alterar código do app antigo.
- [ ] O Escala ICI é tratado como app novo em migração gradual.
- [ ] A tabela de funcionalidades separa o que já foi portado, o que falta e o que não deve ter equivalente automático.
- [ ] Parser SOC e parser Plantão aparecem como já portados no KMP lab.
- [ ] MSAL, Firestore real, dashboard universal e notificações reais aparecem como ainda não portados.
- [ ] Dados reais do Firestore são preservados e compatíveis durante a transição.
- [ ] Os critérios de substituição por grupo são objetivos.
- [ ] Há plano de rollback para voltar ao `EscalaSOC`.
- [ ] O texto lista o que nunca deve ser apagado sem confirmação explícita.
- [ ] Nenhuma decisão de identidade final de produto/pacote foi tomada.

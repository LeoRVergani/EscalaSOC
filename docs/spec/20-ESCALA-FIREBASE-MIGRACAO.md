# Migração da Escala para Firebase

> Este documento é **spec-only**. Nenhuma fase aqui descrita autoriza mudança de código, remoção de fluxo existente ou publicação de build. Serve para alinhar a arquitetura antes de qualquer implementação.

## 1. Por que migrar

Hoje a escala oficial vive numa planilha Excel (`.xls`), buscada por dois caminhos independentes (Dropbox público e OneDrive/SharePoint via Graph, fluxo ADM) e interpretada em tempo real pelo `ScaleWorkbookParser` (ver `docs/spec/04-PARSER-ESCALA.md` e `docs/spec/05-ONEDRIVE-DROPBOX-ADM.md`). Esse desenho tem custos que já apareceram na prática:

- **Fragilidade de origem**: o Graph precisa de uma cascata de 10 estratégias de busca (`MicrosoftGraphClient.searchScaleFiles`) para achar o arquivo certo em SharePoint/OneDrive; o login "Conta corporativa" chegou a ficar bloqueado por escopo de admin consent excessivo (`Sites.Read.All`), corrigido recentemente reduzindo para `User.Read` só para identidade — mas o fluxo ADM continua dependente de localizar um arquivo por nome/pasta, o que é inerentemente instável.
- **Nenhuma atualização em tempo real**: qualquer mudança na escala exige gerar/publicar um novo `.xls` e cada aparelho baixar de novo; não há como o coordenador corrigir um turno pontual sem reprocessar a planilha inteira.
- **Sem multi-time real**: a planilha é um arquivo por time (ou um arquivo único hoje usado só pelo SOC); o app já tem multi-time desenhado no lado da troca de escala (`teams`, `docs/spec/19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md`), mas a leitura da escala oficial não acompanha isso.
- **Firestore já é infraestrutura provada no projeto**: a troca de escala já usa Firestore em produção, com dois repositórios (`FirestoreTeamRepository`, `FirestoreShiftSwapRepository`) rodando em aparelhos reais. Reaproveitar essa mesma infraestrutura para a escala oficial evita manter dois modelos de backend.

Objetivo desta migração: Firestore passa a ser a fonte de verdade da escala oficial. A planilha deixa de ser "a escala" e passa a ser **origem de importação e backup/histórico**.

## 2. Não-escopo desta fase (regras obrigatórias)

Esta spec **não** autoriza:

- apagar ou reescrever o parser atual (`ScaleWorkbookParser`, `ScaleParseResult`, `ShiftDay`, `ShiftType`);
- remover a importação manual de planilha (seletor de arquivo, botão "Procurar escalas");
- remover o download via Dropbox (`DropboxScaleRepository`);
- remover o fluxo ADM via OneDrive/Graph (`OneDriveScaleRepository`, `MicrosoftGraphClient`, `AdminOneDriveRepository`);
- alterar qualquer tela do app (`Hoje`, `Escala`, `Alertas`, `Perfil`) ou o comportamento hoje visível ao usuário.

Essas mudanças só acontecem em fases futuras, uma de cada vez, cada uma com aprovação e teste manual explícitos — seguindo o mesmo padrão já usado na série "Troca de Escala" (`docs/spec/10` a `19`).

## 3. Modelo de dados proposto

Todas as coleções novas seguem o padrão já estabelecido em `data/team/` e `data/swap/`: interface de repositório em Kotlin puro (`suspend fun ...: Result<T>`), implementação Firestore separada, mapper isolado (`toFirestoreMap()` / `toXOrNull()`), sem Room, sem DataStore — mesma convenção do resto do projeto.

### `teams`

Não é uma coleção nova. Reaproveita o `TeamConfig` que já existe para a troca de escala (`data/team/TeamModels.kt`, `FirestoreTeamRepository`). A escala oficial passa a referenciar `teamId` dessa mesma coleção — não cria um cadastro de times paralelo. Isso já cobre SOC, NOC e outros times futuros sem trabalho extra de modelagem.

### `scale_periods`

Um documento por período importado/publicado (tipicamente um mês) de um time.

```
teamId: String
periodStart: Timestamp (LocalDate)
periodEnd: Timestamp (LocalDate)
sourceFileId: String?      // referência a source_files, null se criado via dashboard
status: String             // RASCUNHO | PUBLICADO | ARQUIVADO
createdAt / updatedAt: Timestamp
createdBy / updatedBy: String  // e-mail
```

Equivalente Firestore de `periodStart`/`periodEnd` já presentes em `ScaleParseResult`.

### `scale_days`

Um documento por dia por colaborador (granularidade igual à de `ShiftDay`, hoje um item por dia no parser). Chave lógica: `teamId + periodId + date + collaboratorId`.

```
teamId: String
periodId: String
date: String (ISO-8601, LocalDate)
collaboratorId: String     // ver seção de identidade abaixo
type: String               // mesmo vocabulário de ShiftType: MANHA, TARDE, NOITE, MADRUGADA, FOLGA, FERIAS, BH, ANIVERSARIO, HORA_EXTRA, AFASTAMENTO, INCONSISTENCIA, INDEFINIDO
startTime / endTime: String?  // "HH:mm", só quando isWorkShift
crossesMidnight: Boolean
sourceStatus: String?       // código original da planilha, para auditoria (ex.: "DF", "X", "1"-"6")
notes: String?
teamMembers: List<String>   // outros nomes no mesmo turno, herdado do parser
isRealData: Boolean
```

Esse shape espelha `ShiftDay` (`domain/model/ShiftDay.kt`) quase campo a campo de propósito: a conversão planilha → Firestore vira um mapeamento direto, sem reinterpretar regra de negócio nova.

### `scale_members`

Cadastro dos colaboradores de um time, para dar identidade estável a `scale_days.collaboratorId` (hoje o parser só tem nome livre extraído da aba `Escalistas`).

```
teamId: String
collaboratorId: String     // slug estável, ex. nome normalizado sem acento/espaço
displayName: String        // nome como aparece na planilha
email: String?             // vínculo com identidade Microsoft, quando conhecido
active: Boolean
createdAt / updatedAt: Timestamp
```

Ponto em aberto (ver seção 10): hoje a troca de escala identifica pessoas por e-mail e a planilha identifica por nome livre. `scale_members` é o lugar para reconciliar isso, mas essa reconciliação não é resolvida nesta spec.

### `plantao_periods` / `plantao_shifts`

Equivalente a `scale_periods`/`scale_days`, mas para o relatório "Plantão COSI" (`PlantaoWorkbookParser`, `PlantaoData`, `PlantaoShift`), que já é hoje um parser totalmente separado do `ScaleWorkbookParser` (intervalos `LocalDateTime`, não dias). Mantém a mesma separação em Firestore: não faz sentido misturar com `scale_days`.

```
plantao_periods:
  teamId, periodStart, periodEnd, sourceFileId, status, createdAt/updatedAt, createdBy/updatedBy

plantao_shifts:
  teamId, periodId, plantonista, startDateTime, endDateTime, durationHours, source
```

### `source_files`

Registro de auditoria/backup de cada planilha importada — a planilha continua existindo, só deixa de ser lida ao vivo pelo app quando a fase 3 estiver pronta.

```
teamId: String
fileName: String
extension: String          // xls | xlsx
importedAt: Timestamp
importedBy: String         // e-mail de quem importou/publicou
periodStart / periodEnd: Timestamp
checksum: String           // hash do arquivo, para detectar reimportação do mesmo conteúdo
storageRef: String?        // caminho/URL do backup do arquivo original (Firebase Storage ou Dropbox), se guardado
parseWarnings: List<String>  // avisos do ScaleParseResult na importação
parseErrors: List<String>
```

`source_files` é o que garante o requisito "planilha como origem/importação e backup" — nada é apagado, cada importação fica rastreável e reversível.

## 4. Conversão planilha → dados estruturados

O importador **não reimplementa parsing**. Ele consome a saída que já existe:

1. Planilha chega por qualquer caminho atual (importação manual, Dropbox, OneDrive ADM);
2. `ScaleWorkbookParser.parse(...)` roda exatamente como hoje, produzindo `ScaleParseResult` + `List<ShiftDay>`;
3. Uma nova camada de importação (fase 2) traduz esse resultado em documentos `scale_periods` / `scale_days` / `scale_members` / `source_files`, escritos em lote (`WriteBatch`) no Firestore, com `teamId` explícito.

Isso mantém o parser como única fonte de verdade sobre "como ler uma planilha de escala" — o Firestore só recebe o que o parser já produz hoje, sem duplicar a lógica de leitura de células/abas/status.

## Fixtures locais de referência

Para as próximas fases de importação/conversão, usar como referência local:

- `/home/lvergani/Downloads/Escala-SOC-Controle-Julho.xls`
- `/home/lvergani/Downloads/Relatorio-PlantaoCOSI.xls`

Esses arquivos servem apenas como amostras locais para validar o importador. Não devem ser commitados no Git, não devem ser copiados para `docs/`, não devem ser incluídos no app e não devem ser enviados para o Firebase automaticamente nesta fase. Esta spec só referencia os caminhos.

## 5. App passando a ler do Firestore

Fase futura (fase 3): as telas que hoje consultam `ScaleSession`/`ScaleParseResult` diretamente passam a consultar um `ScaleRepository` (Firestore) para o período corrente, mantendo o mesmo formato de view-model (`ShiftDay`) para minimizar mudança de UI. `DayShiftsReader` (hoje usado por `TeamOnDutyCard` e `RequestSwapDialog`) é o ponto de integração natural — ele já isola "quem trabalha no dia X" e pode trocar de fonte (parser local → Firestore) sem propagar mudança para quem o consome.

Nenhuma tela muda nesta fase (spec). A troca de fonte de dados é o assunto da fase 3.

## 6. Dashboard futuro (coordenador/líder/supervisor)

Fora do escopo de código desta spec, mas modelado desde já: com a escala em Firestore, um coordenador/líder/supervisor autorizado (mesmo `approverEmails`/`adminEmails` já existentes em `TeamConfig`) poderia editar `scale_days` diretamente — trocar um turno pontual, corrigir uma folga — sem gerar uma planilha nova. Toda edição direta deveria, mesmo assim, gerar um registro equivalente em `source_files` (com `storageRef` nulo, mas `importedBy`/`importedAt` preenchidos) para manter histórico único, independente de a origem ser planilha ou edição manual.

Esse dashboard (web ou tela dentro do app) é a fase 5 do plano abaixo e será detalhado em spec própria quando chegar a vez, do mesmo jeito que a troca de escala ganhou specs dedicadas por assunto (`10` a `19`).

## 7. Multi-time (SOC, NOC e outros)

Toda coleção nova (`scale_periods`, `scale_days`, `scale_members`, `plantao_periods`, `plantao_shifts`, `source_files`) carrega `teamId`. Isso reaproveita o `teams` já existente e evita qualquer redesenho quando um segundo time (NOC, por exemplo) precisar de escala própria — é só um novo documento em `teams` mais os períodos/dias associados ao `teamId` correspondente, do mesmo jeito que a troca de escala já faz.

## 8. Fallback local/offline

Não existe Room nem DataStore no projeto hoje (ban explícito sem aprovação, `docs/spec/01`); o padrão local vigente é arquivo/SharedPreferences (`ScaleLocalStorage`, `ScalePreferences`). O fallback offline da escala em Firestore deve seguir a mesma convenção, não introduzir um banco novo:

- último `scale_days` lido com sucesso do Firestore é serializado em disco (JSON simples, mesmo padrão de `PlantaoLocalStorage`), por `teamId` + período;
- se o Firestore estiver inacessível (sem rede, erro), o app usa esse cache local em vez de travar a tela;
- o cache local da escala convive com o cache local da planilha atual (`ScaleLocalStorage`) — nenhum dos dois substitui o outro nesta fase.

Isso é o assunto da fase 4 do plano abaixo.

## 9. Compatibilidade com o parser atual

O parser (`docs/spec/04-PARSER-ESCALA.md`) continua sendo usado, sem alteração de contrato, em três papéis depois da migração completa:

1. importação manual (usuário escolhe arquivo) → gera `ScaleParseResult` → alimenta o importador Firestore;
2. fluxo ADM (OneDrive/Graph) → mesmo caminho, arquivo baixado é parseado normalmente;
3. Dropbox (download público) → mesmo caminho.

Ou seja, a migração muda **o que acontece depois do parser**, não o parser em si. Nenhuma mudança nesta spec toca `ScaleWorkbookParser`, `ShiftDay`, `ShiftType` ou `ScaleParseResult`.

## 10. Riscos e pontos em aberto

- **Regras do Firestore ainda em modo padrão/teste** (mesmo estado já registrado em `docs/ai-workflow/TROCA_ESCALA_PROGRESSO.md` para a troca de escala): antes de a escala oficial depender de Firestore como fonte de verdade, as regras de escrita precisam impedir que qualquer usuário edite `scale_days` livremente. Isso é pré-requisito da fase 5 (dashboard), não das fases 1–2.
- **Identidade do colaborador**: a planilha usa nome livre (`Escalistas`), a troca de escala usa e-mail. `scale_members.email` é o campo pensado para essa ponte, mas a reconciliação (quem é quem) não está resolvida aqui e pode exigir um passo manual de cadastro por time.
- **Custo de leitura**: se cada tela ler `scale_days` direto do Firestore sem cache por período, o volume de leituras cresce com o número de usuários. A fase 3 deve considerar cache em memória por período, não só o fallback offline da fase 4.
- **Consistência de versionamento**: `docs/spec/09-RELEASE-E-VERSIONAMENTO.md` registra `versionCode = 4` / `1.2.0`, desatualizado frente ao valor real do projeto (`versionCode = 21` / `1.13.1` após a correção de escopo do login). Não é escopo desta spec corrigir, mas fica registrado para não confundir quem ler os dois documentos.
- **Migração dos dados existentes**: a planilha do mês corrente do SOC precisa de uma importação inicial para popular `scale_periods`/`scale_days` pela primeira vez — isso é trabalho da fase 2, não desta spec.

## 11. Fases de migração

Cada fase é pequena, revisável isoladamente e não depende de "quebrar" a anterior. Nenhuma fase remove Dropbox, OneDrive ADM ou importação manual — essas só saem de cena (se um dia saírem) em uma fase explícita e futura, fora deste plano.

1. **Modelos e repositório Firebase da escala** — `ScaleModels.kt`/mapper/`ScaleRepository`/`FirestoreScaleRepository` para `scale_periods`/`scale_days`/`scale_members`/`source_files` (e equivalentes de plantão), sem nenhuma tela ou fluxo existente chamando isso ainda. Só código morto testável isoladamente, igual ao que já foi feito para `teams` e `shift_swap_requests`.
2. **Importador planilha → Firestore** — usa a saída do `ScaleWorkbookParser` já existente e escreve nas coleções da fase 1. Rodado manualmente ou pelo fluxo ADM, não pelo fluxo comum de importação do usuário. Ainda não é lido por nenhuma tela.
3. **Leitura da escala pelo app** — telas passam a consultar o `ScaleRepository` (Firestore) para o período corrente, com o parser/planilha como caminho de importação, não mais de leitura direta em tela.
4. **Fallback local/offline** — cache local do último `scale_days` lido com sucesso, para funcionar sem rede, seguindo o padrão de arquivo/SharedPreferences já usado no projeto.
5. **Dashboard/admin futuro** — tela (app ou web) para coordenador/líder/supervisor publicar e editar a escala diretamente no Firestore, com regras de acesso equivalentes às já pensadas para a troca de escala (`docs/spec/14-TROCA-DE-ESCALA-FIREBASE.md`, seção "Regras de acesso").

Cada fase acima deve virar, na hora de implementar, um prompt/spec própria e pequena — mesmo padrão usado na série "Troca de Escala" (`10` a `19`) — em vez de uma implementação única grande.

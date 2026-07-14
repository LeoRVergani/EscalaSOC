# 37 — EscalaICI Importadores Excel

**Fase:** 12f — spec-only, planejamento de parsers/importadores.
**Status:** PROPOSTA. Nenhum parser Kotlin, dashboard React, Gradle,
Firebase Rules, planilha real, script de release ou dado em produção é
alterado por este documento.

> Este documento detalha a parte de importação citada nas specs 34, 35 e 36.
> A regra central é: cada equipe/perfil aponta para uma estratégia de parser.
> Não existe um parser universal único capaz de interpretar todos os layouts
> sem configuração.

## 1. Objetivo

Documentar como o Escala ICI deve importar planilhas Excel de diferentes
equipes no futuro, preservando os parsers reais já existentes para SOC e
Plantão COSI e abrindo espaço para layouts novos como N1 matriz mensal por
códigos, 12x36 e segunda a sexta/horário comercial.

A saída dos parsers deve ser sempre normalizada para o schema universal da
spec 35:

- `source_files` registra o arquivo.
- `import_jobs` registra a execução.
- `schedule_periods` e `schedule_assignments` recebem escalas por dia.
- `oncall_periods` e `oncall_assignments` recebem plantões por intervalo.
- `activity_codes` é usado apenas quando o perfil trabalha por códigos.

## 2. Princípios

1. **Parser por layout, não parser global.** SOC, N1 e Plantão COSI têm
   estruturas diferentes e devem usar estratégias diferentes.
2. **Equipe e perfil vêm antes do parser.** O dashboard seleciona `teamId` e
   `scheduleProfileId`; só então escolhe a estratégia de leitura.
3. **Preview antes de publicar.** Importar não ativa escala automaticamente.
4. **O código original da planilha deve ser preservado.** Para matriz por
   códigos, gravar `activityCode` e resolver `activityCodeId`.
5. **Códigos N1 não são universais.** `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`,
   `F`, `X` e `AUS` pertencem ao N1 no contexto atual.
6. **Validações dependem do perfil.** Regra 6x1 e descanso mínimo de 11h só
   devem ser aplicadas quando o layout tem dados suficientes para isso.

## 3. Layouts conhecidos

| Layout | Estado | Estratégia sugerida | Saída |
|---|---|---|---|
| SOC 6x1 por turnos | Real no app oficial | `SOC_SHIFT_6X1` | `schedule_assignments` com `shiftId`/`shiftName`. |
| N1 matriz mensal por códigos | Ainda não implementado | `N1_CODE_MATRIX` | `schedule_assignments` com `activityCodeId`/`activityCode`. |
| Plantão COSI por intervalos | Real no app oficial | `COSI_ONCALL_INTERVAL` | `oncall_assignments` por intervalo. |
| 12x36 | Futuro, sem arquivo real | `TWELVE_BY_THIRTY_SIX` | Assignments alternando trabalho/folga conforme regra. |
| Segunda a sexta/horário comercial | Futuro, sem arquivo real | `BUSINESS_HOURS` | Assignments `BUSINESS_DAY` nos dias úteis. |

O campo sugerido para registrar isso em `import_jobs` é `layoutType`, já
previsto pela spec 35.

## 4. Parser SOC 6x1 por turnos

O parser real existe no app Android oficial:
`app/src/main/java/br/com/leorvergani/escalasoc/data/parser/ScaleWorkbookParser.kt`.

Características reais observadas no código:

| Item | Regra atual |
|---|---|
| Extensões | `.xls` com `HSSFWorkbook`; `.xlsx` tenta `XSSFWorkbook`, mas o próprio parser retorna aviso de suporte futuro em uma falha controlada. |
| Abas obrigatórias | `Escala` e `Escalistas`, comparadas por nome normalizado sem acento/espaço. |
| Aba `Escalistas` | Colaboradores lidos a partir da linha 3, coluna C (`rowIndex 2`, `cell 2`). |
| Status por data | Datas na linha 3 e colunas D até AG (`columnIndex 3..32`). |
| Aba `Escala` | Dias lidos em linhas fixas 3 até 32 (`rowIndex 2..31`). |
| Colunas de turno | C = Madrugada, D = Manhã, E = Tarde, F = Noite. |
| Observações | Coluna G pode virar `notes`. |
| Separadores de nomes | `/`, quebra de linha, vírgula e ponto e vírgula são tratados para localizar colaboradores. |
| Datas | Célula numérica formatada como data ou texto `dd/MM/yyyy`, `d/M/yyyy`, `dd/MM`, `d/M`. |
| Horários | Madrugada 01:00-07:00, Manhã 07:00-13:00, Tarde 13:00-19:00, Noite 19:00-01:00. |

O parser retorna `ScaleParseResult` com `fileName`, `periodStart`,
`periodEnd`, `sheetNames`, `collaborators`, `selectedCollaborator`, `days`,
`warnings`, `errors`, `hasEscalaSheet` e `hasEscalistasSheet`.

O conversor real `ScheduleImportConverter` já monta preview para todos os
colaboradores: faz uma leitura de descoberta, cria `members`, cria
`schedule_periods` com `active = false` e converte cada dia em
`schedule_assignments`.

Exemplo de assignment SOC gerado no modelo universal:

```json
{
  "teamId": "soc",
  "scheduleProfileId": "profile-soc-6x1-turnos",
  "assignmentType": "WORK_SHIFT",
  "shiftId": "MANHA",
  "shiftName": "Manhã",
  "activityCodeId": null,
  "activityCode": null,
  "startDateTime": "2026-08-01T07:00:00",
  "endDateTime": "2026-08-01T13:00:00"
}
```

Este parser não deve ser adaptado para interpretar códigos N1. Ele é um
parser de escala SOC por turnos.

## 5. Parser N1 matriz mensal por códigos

Este parser ainda não existe no app oficial. A estrutura real da planilha
`Escalas Equipe N1.xls` foi documentada na spec 34, seção 3.2, e deve ser a
referência inicial quando a fase de código for autorizada.

Resumo do layout real observado:

- Uma aba por mês (`Janeiro_25`, `Fevereiro_25`, ..., `Janeiro_26`).
- Abas auxiliares, incluindo `Máscara`, que funciona como gabarito/legenda.
- Cada mês é uma matriz: linhas = colaboradores, colunas = dias do mês.
- Cada colaborador possui sequência, matrícula, nome completo e pausa
  individual antes das colunas de dias.
- Há subgrupos empilhados na mesma aba, separados por linhas em branco.
- As colunas de dia podem trazer datas em número serial Excel.
- Cada célula de dia contém um código.

Códigos conhecidos no contexto N1:

| Código | Significado conhecido ou pendente |
|---|---|
| `1` a `6` | Trabalha; sequência/grupo de rodízio, não turno SOC. |
| `X` | Férias. |
| `AUS` | Ausência. |
| `F` | Folga. |
| `M1`, `M2`, `M3`, `M4` | Atividades específicas do N1; labels finais pendentes de confirmação. |
| `E`, `G`, `T` | Códigos exclusivos do N1 no contexto atual; significado operacional deve ser confirmado antes do cadastro real. |

O parser N1 deve produzir um assignment por pessoa/data:

```json
{
  "teamId": "n1-service-desk",
  "periodId": "period-n1-2026-08",
  "scheduleProfileId": "profile-n1-matrix",
  "memberId": "tecnico-n1",
  "scaleName": "João Técnico",
  "date": "2026-08-01",
  "assignmentType": "WORK_SHIFT",
  "shiftId": null,
  "shiftName": null,
  "activityCodeId": "n1-m1",
  "activityCode": "M1",
  "note": "Código importado da matriz mensal N1"
}
```

Regra obrigatória: o parser N1 só pode resolver ou sugerir `activity_codes`
para `teamId = "n1-service-desk"` e `scheduleProfileId = "profile-n1-matrix"`.
Ele nunca deve criar, sugerir ou publicar `M1`, `M2`, `M3`, `M4`, `E`, `G`,
`T`, `F`, `X` ou `AUS` em SOC, COSI ou GEDSI.

## 6. Parser Plantão COSI por intervalos

O parser real existe no app Android oficial:
`app/src/main/java/br/com/leorvergani/escalasoc/data/parser/PlantaoWorkbookParser.kt`.

Características reais observadas no código:

| Item | Regra atual |
|---|---|
| Extensões | `.xls` com `HSSFWorkbook` e `.xlsx` com `XSSFWorkbook`. |
| Abas | Percorre todas as abas até encontrar cabeçalhos compatíveis. |
| Cabeçalho | Procura coluna com `plantonista`, coluna de início (`datainicio` ou `inicio`) e coluna de fim (`datafim` ou `fim`). |
| Linhas vazias | Ignoradas. |
| Linha incompleta | Gera warning e ignora. |
| Data final <= inicial | Gera warning e ignora. |
| Datas | Célula numérica Excel ou texto com regex `dd/MM/yyyy HH:mm` ou `dd/MM/yy HH:mm`, aceitando hífen entre data e hora. |
| Ordenação | Ordena por início e nome do plantonista. |

Plantão COSI não é uma escala diária 6x1. A saída correta é:

```json
{
  "teamId": "soc",
  "periodId": "oncall-period-cosi-2026-08",
  "memberId": "lvergani",
  "scaleName": "Leonardo",
  "startDateTime": "2026-08-03T18:00:00",
  "endDateTime": "2026-08-04T08:00:00",
  "label": "Plantão COSI",
  "active": false
}
```

O preview de plantão deve usar `oncall_periods` e `oncall_assignments`, não
`schedule_periods` e `schedule_assignments`.

## 7. Layout 12x36 futuro

Ainda não há arquivo de referência real para 12x36. Portanto, qualquer parser
12x36 deve começar como contrato de layout, não como tentativa de adivinhar
planilhas.

Quando surgir um arquivo real, o parser deve identificar:

- equipe e `scheduleProfileId`;
- período da escala;
- colaborador/matrícula/nome de escala;
- data ou sequência de datas;
- turno de 12 horas;
- alternância 12 trabalhadas / 36 de folga;
- exceções como férias, ausência, folga manual ou troca.

Saída esperada:

```json
{
  "teamId": "equipe-exemplo-12x36",
  "scheduleProfileId": "profile-equipe-12x36",
  "assignmentType": "WORK_SHIFT",
  "shiftId": "shift-12h",
  "startDateTime": "2026-08-01T07:00:00",
  "endDateTime": "2026-08-01T19:00:00"
}
```

Se o arquivo só trouxer a escala-base e não trouxer folgas materializadas, o
importador deve materializar os dias necessários para o período no preview,
marcando a origem como derivada da regra do perfil.

## 8. Layout segunda a sexta / horário comercial

Também não há arquivo de referência real para horário comercial. O perfil
universal já existe conceitualmente como `BUSINESS_HOURS`.

Quando houver arquivo real, o parser deve mapear:

- dias úteis aplicáveis;
- horário de início e fim;
- intervalo de almoço, quando informado;
- exceções por pessoa/data;
- feriados ou dias sem expediente, se o layout trouxer essa informação.

Saída esperada em dia útil:

```json
{
  "teamId": "administrativo-exemplo",
  "scheduleProfileId": "profile-administrativo-08-18",
  "assignmentType": "BUSINESS_DAY",
  "startDateTime": "2026-08-03T08:00:00",
  "endDateTime": "2026-08-03T18:00:00",
  "breakStartDateTime": "2026-08-03T12:00:00",
  "breakEndDateTime": "2026-08-03T14:00:00",
  "dailyHours": 8.0
}
```

Não criar coleção nova para esse layout. O perfil, os assignments e as regras
de negócio bastam.

## 9. Cadastro de layout por equipe

O dashboard universal deve cadastrar a estratégia de parser junto ao perfil
ou a uma configuração de importação do perfil.

Exemplo conceitual:

```json
{
  "teamId": "n1-service-desk",
  "scheduleProfileId": "profile-n1-matrix",
  "layoutType": "N1_CODE_MATRIX",
  "parserVersion": "n1-matrix-v1",
  "active": true
}
```

Essa configuração pode viver no próprio `schedule_profiles`, em uma subchave
futura de importação, ou em coleção auxiliar se a implementação justificar. A
spec 35 já prevê `import_jobs.layoutType`, mas não define uma coleção própria
para layouts. Não criar uma coleção nova sem uma fase específica.

Regra: o dashboard não deve decidir parser por nome do arquivo. O nome do
arquivo pode ajudar em warnings, mas a decisão principal vem de equipe/perfil.

## 10. Detecção de abas e colunas

Cada estratégia deve ter regras explícitas:

| Tema | Regra recomendada |
|---|---|
| Nome de aba | Comparar por chave normalizada sem acentos, caixa e espaços. |
| Aba obrigatória | Erro quando a aba central do layout não existir. |
| Aba auxiliar | Warning quando ausente, se o layout ainda puder ser lido. |
| Colunas fixas | Usar índices somente em layouts já conhecidos, como SOC atual. |
| Colunas por cabeçalho | Preferir cabeçalhos quando o layout varia, como Plantão COSI. |
| Datas de mês | Aceitar número serial Excel e texto formatado. |
| Linhas vazias | Ignorar quando forem separadores previstos pelo layout. |
| Rodapés/resumos | Detectar e ignorar linhas de totalização. |

Para N1, a detecção deve reconhecer abas mensais e ignorar abas auxiliares
como `On the Job - ATH`, `Controle Feriados`, `Avisos, Comunicação e Férias`,
`Troca de Pausa`, `Máscara`, `Verif. ago_set_out` e `Cronograma de
Treinamento`, exceto quando alguma delas for explicitamente usada como legenda.

## 11. Células vazias, nomes e datas

### 11.1 Células vazias

Célula vazia não deve significar sempre folga. A interpretação depende do
layout:

| Layout | Célula vazia |
|---|---|
| SOC aba `Escala` | Se não há nome em turno e status indica trabalho, gerar inconsistência. |
| SOC aba `Escalistas` | Status vazio pode virar indefinido se o colaborador também não aparece no turno. |
| N1 matriz | Pode significar ausência de lançamento, separador ou erro, conforme posição. Não converter automaticamente para `F`. |
| Plantão COSI | Linha totalmente vazia é ignorada; linha parcial gera warning. |

### 11.2 Nomes separados por `/`

O parser SOC real já trata nomes separados por `/`, quebra de linha, vírgula
e ponto e vírgula para localizar colaboradores dentro de uma célula de turno.
Esse comportamento deve ser preservado para layouts em que uma célula pode
conter mais de uma pessoa.

Para N1, a matriz tende a ter uma pessoa por linha; se algum layout futuro
trouxer múltiplos nomes na mesma célula, isso deve ser regra do layout, não
comportamento global.

### 11.3 Datas

Datas devem ser aceitas em duas formas:

- célula Excel numérica formatada como data;
- texto em formatos conhecidos do layout.

O parser SOC real usa `DateUtil.isCellDateFormatted` e também aceita texto
`dd/MM/yyyy`, `d/M/yyyy`, `dd/MM`, `d/M`. O parser Plantão COSI aceita número
Excel e texto com data/hora. Um parser futuro não deve depender de ano fixo
hardcoded; quando a data vier sem ano, o ano deve ser inferido do período
selecionado no dashboard ou do nome da aba, e mostrado no preview.

## 12. Preview antes de publicar

O preview é o limite entre "li o arquivo" e "publiquei uma escala".

Fluxo universal:

```text
arquivo Excel
-> parser do layout
-> preview normalizado
-> validações
-> source_files
-> import_jobs(PREVIEW_READY)
-> schedule_periods/schedule_assignments active=false
-> publicação manual
-> período active=true e import_jobs(PUBLISHED)
```

O app oficial já tem esse conceito:

- `ScheduleImportConverter` converte escala SOC em preview.
- `OnCallImportConverter` converte plantão em preview.
- `ScheduleImportPreviewWriter` grava `source_files`, `import_jobs`,
  período e assignments como rascunho.
- `SchedulePublishService` publica depois, ativando o período e marcando o
  job como `PUBLISHED`.

O dashboard universal deve expor essa mesma separação: usuário revisa
período, membros encontrados, assignments criados, códigos desconhecidos,
avisos, erros, alertas de 6x1/descanso e diferenças contra período ativo
antes de publicar.

## 13. Registro em `source_files` e `import_jobs`

Cada importação deve registrar o arquivo e a execução.

Exemplo `source_files`:

```json
{
  "id": "source-n1-agosto-2026",
  "teamId": "n1-service-desk",
  "fileName": "Escalas Equipe N1 - Agosto 2026.xls",
  "fileType": "SCALE",
  "storagePath": "imports/n1-service-desk/2026-08/escalas-equipe-n1.xls",
  "importedAt": "2026-07-31T20:00:00Z",
  "importedBy": "supervisor.sd@ici.curitiba.org.br",
  "parserVersion": "n1-matrix-v1",
  "checksum": "sha256:exemplo",
  "status": "PREVIEW_READY",
  "errors": [],
  "warnings": []
}
```

Exemplo `import_jobs`:

```json
{
  "id": "import-n1-agosto-2026",
  "teamId": "n1-service-desk",
  "scheduleProfileId": "profile-n1-matrix",
  "sourceFileId": "source-n1-agosto-2026",
  "importType": "SCALE",
  "layoutType": "N1_CODE_MATRIX",
  "startedAt": "2026-07-31T20:00:00Z",
  "finishedAt": "2026-07-31T20:12:00Z",
  "status": "PREVIEW_READY",
  "warnings": ["Linhas em branco ignoradas entre subgrupos"],
  "errors": [],
  "createdAssignmentsCount": 620,
  "createdBy": "supervisor.sd@ici.curitiba.org.br"
}
```

Quando publicar, `status` deve passar para `PUBLISHED`. Quando falhar, deve
passar para `FAILED` com mensagens suficientes para auditoria.

## 14. Validações de escala

As validações devem rodar no preview e bloquear publicação quando houver erro
crítico.

### 14.1 Descanso mínimo de 11h

O app oficial possui `GenerateScaleAlertsUseCase`, que calcula descanso entre
turnos trabalhados e gera alerta quando o intervalo é menor que 11h. O KMP lab
também possui `ScheduleAlertRules` com `MinimumRestMinutes = 11 * 60`.

Essa validação exige horários de início/fim. Ela se aplica diretamente a SOC,
12x36 e horário comercial quando os horários estiverem materializados. Para
N1, só deve rodar se o código ou o perfil permitir resolver horário real do
dia.

### 14.2 Regra 6x1

O app oficial alerta quando há sequência acima de 6 dias trabalhados. O KMP
lab também possui regra pura equivalente.

Para SOC, a regra usa turnos trabalhados. Para N1, a regra deve usar
`activity_codes.countsAsWork` para decidir se a célula conta como trabalho.
Para 12x36 e horário comercial, a regra pode não ser aplicável ou pode ter
outro limite; isso deve vir do `schedule_profile`, não de hardcode global.

### 14.3 Códigos desconhecidos

Em layout por códigos:

- se o código existe em `activity_codes` para o mesmo `teamId` e
  `scheduleProfileId`, resolver `activityCodeId`;
- se não existe, gerar erro ou warning conforme política do dashboard;
- não criar código automaticamente fora do perfil selecionado;
- nunca reaproveitar um código de outra equipe só porque o texto é igual.

## 15. Códigos N1 durante a importação

Regra rígida para N1:

```text
if code in ["M1", "M2", "M3", "M4", "E", "G", "T", "F", "X", "AUS"]:
    require teamId == "n1-service-desk"
    require scheduleProfileId == "profile-n1-matrix"
```

Na prática, a implementação futura deve evitar hardcode espalhado. A regra
pode viver em validação central de cadastro/importação, alimentada por uma
lista de códigos reservados do contexto atual. O efeito obrigatório é o mesmo:
esses códigos não podem aparecer em SOC/COSI/GEDSI.

Para números `1` a `6`, o parser N1 deve tratá-los como códigos do perfil N1,
não como turnos SOC. Eles podem mapear para `countsAsWork = true`, mas não
devem gerar `shiftId = "MANHA"` ou qualquer turno fixo.

## 16. Publicação

Publicar significa transformar preview aprovado em fonte ativa para o app:

- `schedule_periods.active = true` ou `oncall_periods.active = true`;
- outros períodos ativos da mesma equipe/perfil podem ser desativados conforme
  regra do produto;
- `publishedAt` e `publishedBy` são preenchidos;
- `import_jobs.status = "PUBLISHED"`;
- `source_files.status = "PUBLISHED"`, quando o repositório passar a manter
  esse estado;
- `schedule_change_events` recebe evento `PUBLISHED`.

Publicação não deve alterar a hierarquia organizacional nem cadastrar códigos
de outra equipe. Se o preview do N1 contém `M1`, a publicação continua limitada
a `teamId = "n1-service-desk"` e `scheduleProfileId = "profile-n1-matrix"`.

## 17. Lacunas conhecidas

- O parser N1 ainda não foi implementado.
- O significado exato de `M1`/`M2`/`M3`/`M4`, `E`, `G` e `T` precisa ser
  confirmado com o responsável do N1 antes de labels definitivos.
- Não há arquivo real para 12x36.
- Não há arquivo real para segunda a sexta/horário comercial.
- A spec 35 prevê `import_jobs.layoutType`, mas o modelo Kotlin real do app
  antigo ainda não tem esse campo.
- A coleção universal `shift_templates` ainda corresponde à coleção real
  `shift_definitions`; não renomear sem migração planejada.

## 18. Checklist de validação

- [ ] SOC continua usando `ScaleWorkbookParser.kt` como referência real.
- [ ] SOC lê abas `Escala` e `Escalistas`.
- [ ] SOC gera assignments com `shiftId`/`shiftName`, não `activityCodeId`.
- [ ] N1 é documentado como parser futuro, não implementado.
- [ ] N1 gera assignments com `activityCodeId`/`activityCode`.
- [ ] `M1`, `M2`, `M3`, `M4`, `E`, `G`, `T`, `F`, `X` e `AUS` ficam restritos ao N1.
- [ ] Plantão COSI continua separado em `oncall_periods`/`oncall_assignments`.
- [ ] 12x36 e horário comercial são futuros e dependem de arquivo real.
- [ ] Cada equipe/perfil aponta para uma estratégia de parser.
- [ ] Preview vem antes de publicação.
- [ ] `source_files` e `import_jobs` são registrados.
- [ ] Descanso mínimo de 11h é validado quando houver horários.
- [ ] Regra 6x1 usa turnos ou `countsAsWork`, conforme o perfil.
- [ ] Nenhum exemplo cadastra ou importa códigos N1 para SOC, GEDSI ou COSI.

# Parser da Escala

## Papel do parser

O parser converte a planilha de escala em `ScaleParseResult` e `ShiftDay`. Ele alimenta todas as telas, seleção de técnico, alertas, notificações, clima por dia, persistência local, importação Dropbox e fluxo ADM.

O parser é parte sensível e não deve ser alterado sem testes.

## Formato esperado

- Arquivo Excel `.xls` é o formato oficial atual.
- O validador aceita `.xls` e `.xlsx`, mas o fluxo real/testado do projeto é `.xls`.
- A planilha deve conter as abas:
  - `Escala`
  - `Escalistas`

## Nomes esperados

Arquivos relevantes:

- `Escala-SOC-Controle-Julho.xls`
- `Escala-SOC-Controle-Junho.xls`
- `Escala-SOC-Controle-Atual.xls`

No fluxo ADM, o padrão aceito para busca mensal é:

`Escala-SOC-Controle-{Mês}.xls`

Meses esperados:

- Janeiro
- Fevereiro
- Março
- Abril
- Maio
- Junho
- Julho
- Agosto
- Setembro
- Outubro
- Novembro
- Dezembro

## Turnos oficiais

Não alterar estes horários sem pedido explícito:

- Madrugada: 01:00-07:00
- Manhã: 07:00-13:00
- Tarde: 13:00-19:00
- Noite: 19:00-01:00

A Noite cruza meia-noite.

## Tipos principais

- Trabalho.
- Folga.
- Férias.
- BH.
- Afastamento.
- Inconsistência.

## Tipos/códigos atuais no código

- `MANHA`: código `M`, label `Manhã`, trabalho.
- `TARDE`: código `T`, label `Tarde`, trabalho.
- `NOITE`: código `N`, label `Noite`, trabalho, cruza meia-noite.
- `MADRUGADA`: código `Md`, label `Madrugada`, trabalho.
- `FOLGA`: código `F`, label `Folga`.
- `FERIAS`: código `X`, label `Férias`.
- `BH`: código `BH`, label `BH`.
- `ANIVERSARIO`: código `An`, label `Aniversário`.
- `HORA_EXTRA`: código `HE`, label `Hora extra`, trabalho.
- `AFASTAMENTO`: código `Af`, label `Afastamento`.
- `INCONSISTENCIA`: código `!`, label `Inconsistência`.
- `INDEFINIDO`: código `?`, label `Indefinido`.

## Mapeamentos de status atuais

- `DF`, `DU`, `FOLGA` -> Folga.
- `X` -> Férias.
- `BH` -> Banco de horas.
- `AN` -> Folga aniversário.
- `HE` -> Hora extra.
- `#` -> Afastamento.
- Status vazio ou desconhecido -> Indefinido.
- Status numérico `1` a `6` sem colaborador localizado no turno -> Inconsistência.

## Estrutura lida atualmente

- Aba `Escalistas` fornece colaboradores e status por data.
- Aba `Escala` fornece turnos por coluna.
- Colunas de turno atuais no parser:
  - Madrugada
  - Manhã
  - Tarde
  - Noite
- O parser normaliza nomes removendo acentos/espaços para comparar colaboradores e abas.
- O colaborador padrão de fallback no código atual é `lvergani`.

## Resultado do parser

O parser retorna:

- nome do arquivo;
- início e fim do período;
- abas encontradas;
- colaboradores;
- colaborador selecionado;
- lista de dias;
- avisos;
- erros;
- flags `hasEscalaSheet` e `hasEscalistasSheet`.

## Testes obrigatórios para mexer no parser

Antes de qualquer alteração futura no parser:

- ler esta spec;
- entender a planilha real em `referencias/escala-real/`;
- rodar testes unitários existentes;
- adicionar teste quando houver novo caso;
- rodar `./gradlew clean assembleDebug` quando houver alteração de código;
- validar importação manual e "Procurar escalas".

## FASE 7k-3 — período variável 26→25 (correção de bug)

O ciclo oficial da escala começa no dia 26 de um mês e termina no dia 25 do mês
seguinte. A duração real varia (28 a 31 dias) conforme os meses envolvidos —
não é sempre 30.

**Causa raiz encontrada:** `ScaleWorkbookParser.readScaleDays` iterava as linhas
da aba `Escala` num intervalo fixo `2..31` (30 linhas) e
`readStatusesByDate` iterava as colunas da aba `Escalistas` num intervalo fixo
`3..32` (30 colunas). Qualquer período com 31 dias (ex.: `26/07/2026 a
25/08/2026`) tinha o último dia cortado silenciosamente: o dia 31 nunca era
lido da aba `Escala`, e o status desse mesmo dia nunca era lido da aba
`Escalistas`. O resultado observado era período detectado
`2026-07-26 a 2026-08-24` com `30 dias` em vez de `2026-07-26 a 2026-08-25`
com `31 dias`.

**Correção:** os dois limites fixos foram trocados por limites dinâmicos
baseados no próprio arquivo (`2..lastRowNum` na aba Escala,
`3 until dateRow.lastCellNum` na aba Escalistas) — o mesmo padrão que já era
usado em `readCollaborators` e em `DayShiftsReader`. Nenhum limite fixo de 31
foi introduzido no lugar do de 30; o parser passa a respeitar exatamente as
datas presentes na planilha, cobrindo 28, 29, 30 ou 31 dias conforme o caso.

**Segundo problema, na propagação do estado:** mesmo com o parser corrigido,
Hoje e Escala podiam continuar mostrando o período antigo depois de uma
importação bem-sucedida, porque as duas telas leem
`LoggedScheduleSyncCoordinator.state.scale ?: ScaleSession.lastParseResult` —
e `state.scale` (usado pelo fluxo "Troca de escala" Microsoft/Firebase, ver
spec 31) permanecia com um valor antigo (do cache Firebase ou de um
`Modo Demo` anterior) mesmo depois de `ScaleSession` já ter sido atualizado
pela importação. Ver detalhe da correção em
`docs/spec/31-ANDROID-NOTIFICACOES-CACHE-SYNC.md`, seção "FASE 7k-3".

**Testes:** `ScaleWorkbookParserVariablePeriodTest.kt` cobre período de 31
dias (jul/ago 2026, com o último dia dependendo só do status na aba
Escalistas — exercita os dois limites corrigidos), fevereiro em ano comum (28
dias) e fevereiro em ano bissexto (29 dias). O teste de 30 dias com arquivo
real (`ScaleWorkbookParserReferenceTest`) continua passando sem alteração.

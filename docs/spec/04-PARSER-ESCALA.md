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

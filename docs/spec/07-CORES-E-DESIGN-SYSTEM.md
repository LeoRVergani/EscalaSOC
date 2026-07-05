# Cores e Design System

## Direção visual

O app usa uma estética premium escura, com base azul/ciano/roxo e acentos por turno.

Diretrizes:

- Manter paleta escura premium.
- Usar azul/ciano/roxo com moderação e contraste.
- Evitar verde neon.
- Evitar bordas exageradas.
- Evitar gradientes pesados em cards pequenos.
- Evitar redesenho global sem pedido explícito.
- Manter legibilidade em telas pequenas.
- Manter consistência entre cards, badges, calendário e legenda.

## Cores base atuais

Referência atual em `ui/theme/Color.kt`:

- Fundo principal: quase preto/azul escuro.
- Superfícies: azul petróleo escuro.
- Primário: azul.
- Secundário: azul claro.
- Texto principal: branco suave.
- Texto secundário: cinza azulado.
- Erro/crítico: vermelho.
- Atenção: laranja/amarelo.
- Sucesso/folga: verde.
- Info: azul.

## Cores recomendadas dos turnos

- Madrugada: índigo/roxo escuro.
- Manhã: amarelo claro/dourado suave.
- Tarde: laranja/âmbar.
- Noite: azul profundo.
- Folga: verde.
- Férias: teal/turquesa.
- BH: amarelo/dourado forte.
- Afastamento: cinza.
- Inconsistência: vermelho.

## Contrato calendário/legenda

Calendário e legenda devem usar as mesmas cores para o mesmo tipo de turno.

Não criar um mapa de cores separado para calendário sem atualizar a legenda e componentes de turno.

## Componentes visuais existentes

Preservar padrões atuais:

- cards escuros com bordas sutis;
- chips arredondados;
- badges de turno;
- ícones Material;
- gradientes apenas quando agregam hierarquia;
- bottom navigation escura com item selecionado em azul.

## Alertas

Manter severidades visualmente distintas:

- Crítico: vermelho.
- Atenção: laranja/amarelo.
- Info: azul.
- Inconsistência: roxo/vermelho conforme contexto visual.

## Restrições de alteração

- Não trocar a paleta inteira em tarefa funcional pequena.
- Não transformar cards pequenos em blocos com gradiente muito forte.
- Não aumentar bordas sem motivo.
- Não remover cores de turno.
- Não deixar calendário e legenda divergentes.

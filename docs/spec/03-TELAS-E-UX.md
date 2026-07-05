# Telas e UX

## Navegação principal

A navegação inferior deve manter exatamente estas abas:

- Hoje
- Escala
- Importar
- Alertas
- Perfil

## Tela Hoje

### Objetivo

Ser a tela principal de consulta rápida do próximo turno e do estado atual da escala.

### Principais cards

- Cabeçalho compacto com título do app, ícone de notificações e chip do técnico.
- Card hero do próximo turno.
- Resumo da semana.
- Eventos da escala.
- Pausas do próximo turno.
- Observações da escala.
- Resumo do período.

### Ações disponíveis

- Abrir seleção de técnico pelo chip quando há colaboradores.
- Ir para Importar quando não há escala processada.

### Dados exibidos

- Próximo turno.
- Horário.
- Data.
- Técnico/analista selecionado.
- Equipe do turno.
- Clima.
- Semana de referência.
- Próxima folga.
- Dias seguidos.
- Pausa configurada.
- Observações.
- Totais de trabalho, folga e horas.

### O que não deve ser removido

- CTA de importar escala quando não há dados.
- Chip do técnico.
- Card do próximo turno.
- Resumo da semana.
- Indicação de data fora do período.
- Clima quando disponível.
- Eventos/pausas/observações quando aplicáveis.

## Tela Escala

### Objetivo

Mostrar a escala em formato de calendário e permitir inspeção diária.

### Principais cards/áreas

- Cabeçalho.
- Título do período.
- Badge do técnico/dado real.
- Calendário do período.
- Botão "Ver legenda".
- Detalhe do dia selecionado.
- Card de clima do dia.
- Estado de demonstração quando não há escala importada.

### Ações disponíveis

- Selecionar um dia do calendário.
- Abrir legenda.
- Fechar legenda.

### Dados exibidos

- Período da escala.
- Código/cor do turno.
- Dia da semana.
- Data.
- Tipo/label do turno.
- Horário.
- Equipe.
- Status de origem.
- Observações.
- Clima.

### O que não deve ser removido

- Calendário.
- Legenda.
- Cores por turno.
- Detalhe do dia.
- Informação de equipe/status/observação.
- Estado de demonstração sem escala.

## Tela Importar

### Objetivo

Permitir entrada da escala no app por arquivo local ou escala publicada em nuvem.

### Principais cards

- Card "Arquivo local".
- Card "Escala analisada e salva".
- Seletor de técnico/colaborador.
- Card "Arquivo em nuvem".

### Ações disponíveis

- Escolher arquivo local pelo seletor Android.
- Escolher arquivo pelo seletor Android dentro do card de nuvem.
- Usar "Procurar escalas" para baixar do Dropbox.
- Selecionar técnico/analista.

### Dados exibidos

- Nome do arquivo.
- Tamanho.
- Caminho/cache salvo.
- Abas encontradas.
- Colaborador selecionado.
- Período detectado.
- Dias processados.
- Colaboradores encontrados.
- Avisos/erros do parser.

### O que não deve ser removido

- Importação manual.
- Botão "Escolher arquivo".
- Botão "Procurar escalas".
- Diagnóstico de abas `Escala` e `Escalistas`.
- Seletor de técnico.
- Mensagens de erro/sucesso.

## Tela Alertas

### Objetivo

Mostrar problemas e informações calculadas a partir da escala real selecionada.

### Principais cards

- Estado vazio/demonstração sem escala.
- Hero "Alertas da escala".
- Resumo por severidade.
- Filtros.
- Cards de alerta.

### Ações disponíveis

- Filtrar por Todos, Crítico, Atenção e Info.

### Dados exibidos

- Quantidade de alertas.
- Técnico.
- Período.
- Fonte do arquivo.
- Severidade.
- Mensagem formatada.
- Data relacionada.

### O que não deve ser removido

- Filtros por severidade.
- Contagem por severidade.
- Fonte da escala.
- Alerta de descanso menor que 11h.
- Alerta/regra 6x1.
- Alerta de inconsistência.

## Tela Perfil

### Objetivo

Centralizar perfil selecionado, administração da escala, notificações, pausas, armazenamento local e atualização do app.

### Principais cards

- Perfil selecionado.
- Seletor de colaborador.
- Resumo do perfil.
- Administração da escala.
- Notificações.
- Pausas.
- Armazenamento local.
- Aplicativo/atualização.

### Ações disponíveis

- Selecionar técnico.
- Entrar como ADM.
- Buscar escala no OneDrive ADM.
- Conectar Dropbox ADM.
- Publicar escala no Dropbox.
- Sair do modo ADM.
- Ativar/desativar notificações.
- Ajustar antecedência de notificações.
- Configurar pausas.
- Reprogramar notificações.
- Remover escala local.
- Atualizar aplicativo.

### Dados exibidos

- Técnico selecionado.
- Período.
- Arquivo.
- Trabalho/folga/horas.
- Alertas críticos.
- Estado ADM, OneDrive, Dropbox, mês atual, mês anterior, última busca e última publicação.
- Configurações de notificações e pausas.
- Dados do arquivo local.
- Versão atual do app.

### O que não deve ser removido

- Card ADM.
- Card de atualização do aplicativo.
- Configurações de notificações.
- Configurações de pausas.
- Armazenamento local.
- Seletor de colaborador.

## Regras de UX

- Mobile-first.
- Visual premium escuro.
- Usar Material 3 e padrões Compose existentes.
- Evitar bordas excessivas.
- Evitar cards com fundo dividido estranho.
- Evitar gradientes pesados em cards pequenos.
- Manter espaçamento consistente.
- Manter bottom navigation com Hoje, Escala, Importar, Alertas e Perfil.
- Não redesenhar telas inteiras sem pedido explícito.
- Não remover estados vazios/demonstração sem substituir por experiência equivalente.
- Calendário e legenda devem usar as mesmas cores de turno.

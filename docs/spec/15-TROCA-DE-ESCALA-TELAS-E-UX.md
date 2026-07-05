# Troca de Escala - Telas e UX

## Direção geral

A interface deve seguir o visual dark premium atual do app, sem redesenhar telas inteiras e sem alterar a bottom navigation principal.

A navegação inferior deve continuar com:

- Hoje
- Escala
- Importar
- Alertas
- Perfil

A área de troca pode entrar por card, botão ou seção em Perfil, Escala ou Plantão, conforme a fase de implementação.

## Tela de Login Microsoft

Objetivo: identificar o usuário com a conta corporativa.

Elementos:

- visual escuro consistente com o app;
- título curto;
- mensagem simples;
- botão "Entrar com conta corporativa";
- estado de carregamento;
- mensagem de erro sem termos técnicos excessivos.

Regras:

- não pedir senha dentro do app;
- não explicar OAuth/MSAL para o usuário final;
- não misturar login ADM com permissão de coordenador;
- se já existir conta ativa, não bloquear o usuário nessa tela.

## Tela Solicitar Troca

Origem esperada:

- dia selecionado na Escala;
- turno selecionado em Plantão, se existir esse fluxo;
- outra entrada equivalente sem mudar a navegação principal.

Elementos:

- meu turno;
- data e horário do meu turno;
- seleção de colega;
- seleção do turno ou dia do colega, se aplicável;
- resumo antes de enviar;
- botão "Confirmar";
- botão para cancelar/voltar.

Texto principal:

- "Solicitar troca"
- "Você quer trocar seu turno X com o turno Y de Fulano?"

## Tela Solicitações

Objetivo: concentrar pedidos recebidos e enviados.

Seções sugeridas:

- Pedidos recebidos
- Pedidos enviados

Dados exibidos:

- solicitante;
- destinatário;
- datas;
- horários;
- tipo/label dos turnos;
- status;
- data de criação;
- observação ou motivo, quando existir.

Ações:

- aceitar;
- recusar;
- cancelar pedido próprio quando ainda estiver pendente.

Textos de status:

- "Aguardando colega"
- "Aguardando coordenador"
- "Aprovada"
- "Recusada"
- "Cancelada"

## Tela Aprovações

Visível apenas para aprovadores do(s) time(s) do usuário logado.

Objetivo: listar trocas em `AGUARDANDO_COORDENADOR`.

Dados exibidos:

- dois técnicos envolvidos;
- datas;
- horários;
- turnos;
- quando o pedido foi criado;
- quando o técnico destino aceitou;
- observações.

Ações:

- aprovar;
- rejeitar;
- preencher motivo ou observação opcional quando existir campo.

O usuário sem permissão de aprovador não deve ver essa área.

## Perfil

O Perfil pode mostrar:

- conta Microsoft logada;
- e-mail;
- nome de exibição;
- papel de técnico;
- indicador de aprovador (e de qual time), quando aplicável;
- indicador de ADM, quando aplicável;
- botão para abrir "Trocas";
- botão para abrir "Aprovações" apenas para aprovador;
- seleção de time ativo, quando houver mais de um time disponível;
- opção de sair da conta, se for seguro e simples na fase implementada.

O card ADM atual deve ser preservado.

## Regras visuais

- manter dark premium;
- evitar bordas exageradas;
- evitar gradientes pesados em cards pequenos;
- manter espaçamento consistente;
- usar textos simples;
- não remover estados vazios existentes sem equivalente;
- não transformar a troca em uma nova aba principal sem decisão explícita.

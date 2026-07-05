# Troca de Escala - Visão Geral

## Objetivo

Criar uma funcionalidade de troca de escala dentro do Escala SOC usando login Microsoft corporativo para identificar os técnicos envolvidos, registrar a solicitação em backend centralizado e permitir aceite entre técnicos antes da decisão final do coordenador.

Esta especificação descreve a maior mudança planejada para o app até agora. A implementação deve ser feita em fases, preservando o fluxo atual de consulta da escala, importação, ADM, Dropbox, OneDrive, notificações, clima e atualização por `version.json`.

## Problema que resolve

Hoje o app permite consultar a escala importada de uma planilha, mas não existe um fluxo confiável para formalizar troca de turno entre dois técnicos. Uma escolha local de colaborador em `ScaleSession.selectedCollaborator` não é suficiente para comunicação entre aparelhos, porque cada celular tem seu próprio estado local.

A troca de escala precisa de:

- identidade real do técnico;
- registro compartilhado entre aparelhos;
- estado da solicitação;
- aceite do técnico destinatário;
- aprovação ou rejeição do coordenador;
- histórico mínimo do que foi solicitado.

## Fluxo resumido

1. Técnico A entra com conta Microsoft corporativa.
2. Técnico A seleciona um turno e solicita troca com Técnico B.
3. O app registra a solicitação com status `PENDENTE_TECNICO_DESTINO`.
4. Técnico B recebe ou consulta o pedido.
5. Técnico B aceita ou recusa.
6. Se Técnico B recusar, a solicitação termina como `RECUSADA_TECNICO_DESTINO`.
7. Se Técnico B aceitar, a solicitação passa para `AGUARDANDO_COORDENADOR`.
8. Coordenador avalia a troca.
9. Coordenador aprova ou rejeita.
10. O app registra o status final e avisa os envolvidos quando possível.

## O que continua igual

A escala oficial continua vindo da planilha `.xls` ou `.xlsx` importada pelo app. Nesta fase, a planilha inteira não deve ser migrada para banco de dados.

O Firestore deve guardar apenas solicitações de troca e dados mínimos de referência sobre os turnos envolvidos. A escala continua sendo interpretada pelo parser atual e exibida pelas telas existentes.

## O que esta fase não faz

A troca aprovada não edita automaticamente a planilha oficial. Depois que o coordenador aprovar, a alteração oficial continua dependendo do processo do setor, do coordenador ou de quem mantém a planilha.

Automatizar a alteração da escala oficial é uma etapa futura separada, com riscos próprios, porque exigiria mexer no contrato da planilha, no processo ADM e possivelmente no parser.

## Fonte de verdade

Para a consulta de escala, a fonte de verdade continua sendo a planilha importada. Para o fluxo de solicitação de troca, a fonte de verdade passa a ser o backend centralizado escolhido, inicialmente Firebase/Firestore.

Essas duas fontes não devem ser confundidas:

- planilha: define a escala oficial exibida no app;
- Firestore: registra pedidos, aceites, recusas e aprovações.


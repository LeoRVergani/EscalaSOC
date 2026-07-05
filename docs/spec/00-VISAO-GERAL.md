# Escala SOC - Visão Geral

## Nome do app

Escala SOC.

## Objetivo

O Escala SOC é um app Android para importar, interpretar e consultar a escala de trabalho do SOC. Ele permite que um técnico/analista visualize seus turnos, folgas, alertas de escala, clima associado aos dias de trabalho, notificações e atualizações do próprio app.

Esta documentação usa o estado atual do código como fonte de verdade para guiar próximas alterações. A versão Android é a versão principal atual do produto.

## Público-alvo

- Técnicos/analistas do SOC que precisam consultar a escala no celular.
- Administrador da escala, responsável por buscar a planilha oficial no OneDrive e publicar a versão atual no Dropbox.

## Contexto de uso

O app é usado em fluxo mobile-first, normalmente para consulta rápida:

- conferir o próximo turno;
- verificar folgas e sequência semanal;
- localizar detalhes no calendário;
- revisar alertas de descanso, 6x1 e inconsistências;
- importar uma escala manualmente ou pela escala publicada;
- manter o app atualizado via APK publicado fora da Play Store.

## Principais fluxos

### Usuário comum

1. Importa a escala manualmente pelo seletor Android ou usa "Procurar escalas" para baixar a escala publicada no Dropbox.
2. O app copia/salva o arquivo localmente e executa o parser da planilha.
3. O usuário seleciona o técnico/analista desejado quando há colaboradores disponíveis.
4. O app atualiza as telas Hoje, Escala, Alertas, Importar e Perfil com base na escala selecionada.
5. O usuário pode consultar clima, notificações, pausa do turno, armazenamento local e atualização do app.

### ADM

1. Entra como ADM usando login Microsoft/MSAL.
2. O app valida o e-mail contra a lista autorizada em `AdminConfig`.
3. O ADM busca a escala do mês atual na pasta OneDrive configurada.
4. O app verifica também a existência da escala do mês anterior.
5. A escala encontrada é validada com o parser.
6. O app prepara o arquivo final `Escala-SOC-Controle-Atual.xls`.
7. O ADM conecta o Dropbox via OAuth/PKCE.
8. O ADM publica o arquivo preparado no Dropbox.

## Usuário comum x ADM

Usuário comum consulta e importa escalas para uso pessoal no dispositivo. Ele não publica a escala oficial.

ADM possui fluxo adicional dentro da tela Perfil para:

- autenticar com conta Microsoft autorizada;
- buscar a escala oficial no OneDrive;
- preparar o arquivo final para publicação;
- conectar Dropbox ADM;
- publicar `Escala-SOC-Controle-Atual.xls`.

## Tecnologias usadas

- Kotlin.
- Jetpack Compose.
- Material 3.
- MSAL/Microsoft Graph para autenticação Microsoft e acesso OneDrive/SharePoint.
- Dropbox para download da escala publicada, publicação ADM e atualização do APK.
- Open-Meteo para previsão do tempo.
- Parser Excel `.xls` com Apache POI.

## Estado atual importante

- O app Android é o produto principal atual.
- A escala oficial testada e usada no fluxo principal é `.xls`.
- O parser, Dropbox, OneDrive ADM e atualização do app são áreas sensíveis.
- Alterações futuras devem começar pela leitura desta pasta `docs/spec/`.

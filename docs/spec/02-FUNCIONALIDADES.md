# Funcionalidades Atuais

## Usuário comum

### Importar escala manualmente

O usuário pode escolher uma planilha pelo seletor Android. O app copia o arquivo, valida extensão/tamanho, executa o parser e salva a escala no dispositivo.

### Buscar escala atual pelo Dropbox

Na tela Importar, o usuário pode usar "Procurar escalas" para baixar a escala publicada no Dropbox como `Escala-SOC-Controle-Atual.xls`.

### Visualizar Hoje

A tela Hoje mostra o próximo turno, resumo da semana, eventos de escala, pausas, observações, clima e resumo do período.

### Visualizar Escala/calendário

A tela Escala mostra calendário do período importado, dia selecionado, legenda, horário, equipe, status de origem, observações e clima.

### Visualizar Alertas

A tela Alertas calcula e exibe alertas da escala processada, incluindo:

- fonte da escala;
- descanso menor que 11h;
- regra 6x1;
- inconsistências do parser.

### Selecionar técnico

O usuário pode selecionar técnico/analista quando o parser encontra colaboradores válidos. A seleção afeta Hoje, Escala, Alertas, Importar e Perfil.

### Visualizar clima

O app consulta previsão via Open-Meteo e exibe clima em cards de Hoje/Escala.

### Receber notificações

O app possui configurações para lembretes de:

- plantão amanhã;
- folga amanhã;
- entrada do turno;
- saída do turno;
- pausas;
- antecedência em minutos antes do turno.

### Atualizar app via version.json

Na tela Perfil, o usuário pode verificar atualização. O app baixa `version.json`, compara `versionCode`, baixa `EscalaSOC-latest.apk` e abre o instalador Android quando há versão mais nova.

## ADM

### Login Microsoft/OneDrive

O ADM entra pelo fluxo Microsoft/MSAL. O e-mail retornado pela conta Microsoft/Graph é validado contra a lista autorizada em `AdminConfig.ALLOWED_ADMIN_EMAILS`.

### Validação por e-mail autorizado

Somente e-mails autorizados liberam o modo ADM. No estado atual do código, o e-mail autorizado está configurado em `AdminConfig`.

### Busca da escala do mês atual na pasta OneDrive

O app busca arquivos `.xls` na pasta OneDrive configurada como `Escala`. O nome precisa seguir o padrão `Escala-SOC-Controle-{Mês}.xls`.

### Identificação do mês anterior

Ao buscar o mês atual, o app também verifica se há arquivo do mês anterior. Essa informação aparece no card ADM.

### Preparação de Escala-SOC-Controle-Atual.xls

Após validar o arquivo do mês atual com o parser, o app prepara uma cópia final chamada `Escala-SOC-Controle-Atual.xls` para publicação.

### Conexão Dropbox ADM

O ADM conecta o Dropbox usando OAuth com PKCE. O Android usa App Key, sem App Secret.

### Publicação da escala no Dropbox

O arquivo final `Escala-SOC-Controle-Atual.xls` é enviado para o caminho configurado no Dropbox ADM:

`/EscalaSOC/Escala-SOC-Controle-Atual.xls`

## Persistência local

O app salva a escala importada no armazenamento interno, mantém metadados da importação e recarrega a escala salva quando necessário.

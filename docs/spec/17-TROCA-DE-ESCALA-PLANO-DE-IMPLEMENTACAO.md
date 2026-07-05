# Troca de Escala - Plano de Implementação

## Diretriz

A implementação deve ser feita por fases. Não implementar tudo de uma vez.

Cada fase deve:

- ler `docs/spec/`;
- confirmar a fase atual;
- preservar áreas sensíveis;
- fazer mudança cirúrgica;
- preservar parser, importação manual, "Procurar escalas", OneDrive ADM, Dropbox ADM, atualização via `version.json`, clima, notificações existentes e Plantão COSI, se existir no código atual;
- preservar `ScaleSession`, salvo ajuste mínimo, controlado e justificado pela fase de identidade;
- listar arquivos alterados;
- rodar `./gradlew clean assembleDebug` se houver código;
- atualizar `versionCode/versionName` quando houver alteração de código que resulte em APK;
- gerar APK e `version.json` quando a spec de release exigir para alteração de código.

## FASE 0 - Auditoria

Objetivo: entender o estado atual sem alterar código.

Ler:

- `docs/spec/`;
- `MicrosoftAuthManager`;
- `AdminConfig`;
- `ScaleSession`;
- `CalendarScreen`;
- `PlantaoScreen`;
- `SettingsScreen`;
- verificar se `data/swap` existe;
- verificar se Firebase já está parcialmente criado.

Saída esperada:

- mapa dos arquivos relevantes;
- riscos;
- proposta de fase seguinte.

Não alterar código nesta fase.

## FASE 1 - Sessão Microsoft para usuário comum

Objetivo: permitir que usuário comum entre com conta Microsoft e que o app saiba quem está usando.

Tarefas:

- criar estado de usuário logado;
- reaproveitar `MicrosoftAuthManager`;
- criar tela de login;
- detectar conta ativa;
- associar usuário ao colaborador da escala;
- manter fallback manual;
- preservar o fluxo ADM atual.

Não misturar `ALLOWED_ADMIN_EMAILS` com coordenador.

## FASE 2 - Modelo e repositório de troca

Objetivo: criar base de dados da troca.

Tarefas:

- criar ou ajustar modelos;
- usar e-mail como identidade;
- criar repositório Firestore;
- implementar status oficiais;
- garantir compatibilidade com código já existente em `data/swap`, se houver;
- não migrar a planilha inteira para banco.

## FASE 3 - UI de solicitações

Objetivo: permitir pedido e resposta entre técnicos.

Tarefas:

- adicionar entrada "Solicitar troca" no contexto adequado;
- criar tela ou seção de pedidos enviados/recebidos;
- permitir aceitar;
- permitir recusar;
- permitir cancelar enquanto pendente;
- mostrar estados vazios e erros.

A bottom navigation principal deve ser preservada.

## FASE 4 - Coordenador

Objetivo: permitir aprovação final.

Tarefas:

- criar `AdminConfig.ALLOWED_COORDINATOR_EMAILS`;
- separar coordenador de ADM;
- não usar `ALLOWED_ADMIN_EMAILS` como permissão implícita de coordenador;
- criar tela ou seção de aprovações;
- listar pedidos em `AGUARDANDO_COORDENADOR`;
- aprovar;
- rejeitar;
- registrar coordenador e timestamp;
- planejar validação server-side para aprovação/rejeição, não apenas checagem visual no app.

## FASE 5 - Push e Cloud Functions

Objetivo: avisar envolvidos e centralizar ações sensíveis.

Tarefas:

- vincular FCM token por e-mail;
- notificar técnico destino;
- notificar coordenador;
- notificar resultado aos técnicos;
- mover validações sensíveis para Cloud Functions quando possível;
- manter app funcional mesmo se push falhar.

## FASE 6 - Polimento e testes

Objetivo: estabilizar experiência e preparar release.

Tarefas:

- revisar textos;
- ajustar estados vazios;
- tratar offline;
- tratar erros de login;
- validar permissões;
- rodar `./gradlew clean assembleDebug`;
- gerar APK quando houver alteração de código;
- atualizar `version.json` quando houver APK publicado/preparado;
- validar regressões de importação, Dropbox, OneDrive, update, notificações, clima e telas principais.

## Próximo prompt recomendado

Começar pela FASE 0 ou FASE 1, nunca pela implementação completa.

Se a FASE 0 já tiver sido feita no contexto atual, iniciar pela FASE 1 com escopo limitado a login Microsoft do usuário comum e associação com colaborador da escala.

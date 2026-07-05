# Troca de Escala - Times e Aprovadores

## Motivação

O Escala SOC deixou de ser usado só pelo time SOC. O ICI tem ou terá outros times (ex.: NOC) que também precisam de troca de escala, cada um com sua própria equipe e suas próprias pessoas responsáveis por aprovar trocas.

Um `AdminConfig.ALLOWED_COORDINATOR_EMAILS` fixo e global, embarcado no APK, não serve para isso: obrigaria publicar um novo APK toda vez que um time trocasse de aprovador, e misturaria a lista de aprovação de todos os times num único lugar.

Este documento substitui, para efeito de aprovação de troca, o modelo de "coordenador único" descrito em `11-TROCA-DE-ESCALA-AUTENTICACAO-E-PAPEIS.md` e `14-TROCA-DE-ESCALA-FIREBASE.md`. Os demais documentos (fluxos, modelo de dados, telas, segurança, testes) continuam válidos, com os ajustes de terminologia e campos descritos aqui.

## Terminologia oficial

A partir desta spec, usar sempre:

- **"Time"** para o agrupamento de técnicos/aprovadores (ex.: SOC, NOC).
- **"Aprovações"** para a tela/área onde pedidos de troca aguardando decisão final são exibidos.
- **"Aprovador"** para quem pode aprovar/rejeitar uma troca dentro de um time.
- **"Administração de times"** para a área de configuração de times/aprovadores (diferente de "Administração da escala", que é o ADM de OneDrive/Dropbox/publicação já existente).

Evitar o termo "coordenador" em qualquer texto novo visível ao usuário ou em nomes de tela/seção novos. O termo pode continuar existindo em nomes de campo já gravados no Firestore (`coordinatorEmail`, `coordinatorName`, ver seção de compatibilidade abaixo) e em documentos antigos, por compatibilidade e para não perder histórico.

## Separação obrigatória de papéis (atualizada)

Continuam existindo, sem se misturar:

- **ADM da escala** (`AdminConfig.ALLOWED_ADMIN_EMAILS`): busca a escala no OneDrive, publica no Dropbox, cuida da atualização do app. Não muda nesta fase.
- **Administração de times** (novo): cadastra times, cadastra/edita `approverEmails` e `adminEmails` de cada time, ativa/desativa time. Não aprova troca sozinho só por ter esse acesso.
- **Aprovador de um time** (novo, substitui "coordenador"): e-mail presente em `approverEmails` de um time ativo. Só aprova/rejeita trocas `AGUARDANDO_COORDENADOR` (nome de status mantido, ver compatibilidade) daquele time.
- **Técnico comum**: continua podendo solicitar/aceitar/recusar/cancelar troca, agora dentro de um time.

Estar em `ALLOWED_ADMIN_EMAILS` não torna ninguém aprovador automaticamente. Estar em `approverEmails` de um time não dá acesso a nada do ADM de OneDrive/Dropbox. Ter acesso à "Administração de times" (liberado para quem está em `ALLOWED_ADMIN_EMAILS`, como bootstrap inicial, ver seção própria) não torna a pessoa aprovadora de nenhum time automaticamente — ela só pode cadastrar/editar a configuração dos times.

## Modelo de dados: Time (`TeamConfig`)

Entidade nova, independente de `ShiftSwapRequest`:

- `teamId`: identificador curto e estável do time (ex.: `"soc"`, `"noc"`), minúsculo, sem espaços/acentos. Usado como chave e como valor gravado nas solicitações de troca.
- `teamName`: nome de exibição (ex.: `"SOC"`, `"NOC"`).
- `plantaoLabel`: rótulo de exibição do plantão daquele time (ex.: `"Plantão"`). Serve para permitir que times futuros usem um nome diferente sem mexer em código.
- `active`: `Boolean`. Time inativo não aparece para seleção nem gera solicitações novas.
- `approverEmails`: lista de e-mails/UPN autorizados a aprovar/rejeitar trocas deste time.
- `adminEmails`: lista de e-mails/UPN autorizados a editar a configuração deste time específico na "Administração de times" (independente de `AdminConfig.ALLOWED_ADMIN_EMAILS`, que é bootstrap global — ver seção própria).
- `createdAt` / `updatedAt`: timestamps de auditoria.

## Coleção Firestore `teams`

Cada documento da coleção `teams` usa o próprio `teamId` como ID do documento. Exemplo:

Documento `soc`:

```json
{
  "teamId": "soc",
  "teamName": "SOC",
  "plantaoLabel": "Plantão",
  "active": true,
  "approverEmails": ["aprovador.soc@ici.tec.br"],
  "adminEmails": ["lvergani@ici.tec.br"],
  "createdAt": "...",
  "updatedAt": "..."
}
```

Documento `noc`:

```json
{
  "teamId": "noc",
  "teamName": "NOC",
  "plantaoLabel": "Plantão",
  "active": true,
  "approverEmails": ["aprovador.noc@ici.tec.br"],
  "adminEmails": ["admin.noc@ici.tec.br"],
  "createdAt": "...",
  "updatedAt": "..."
}
```

Assim como `shift_swap_requests` (`14-TROCA-DE-ESCALA-FIREBASE.md`), a coleção `teams` não deve ser criada manualmente esperando um schema rígido do Firestore — os documentos são criados pela "Administração de times" quando o time for cadastrado pela primeira vez.

## Alteração no modelo `ShiftSwapRequest`

Complementando os campos já descritos em `12-TROCA-DE-ESCALA-MODELO-DE-DADOS.md`, `ShiftSwapRequest` passa a ter:

- `teamId`: o `teamId` do time ao qual a solicitação pertence (copiado do time ativo de quem solicitou, no momento da criação).
- `teamName`: nome de exibição do time nesse momento (cópia para histórico/leitura simples, igual já acontece com `requesterScaleName`/`targetScaleName` em relação à escala).

Esses dois campos são obrigatórios em toda solicitação nova. Solicitações antigas (criadas antes desta fase, se existirem em ambiente de teste) podem não ter esses campos — telas que lerem essas solicitações antigas devem tratar a ausência de forma segura (não travar), mas isso é detalhe de implementação das fases seguintes, não desta.

## Escopo de aprovação por time

Regra central desta mudança:

- uma solicitação de troca do time SOC (`teamId = "soc"`) só pode aparecer para aprovadores cujo e-mail esteja em `approverEmails` do documento `soc`;
- uma solicitação do time NOC só aparece para aprovadores do documento `noc`;
- o app é o mesmo binário/APK para todos os times — a diferença é puramente de dados (Firestore), nunca de código compilado por time;
- uma pessoa pode ser aprovadora de mais de um time (e-mail presente em `approverEmails` de mais de um documento) — nesse caso, a tela de Aprovações (fase futura) deve mostrar solicitações de todos os times em que essa pessoa aprova, deixando claro de qual time é cada uma.

## Compatibilidade com campos já existentes

Os campos `coordinatorEmail`, `coordinatorName`, `coordinatorRespondedAt` e o status `AGUARDANDO_COORDENADOR`/`APROVADA_COORDENADOR`/`RECUSADA_COORDENADOR` (já implementados em `ShiftSwapModels.kt` na FASE 3a) **não devem ser renomeados no Firestore nem no código de modelos existente**. Continuam armazenando, na prática, o e-mail/nome/data de resposta de quem aprovou como aprovador do time. A troca de terminologia é só de interface (textos visíveis) e de documentação, não dos nomes internos desses campos — isso evita uma migração de dados desnecessária.

## Bootstrap inicial da Administração de times

Antes de existir qualquer `adminEmails` cadastrado dentro de um time, é preciso que alguém consiga criar o primeiro time. Para isso, a tela "Administração de times" (fase futura) deve ficar acessível para quem estiver em `AdminConfig.ALLOWED_ADMIN_EMAILS` (o ADM já existente do app), como bootstrap.

Isso não torna o ADM um aprovador de nenhum time. É só uma liberação de acesso à tela de configuração, igual descrito na seção "Separação obrigatória de papéis" acima. Depois que um time tiver seu próprio `adminEmails` preenchido, o ideal (fase futura, fora do escopo agora) é que a edição daquele time específico também aceite quem estiver em `adminEmails` daquele time, não só quem está em `ALLOWED_ADMIN_EMAILS`.

## Seleção de time ativo (usuário comum)

O técnico comum passa a ter um "time ativo" selecionado localmente (guardado de forma parecida com `UserSessionStorage`/`ScaleSession`, em fase futura de implementação). O time ativo:

- é usado para preencher `teamId`/`teamName` ao criar uma nova solicitação de troca;
- pode ser trocado pelo próprio usuário no Perfil, entre os times `active = true` existentes no Firestore.

## Fallback temporário

Enquanto a seleção de time ativo não estiver implementada (ou durante testes), o app pode usar `"soc"` como `teamId` padrão, só para não quebrar o fluxo de solicitação já existente (FASE 5). Esse fallback é temporário e deve ser removido/revisado quando a seleção de time (FASE 6d) estiver pronta.

## Modo de teste com usuários fake (somente debug)

Para testar o fluxo com mais de uma pessoa sem depender de contas Microsoft reais, uma fase futura (6f) deve criar um seletor, visível **somente quando `BuildConfig.DEBUG` for verdadeiro** (nunca em release), permitindo trocar localmente entre pelo menos três identidades de teste, por exemplo:

- `teste.soc1@ici.tec.br` (técnico solicitante)
- `teste.soc2@ici.tec.br` (técnico destino)
- `aprovador.soc@ici.tec.br` (aprovador do time SOC)

Regras desse modo de teste:

- nunca aparecer fora de build debug;
- nunca substituir ou interferir no login Microsoft real (`MicrosoftAuthManager`, `signIn()`);
- nunca logar token/authorization code/refresh token/access token;
- servir só para exercitar manualmente o fluxo completo (solicitar → aceitar/recusar → aprovar/rejeitar) em um único aparelho/emulador, ou em aparelhos diferentes usando identidades diferentes.

## Pendência de UI: "Plantão COSI" vira "Plantão"

O texto visível "Plantão COSI" (e variações como "PLANTÃO COSI") aparece hoje em `app/src/main/java/br/com/leorvergani/escalasoc/ui/plantao/PlantaoScreen.kt` (título da tela, mensagens de erro, rótulo do card, texto de ajuda). Numa fase de implementação futura (não nesta, que é só spec), esses textos visíveis devem ser trocados para apenas "Plantão", sem o sufixo "COSI", já que o app não é mais exclusivo do time SOC/COSI.

Essa mudança é **só de texto de interface**. Não deve alterar nomes de arquivo (`PlantaoScreen.kt`, `PlantaoWorkbookParser.kt`, `PlantaoLocalStorage.kt` continuam com esses nomes, por causa da regra de manter nomes de arquivos originais), nem o formato/nome esperado do arquivo `Relatorio-PlantaoCOSI.xls`, nem nenhuma lógica de leitura/parser do Plantão.

## Modo Demo completo (somente debug)

### Objetivo

Permitir testar o fluxo inteiro de troca de escala — solicitar, aceitar/recusar, aprovar/rejeitar — sem depender de contas Microsoft reais e sem depender da escala real importada, usando o Firestore real (não um mock local), mas com dados claramente isolados dos dados de produção.

Isso existe **somente em build debug** (`BuildConfig.DEBUG == true`). Nunca deve aparecer, compilar comportamento algum, ou ser acessível em build de release.

### Usuários fake

Três identidades fixas, só para teste local:

- `teste.soc1@ici.tec.br` — técnico solicitante.
- `teste.soc2@ici.tec.br` — técnico destino.
- `aprovador.soc@ici.tec.br` — aprovador do time demo.

Essas identidades preenchem `UserSession`/`UserSessionStorage` localmente (mesmo mecanismo já usado pelo botão de debug "Simular login" das fases anteriores), sem passar pelo MSAL. O login Microsoft real (`MicrosoftAuthManager`, `signIn()`) não é alterado, não é substituído e continua funcionando normalmente em paralelo.

### Time fake no Firestore

Documento na coleção `teams` com `teamId = "soc-demo"`, claramente separado do time real `"soc"`:

```json
{
  "teamId": "soc-demo",
  "teamName": "SOC DEMO",
  "plantaoLabel": "Plantão",
  "active": true,
  "approverEmails": ["aprovador.soc@ici.tec.br"],
  "adminEmails": ["teste.soc1@ici.tec.br", "aprovador.soc@ici.tec.br"],
  "createdAt": "...",
  "updatedAt": "..."
}
```

Esse documento é criado/atualizado pela própria área de debug (ver seção "Área debug" abaixo), usando `FirestoreTeamRepository` (`data/team/`, já implementado na FASE 6b) — não deve ser criado manualmente no console.

### Escala/calendário fake local

Uma escala fake, gerada localmente no aparelho (sem depender de arquivo `.xls` real nem do parser oficial), cobrindo pelo menos 30 dias, com nomes de colaborador compatíveis com a lógica já existente de seleção de analista/leitura de turnos por dia (`ScaleSession`, `validCollaborators()`, `DayShiftsReader`):

- `teste.soc1`
- `teste.soc2`
- `aprovador.soc`

Turnos oficiais usados na escala fake, iguais aos já existentes em `ShiftType`:

- Madrugada: 01:00–07:00
- Manhã: 07:00–13:00
- Tarde: 13:00–19:00
- Noite: 19:00–01:00

A escala fake precisa conter, no período gerado:

- dias em que `teste.soc1` trabalha;
- dias em que `teste.soc2` trabalha;
- pelo menos um dia em que os dois trabalham, em turnos diferentes (para poder testar uma solicitação de troca fazendo sentido);
- folgas para ambos;
- pelo menos um turno de Noite;
- pelo menos um turno de Madrugada.

Essa escala fake deve poder ser carregada na tela Escala normal (`CalendarScreen`) através do fluxo comum já existente (`ScaleSession.updateParseResult`/`ScaleParseResult`), sem precisar de nenhuma tela nova de calendário. Carregar a escala demo é uma ação disparada pela área de debug, que gera os dados e popula `ScaleSession` como se fosse uma importação normal — sem alterar `ScaleWorkbookParser` nem o fluxo de importação real.

### Plantão fake

Dados de plantão fake, só para teste, exibidos com o texto "Plantão" (não "Plantão COSI" — ver seção "Pendência de UI" já existente neste documento). Não deve alterar `PlantaoWorkbookParser`, `PlantaoLocalStorage` nem o fluxo real de importação de plantão; os dados fake populam a mesma estrutura de dados (`PlantaoData`/`PlantaoShift`) diretamente em memória/local, sem exigir um arquivo `.xls` de plantão.

### Área debug

Uma área nova, visível **somente quando `BuildConfig.DEBUG` for verdadeiro**, com ações:

- entrar como `teste.soc1`;
- entrar como `teste.soc2`;
- entrar como `aprovador.soc`;
- carregar escala demo (gera e aplica a escala fake descrita acima);
- criar/atualizar o time demo `soc-demo` no Firestore;
- opcionalmente, limpar solicitações demo — **restrito exclusivamente** a documentos de `shift_swap_requests` cujo campo `teamId` seja `"soc-demo"`. Nunca deve apagar nem tocar em documentos com outro `teamId` (incluindo o `"soc"` real ou solicitações antigas sem `teamId`).

Textos visíveis nessa área devem deixar claro que é ambiente de teste: por exemplo "Modo demo", "Dados fake", "Somente debug".

### Regras de segurança e isolamento

- nunca aparecer, nunca ser acessível, nunca ser compilado em build de release;
- nunca alterar ou interferir no login Microsoft real;
- nunca logar token, authorization code, refresh token ou access token;
- nunca apagar documentos reais — qualquer ação destrutiva do modo demo é restrita a `teamId == "soc-demo"`;
- nunca sobrescrever a escala real do usuário sem uma ação explícita (carregar a escala demo é, em si, uma ação explícita disparada pelo próprio usuário na área de debug — mas o app não deve fazer isso sozinho/automaticamente);
- não requer Cloud Functions, FCM/push, `firestore.rules` ou dashboard web — usa a mesma leitura/escrita Firestore direta já usada pelo app.

### Relação com as fases anteriores

O Modo Demo completo substitui e amplia o que estava previsto como "FASE 6f: modo de teste com usuários fake (debug only)" — a ideia de simular 3 identidades continua, mas agora inclui também escala fake completa e o time demo `soc-demo`, permitindo testar o ciclo inteiro (solicitar → aceitar → aprovar) sem tocar em dados reais.

## Fases relacionadas

Esta spec (`19-TROCA-DE-ESCALA-TIMES-E-APROVADORES.md`) é a base para:

- FASE 6b: modelos (`TeamConfig`) e repositório (`TeamRepository`/`FirestoreTeamRepository`) de times, sem UI. **Concluída.**
- FASE 6c: Modo Demo completo (usuários fake, time `soc-demo`, escala fake, área debug) — ver seção "Modo Demo completo" acima.
- FASE 6d: tela "Administração de times" (cadastro real de times/aprovadores/admins).
- FASE 6e: seleção de time ativo no Perfil, uso do time ativo ao criar solicitação.
- FASE 6f: tela "Aprovações" com escopo por time.

Cada uma dessas fases deve ser implementada separadamente, com prompt próprio, build e revisão antes de avançar para a próxima — não pular fases.

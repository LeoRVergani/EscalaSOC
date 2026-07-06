Concluído. FASE 7j-1 — Identidade travada do técnico/analista + botão "Atualizar" (Escala/Plantão).

Observação de contexto: o computador reiniciou no meio da execução anterior desta fase. Ao retomar, o código já estava implementado no working tree (não commitado) e este relatório (`CODEX_RESULT.md`) estava vazio. Revisei todo o diff pendente, validei build, corrigi um bug encontrado na validação manual e completo a entrega abaixo.

## Arquivos criados/alterados

- **Criado**: `app/src/main/java/br/com/leorvergani/escalasoc/data/session/LoggedMemberResolver.kt`
- **Alterado**: `app/src/main/java/br/com/leorvergani/escalasoc/ui/calendar/CalendarScreen.kt`
- **Alterado**: `app/src/main/java/br/com/leorvergani/escalasoc/ui/plantao/PlantaoScreen.kt`
- **Alterado**: `app/src/main/java/br/com/leorvergani/escalasoc/ui/components/PremiumComponents.kt`
- **Alterado**: `app/src/main/java/br/com/leorvergani/escalasoc/ui/components/CollaboratorComponents.kt`
- **Alterado**: `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt`
- **Alterado**: `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/ImportScaleScreen.kt`
- **Alterado**: `app/build.gradle.kts` (versionCode/versionName)

## Como o app resolve a identidade do usuário logado

`LoggedMemberResolver.resolve(teamId, userEmail, localCollaborators)`, chamado a partir de `CalendarScreen`:

1. `userEmail` nulo/vazio → não encontrado, sem chamar Firestore.
2. Normaliza e-mail (lowercase/trim) e extrai o prefixo antes do `@`.
3. Busca `members` ativos do time no Firestore (`FirestoreMemberRepository.listActiveMembers`).
4. Prioridade de match: `Member.email` (exato) → `Member.scaleName` (normalizado, sem acento/espaço) → nome de colaborador da planilha local (`localCollaborators`) → não encontrado.
5. Qualquer falha de rede/Firestore cai em `runCatching`, nunca propaga exceção — resultado vira "não encontrado", nunca crash.

## Onde o seletor de colaborador foi travado

Três pontos, todos sem nenhum caminho de toque que troque colaborador manualmente:

1. **`PremiumHeader`** (`PremiumComponents.kt`) — seletor global usado em Hoje/Alertas/Escala/Importar/Perfil: `onClick` do badge agora é sempre `null`, `CollaboratorPickerDialog` e o estado `showPicker` foram removidos.
2. **`SettingsScreen.kt`** — `CollaboratorSelectorCard` (interativo) substituído por `IdentifiedCollaboratorCard`, somente leitura, mostrando `ScaleSession.selectedCollaborator` ou o aviso "Não encontramos sua escala para esta conta...".
3. **`ImportScaleScreen.kt`** — mesma troca, mesmo componente somente leitura.

Único ponto do código que ainda chama `ScaleSessionCoordinator.selectCollaborator(...)` é a resolução automática dentro de `CalendarScreen.refreshFromFirebase(...)` — nenhuma interação de toque do usuário aciona troca de colaborador.

## Bug encontrado e corrigido durante a validação manual

Ao validar no emulador com a conta real `lvergani@ici.tec.br`, a escala pessoal carregava certo (Firebase retornando os turnos corretos via `expectedScaleName`), mas o badge de identidade no cabeçalho (`PremiumHeader`) continuava mostrando o placeholder genérico "Perfil" em vez de "lvergani".

Causa: `ScaleSessionCoordinator.selectCollaborator(...)` só atualiza `ScaleSession.selectedCollaborator` quando já existe uma planilha local importada (`ScaleSession.lastParseResult != null`) e o nome resolvido existe nessa planilha local — ele reparseia o arquivo local internamente. Em um dispositivo/conta que nunca importou XLS localmente (uso 100% Firebase, cenário real de produção), essa chamada virava um no-op silencioso e a identidade resolvida pelo `LoggedMemberResolver` nunca chegava ao `ScaleSession.selectedCollaborator`.

Correção aplicada em `CalendarScreen.kt` (`refreshFromFirebase`): depois de chamar `coordinator.selectCollaborator(...)`, se `ScaleSession.selectedCollaborator` ainda não bater com o `scaleName` resolvido, ele é atribuído diretamente. Não alterei `ScaleSessionCoordinator` nem `ScaleSession` — só o ponto de chamada em `CalendarScreen`, mantendo o reaproveitamento do caminho existente para quando há planilha local, com um fallback direto para o caso 100% Firebase.

```kotlin
if (resolution.scaleName != null && resolution.scaleName != ScaleSession.selectedCollaborator) {
    ScaleSessionCoordinator(context).selectCollaborator(resolution.scaleName)
    if (ScaleSession.selectedCollaborator != resolution.scaleName) {
        ScaleSession.selectedCollaborator = resolution.scaleName
    }
}
```

## Botão "Atualizar"

Criado em `CalendarScreen` (ícone de refresh ao lado da navegação de mês) e `PlantaoScreen` (ícone de refresh no cabeçalho, empurrado para a direita com `Spacer(Modifier.weight(1f))`). Em ambos:
- só leitura — não importa XLS, não publica, não escreve no Firestore;
- chama `ActiveScheduleGateway.loadActiveSchedule`/`loadActiveOnCall` novamente;
- desabilitado durante o carregamento (`enabled = !isRefreshing`);
- mostra feedback discreto: "Escala atualizada"/"Plantão atualizado" ou "Não foi possível atualizar. Mantendo dados locais.";
- no Modo Demo, mostra "Modo Demo não usa o Firebase." e não toca no Firebase.

## Usuário comum

Trava total: não há mais nenhum caminho de UI para escolher outro colaborador. A identidade vem exclusivamente da resolução automática (`LoggedMemberResolver`) rodada a cada abertura/atualização de `CalendarScreen`. Se o Firestore não tiver o `Member` cadastrado nem existir planilha local com o mesmo nome, aparece o aviso "Não encontramos sua escala para esta conta. Verifique se seu usuário está cadastrado no time SOC." sem travar o resto da tela.

## ADM

Nesta fase, ADM permanece travado na própria identidade da mesma forma que o usuário comum — nenhum recurso de "visualizar como outro técnico" foi criado.

## Modo Demo

Não alterado. Confirmado no emulador: login demo continua funcionando (`testesoc.a`, `testesoc.b`, `aprovador.soc`), troca de persona demo exige logout explícito ("Sair da conta" em Conta corporativa) antes de escolher outro perfil demo, e o refresh do Firebase é pulado (mensagem "Modo Demo não usa o Firebase.") para qualquer `DemoUser`.

## Validação manual no emulador (EscalaSOC_API_37, conta real lvergani@ici.tec.br + Firebase de produção)

- **Cenário 1 (usuário real lvergani)**: Escala aberta mostra os turnos reais do Firebase para lvergani (ex.: 06/07 Manhã 07:00→13:00, com colegas "alamancio, altaborda"); badge do cabeçalho passou a mostrar "LV / Ivergani" após a correção; nenhum caminho de UI permite trocar de colaborador.
- **Cenário 2 (usuário inexistente)**: não testado com conta real (exigiria uma segunda conta Microsoft não cadastrada), mas validado por leitura de código: quando `LoggedMemberResolver` não encontra member nem fallback local, `memberNotFound = true`, aparece o aviso, `ScaleSession.selectedCollaborator` não é sobrescrito, `ActiveScheduleGateway` recebe `expectedScaleName = null` e cai no fallback local/`null` sem crash.
- **Cenário 3 (botão Atualizar)**: testado em Plantão e Escala com Firebase online — mensagens "Plantão atualizado" e "Escala atualizada" exibidas corretamente, dados recarregados; comportamento sem período ativo/offline validado por leitura de código (`runCatching` + `getOrNull` em toda a cadeia, sem loading infinito).
- **Cenário 4 (Modo Demo)**: entrada como "Teste SOC A" preservada, badge mostra "TA / testesoc.a", refresh mostra "Modo Demo não usa o Firebase.", troca de persona exigiu logout explícito antes de logar como outro perfil demo.

## Build

`JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew clean assembleDebug --no-configuration-cache`: **BUILD SUCCESSFUL** (40 actionable tasks: 40 executed).

Nota de ambiente: após o reboot, o JDK usado anteriormente pelo Gradle (JRE embarcado da extensão VS Code) não existia mais no disco, causando falha ao resolver `androidJdkImage`/`jlink`. Contornado apontando `JAVA_HOME`/`org.gradle.java.home` para `/usr/lib/jvm/java-21-openjdk`, já instalado no sistema. Nenhuma mudança de configuração do projeto foi necessária.

`git diff --check`: limpo. `git status`: sem nenhum `.xls`.

## versionCode / versionName

`versionCode = 25` / `versionName = "1.17.0"`.

## Dúvidas/bloqueios

Nenhum bloqueio. Não gerei APK release nem atualizei `version.json` (fora do escopo desta fase).

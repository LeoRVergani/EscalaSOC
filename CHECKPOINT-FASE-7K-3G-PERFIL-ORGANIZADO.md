# CHECKPOINT — FASE 7K-3G — Reorganização do Perfil

Branch: `feature/fase-7k3g-perfil-organizado` (criada a partir de
`feature/fase-7k3f-calendario-competencia`, HEAD limpo confirmado antes de
começar).

## 1. Objetivo

Reorganizar visual e estruturalmente a tela Perfil (`ui/settings/SettingsScreen.kt`)
— eliminar redundâncias (principalmente o nome do usuário repetido), agrupar
funcionalidades relacionadas, reduzir scroll — sem alterar nenhuma lógica
funcional (Firebase Auth, Microsoft Auth, Trocas, 6x1/11h, calendário,
updater, WorkManager/AlarmManager).

## 2. Redundâncias encontradas (antes)

O nome do usuário aparecia em até 5 lugares na mesma tela:

1. Card "Perfil selecionado" (`result.selectedCollaborator`).
2. Card "Identidade da escala" (`Colaborador identificado: ...`) — mesma
   informação do item 1, fonte ligeiramente diferente (`ScaleSession.selectedCollaborator`
   direto, não via `result`), praticamente sempre o mesmo valor na prática.
3. Card "Conta corporativa" (`UserSession.userDisplayName`).
4. "Notificações" → linha "Analista: ...".
5. "Pausa de 15 minutos" → linha "Analista: ...".

Outras redundâncias:

- Título do card repetindo o título da seção (`SectionHeader("Notificações")`
  seguido de `Text("Notificações", ...)` dentro do card; mesmo padrão em
  "Conta corporativa" e "Aplicativo").
- Card "Resumo" (`NotificationSummaryCard`) inteiramente redundante —
  repetia entrada do turno, pausa e janela permitida já mostrados nos dois
  cards imediatamente acima.
- "Fonte: escalaici:EQ_SOC:2026-08" (nome técnico do arquivo/documento) —
  útil só para diagnóstico, não para o usuário comum.
- "Status: Ativas/Inativas" ocupando uma linha inteira para uma informação
  derivada (`NotificationSettings.enabled`, computed a partir dos switches).

## 3. Estrutura anterior

```
Perfil
  [Perfil selecionado] (nome, período, fonte técnica)
  [Identidade da escala] (nome de novo)
  [Resumo do perfil] (métricas + alertas)
Conta corporativa
  [Conta corporativa] (nome de novo, e-mail, status, sair/entrar)
Notificações
  [Notificações] (toggles + entrada do turno + Analista)
  [Pausa de 15 minutos] (+ Analista)
  [Resumo] (repete tudo de novo)
Aplicativo
  [Aplicativo] (versão + botão)
```

## 4. Estrutura nova

```
Perfil
  [ProfileHeaderCard] — avatar + nome (uma vez) + e-mail (uma vez) + status de conexão
Escala atual
  [ScheduleSummaryCard] — período (26/07/2026 → 25/08/2026) + Trabalho/Folgas/Horas +
                          Alertas críticos + Fonte amigável (+ fonte técnica só em DEBUG)
Notificações
  [NotificationSettingsCard] — chip de status + "Avisos da escala" (3 toggles) +
                                "Entrada do turno" (switch + chips + resumo)
  [PauseSettingsCard] — switch + janela permitida + chips + "Outro horário" +
                         PauseSavedTimeCard (aviso quando fora da janela, preservado da R2.1)
Conta
  [AccountSection] — só a ação (Sair da conta / Entrar com conta corporativa) + mensagem transitória
Aplicativo
  [AppUpdateCard] — "Versão 1.20.7 (36)" + botão
```

Nome do usuário: **uma única vez** (`ProfileHeaderCard`). E-mail: uma única
vez (mesmo card). Nenhum card repete título de seção.

## 5. Card principal (Perfil)

`ProfileHeaderCard(name)` — nome vem de `selectedCollaborator` (identidade
da escala) com fallback para `UserSession.userDisplayName` (conta
Microsoft) quando não há escala carregada; nunca uma nova query. E-mail
(`UserSession.userEmail`) e status de conexão (`UserSession.isLoggedIn`,
bolinha colorida + texto) no mesmo card. Equipe/"SOC" **não foi adicionada**
— não havia esse dado disponível em `SettingsScreen` sem uma nova consulta,
o que violaria a regra explícita de não fazer query só para decoração.

## 6. Escala atual

`ScheduleSummaryCard` — período formatado "dd/MM/yyyy → dd/MM/yyyy"
(`result.periodStart`/`periodEnd`), `ProfileMetricsRow` (Trabalho/Folgas/
Horas, já existia e foi reaproveitada sem alteração), "Alertas críticos: N",
"Fonte: {profileSource}" (`"Escala sincronizada do Firebase"`/`"Escala
salva no dispositivo"` — já existia como variável, só não era usada aqui
antes). Nome técnico do arquivo (`result.fileName`) só aparece em
`if (BuildConfig.DEBUG)`, rotulado "Debug · fonte técnica: ...".

## 7. Notificações

`NotificationSettingsCard`: removido o `Text("Notificações", ...)` (título
duplicado da seção); "Status: Ativas/Inativas" virou `StatusChip` (pastilha
pequena ao lado do texto explicativo, não uma linha própria); adicionado o
rótulo "Avisos da escala" antes dos 3 toggles (Plantão amanhã/Folga amanhã/
Saída do turno), conforme pedido explícito de subseção. "Entrada do turno"
preservada integralmente (switch, chips de minutos, texto de resumo
"Hoje: X começa às..."/"Se o turno começa às...").

Botão "Reprogramar notificações" → "Aplicar configurações": auditado
(`onReschedule` chama `notificationScheduler.reschedule(result)`, que
reaplica os alarmes/lembretes atuais — não é uma recuperação de erro, é
"aplicar o que está configurado agora"). Comportamento preservado, só o
texto do botão mudou.

## 8. Pausa

`PauseSettingsCard` preservado quase integralmente (switch, "Permitido
entre HH:mm e HH:mm", chips sugeridos, "Outro horário",
`PauseSavedTimeCard` com o aviso de fora-da-janela já implementado na
revisão anterior). Único corte: a linha "Analista: ...".

## 9. Resumo redundante

`NotificationSummaryCard` **removido inteiramente** (composable deletado,
não só ocultado — era 100% redundante com os dois cards imediatamente
acima, sem nenhuma lógica própria além de reler os mesmos dados). Sua única
função auxiliar exclusiva, `minutesBeforeShiftLabel()`, também foi removida
por ficar sem nenhum uso.

## 10. Conta

`UserMicrosoftAccountCard` renomeado para `AccountSection` (nome mais
condizente com o papel atual, sugestão da própria revisão) — removidos
nome/e-mail/"Conta conectada." (já no `ProfileHeaderCard`); mantida
integralmente a lógica de login/logout Microsoft, `associateMicrosoftUserWithScale`,
`UserLoginResult`, mensagens de erro/status transitórias da própria ação.

## 11. Aplicativo

`AppUpdateCard`: removido `Text("Aplicativo", ...)` (duplicava a seção);
"Versão atual: X (Y)" → "Versão X (Y)"; botão "Atualizar aplicativo" →
"Verificar atualização" (mais preciso: o botão primeiro CHECA se há
atualização, só baixa/instala se houver — `AppUpdateManager.checkDownloadAndInstall()`
inalterado).

## 12. Administração / Ferramentas locais

Confirmado: nenhuma chamada a `AdminScaleCard`/`DemoModeCard`/
`ImportScaleEntryCard`/`LocalStorageCard` foi reintroduzida — continuam
definidas no arquivo (lógica OneDrive ADM, Dropbox ADM, importação manual,
Modo Demo 100% intacta), só sem ponto de entrada na UI normal, exatamente
como já estava antes desta fase (FASE 7K-3E-R2.1/R2 — ver
`CHECKPOINT-FASE-7K-3E-R2-TESTE-REAL.md` seção 23.1).

## 13. Redução de scroll

Cards eliminados: "Identidade da escala" (inteiro), "Resumo" (inteiro).
Linhas eliminadas: "Analista" (×2), "Status: Ativas/Inativas" (virou chip
inline), títulos de card duplicados (×3: Notificações, Conta, Aplicativo).
Nenhuma fonte/espaçamento base do design system foi alterada — a redução de
altura vem inteiramente de conteúdo removido, não de compressão visual.

## 14. Componentização

Extraídos como composables privados novos: `ProfileHeaderCard`,
`ScheduleSummaryCard`, `StatusChip`. `AccountSection` é o
`UserMicrosoftAccountCard` renomeado (mesmo corpo, trimado). Nenhuma
abstração nova além do que a reorganização pediu — sem introduzir
ViewModel, estado compartilhado novo ou camada de dados adicional.

## 15. Testes

`PauseWindowTest` (da FASE 7K-3E-R2.1) e toda a suíte existente continuam
passando sem alteração — nenhuma lógica não-visual foi extraída nesta fase,
então nenhum teste novo foi necessário (conforme instrução explícita da
seção 35 do prompt: só testar se extrair lógica não visual).

## 16. Builds

```
./gradlew test                    → SUCCESSFUL
./gradlew assembleDebug            → SUCCESSFUL
./gradlew assembleRelease          → SUCCESSFUL
./gradlew validateSigningRelease   → SUCCESSFUL
./scripts/build-release-staging.sh → Firebase target OK (escala-ici-staging), SUCCESSFUL
git diff --check                   → sem erros
```

APK de teste, primeira geração via `scripts/build-release-staging.sh`
(revisão inicial, `versionCode`/`versionName` ainda não alterados, conforme
instrução explícita da seção 38 do prompt):

```
versionCode: 36 / versionName: 1.20.7
SHA-256: 9390a5d02f753c1ebcf340f6135122fc7d72217952f683980f3f2732d6ca58f9
```

Nessa primeira geração, o script imprimiu "Tamanho: 209M" — investigado:
`du -h` mede blocos de disco alocados, não o tamanho real do arquivo, e
neste filesystem reportou 209M para um APK cujo tamanho real
(`stat -c%s`) é ~80MB. Não é um problema do APK — é o comando errado no
script. Corrigido em `scripts/build-release-staging.sh` para usar
`stat -c%s` (bytes exatos + MB calculado), ver seção 20.

## 20. Publicação aprovada — versionCode 37 (1.20.8)

Após revisão, o usuário aprovou explicitamente gerar o APK/`version.json`
("da mesma maneira que já estava fazendo") — mesmo fluxo das fases
anteriores (7K-3E-R2.1/7K-3F): PATCH bump, build via
`scripts/build-release-staging.sh`, confirmação do Firebase target,
publicação local, documentação.

```
versionCode: 36 -> 37
versionName: 1.20.7 -> 1.20.8
```

APK confirmado (`aapt2 dump badging`): `applicationId=br.com.leorvergani.escalasoc`,
`versionCode=37`, `versionName=1.20.8`. Firebase target reconfirmado
`escala-ici-staging` (`scripts/verify-firebase-target.sh`, dentro do
próprio `build-release-staging.sh`).

```
Tamanho real: 84015861 bytes (80.1 MB, via stat -c%s — não du -h)
SHA-256: 28c4789afb5921c52f2be89bb9e7fd665cbbf16bb4441ef0e61b655beb5512d0
```

Publicado em `/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`;
`version.json` local atualizado (`versionCode: 37`, `versionName: "1.20.8"`,
`releaseNotes`/`changelog` descrevendo a reorganização do Perfil). Upload
real para o Dropbox público continua sendo ação manual do usuário.

### 20.1 Correção no script de build (bug real encontrado)

`scripts/build-release-staging.sh` usava `du -h "$APK_PATH" | cut -f1` para
reportar o tamanho do APK — neste ambiente, `du` mede blocos de disco
alocados, que divergem do tamanho real do arquivo (209M relatado duas vezes
para um APK de ~80MB real, mesmo SHA-256 batendo corretamente nas duas
vezes — só o número de tamanho estava errado). Corrigido para usar
`stat -c%s` (bytes exatos) com um `awk` calculando o valor em MB para
leitura humana. Não afeta a build em si nem o APK gerado — só a linha de
log do script.

## 17. Teste físico

**Pendente** — screenshots/teste no celular real ainda não foram feitos
nesta fase (só validação de build/compilação). Recomendado antes de
aprovar publicação: conferir visualmente em pelo menos uma largura pequena
(360dp) que nada ficou cortado, especialmente o card de identidade
(nome+e-mail+status na mesma linha) e os chips de "Entrada do turno"/"Pausa".

## 18. Arquivos alterados

**Novo**: `CHECKPOINT-FASE-7K-3G-PERFIL-ORGANIZADO.md`.

**Modificado**:
- `app/src/main/java/br/com/leorvergani/escalasoc/ui/settings/SettingsScreen.kt`
  (reorganização completa da tela Perfil, composables extraídos/removidos
  conforme seções 5-14 acima).
- `app/build.gradle.kts` (`versionCode`/`versionName` 36/1.20.7 -> 37/1.20.8,
  seção 20).
- `scripts/build-release-staging.sh` (correção do bug de tamanho do APK,
  seção 20.1).

## 19. Git

- Branch: `feature/fase-7k3g-perfil-organizado`.
- Commit: **NÃO** — usuário aprovou gerar o APK/`version.json` de teste,
  mas ainda não pediu explicitamente para commitar o código; working tree
  continua com essas alterações pendentes de revisão/commit.
- Push: NÃO.
- Merge: NÃO.

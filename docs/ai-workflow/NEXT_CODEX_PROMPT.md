# Próximo prompt para o Codex

- Fase: FASE 7d-1 — Importador planilha → preview em memória (sem Firestore, sem UI)
- Gerado em: 2026-07-06
- Gerado por: Claude (arquiteto/revisor do MODO MAESTRO AUTOMÁTICO)
- Branch esperada: `feature/troca-escala-microsoft-firebase`
- Motivação: FASE 7c já criou os repositórios Firestore da escala. Antes de gravar qualquer coisa no Firebase, esta fase cria só a camada que converte o resultado do parser atual (`ScaleWorkbookParser`/`PlantaoWorkbookParser`) para os modelos novos (`data/schedule/`), como um preview em memória — sem gravar, sem publicar, sem UI. É a fase 7d-1 de um plano maior; 7d-2 (gravação no Firestore) e 7e (UI ADM) vêm depois, não agora.

Depois de executar, escreva o resultado em `docs/ai-workflow/CODEX_RESULT.md`.

---

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo, leia por completo:
- `docs/spec/01-REGRAS-DO-PROJETO.md`
- `docs/spec/20-ESCALA-FIREBASE-MIGRACAO.md`
- `docs/spec/21-ESCALA-JORNADAS-PLANTOES-DASHBOARD.md`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/parser/ScaleWorkbookParser.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/parser/PlantaoWorkbookParser.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/parser/ScaleParseResult.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/domain/model/ShiftDay.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/domain/model/ShiftType.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/domain/model/PlantaoShift.kt` (contém também `PlantaoData`)
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleModels.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/ScheduleEnums.kt`
- `app/src/test/java/br/com/leorvergani/escalasoc/data/parser/ScaleWorkbookParserReferenceTest.kt` (mostra como um teste JVM já chama o parser contra um arquivo real, sem mock de Android)

Objetivo: criar conversores puros que reaproveitam os parsers já existentes e produzem objetos de "preview" nos modelos de `data/schedule/`. Nada é gravado no Firestore, nada aparece em tela.

## Ponto crítico sobre o parser da escala (leia com atenção)

`ScaleWorkbookParser.parse(file, fileName, extension, selectedCollaborator)` retorna `days: List<ShiftDay>` **só do colaborador selecionado** (ou do fallback `"lvergani"`/primeiro da lista, se `selectedCollaborator` for `null`). Ele **não** retorna a escala de todos os colaboradores de uma vez.

Para converter a escala inteira (todos os membros), o importador deve:
1. chamar `parse(file, fileName, extension, selectedCollaborator = null)` uma vez — chamado aqui de "discovery" — para obter `collaborators` (lista completa de nomes), `periodStart`/`periodEnd`, `warnings`/`errors` de nível de arquivo (abas ausentes, etc.);
2. depois, para cada nome em `discovery.collaborators`, chamar `parse(file, fileName, extension, selectedCollaborator = nome)` de novo, e usar o `days` retornado para gerar as `ScheduleAssignment` daquele membro.

Isso significa chamar `parse(...)` `N+1` vezes (N = número de colaboradores), reabrindo o arquivo a cada chamada — é esperado e aceitável para uma planilha mensal (dezenas de linhas). **Não alterar o parser para aceitar múltiplos colaboradores de uma vez** — isso seria alterar `ScaleWorkbookParser.kt`, fora do escopo.

## Escopo desta fase

Criar pacote novo: `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/`

### 1. `ScheduleImportPreview.kt`

```kotlin
package br.com.leorvergani.escalasoc.data.schedule.importer

import br.com.leorvergani.escalasoc.data.schedule.Member
import br.com.leorvergani.escalasoc.data.schedule.OnCallAssignment
import br.com.leorvergani.escalasoc.data.schedule.OnCallPeriod
import br.com.leorvergani.escalasoc.data.schedule.ScheduleAssignment
import br.com.leorvergani.escalasoc.data.schedule.SchedulePeriod

data class ScheduleImportPreview(
    val teamId: String,
    val teamName: String,
    val sourceFileName: String,
    val period: SchedulePeriod?,
    val members: List<Member>,
    val assignments: List<ScheduleAssignment>,
    val warnings: List<String>,
    val errors: List<String>
)

data class OnCallImportPreview(
    val teamId: String,
    val teamName: String,
    val sourceFileName: String,
    val period: OnCallPeriod?,
    val assignments: List<OnCallAssignment>,
    val warnings: List<String>,
    val errors: List<String>
)
```

`period` é nulo quando a conversão falha antes de conseguir montar um período (arquivo sem abas esperadas, sem colaboradores, sem plantões) — nesse caso `errors` explica o motivo e `members`/`assignments` ficam vazios. Isso evita usar `!!` ou lançar exceção dentro do conversor.

### 2. `ScheduleImportConverter.kt`

Converte o resultado do `ScaleWorkbookParser` (chamado várias vezes, ver seção acima) em `ScheduleImportPreview`.

```kotlin
class ScheduleImportConverter(
    private val parser: ScaleWorkbookParser = ScaleWorkbookParser()
) {
    fun convert(
        file: File,
        fileName: String,
        extension: String,
        teamId: String,
        teamName: String
    ): ScheduleImportPreview {
        // implementação abaixo
    }
}
```

Regras de conversão:

- **Discovery**: chamar `parser.parse(file, fileName, extension, selectedCollaborator = null)`. Se `discovery.errors` não estiver vazio, ou `discovery.collaborators` estiver vazio, ou `discovery.periodStart`/`periodEnd` forem `null`, retornar `ScheduleImportPreview` com `period = null`, `members = emptyList()`, `assignments = emptyList()`, propagando `discovery.warnings`/`discovery.errors` (mais uma mensagem própria se fizer sentido, ex. "Nenhum colaborador encontrado para montar o preview.").
- **`periodId`**: determinístico, formato `"${teamId}_${yyyyMM}"`, onde `yyyyMM` vem de `discovery.periodStart` formatado com `DateTimeFormatter.ofPattern("yyyyMM")`. Exemplo: `"soc_202606"`.
- **`SchedulePeriod`**: `periodId` acima; `teamId`; `name = "Escala ${discovery.periodStart} a ${discovery.periodEnd}"` (usar `toString()` de `LocalDate`, formato ISO, sem depender de locale); `startDate = discovery.periodStart`; `endDate = discovery.periodEnd`; `sourceType = ScheduleSourceType.MANUAL_IMPORT`; `sourceFileId = null`; `active = false` (é só preview, nada foi publicado); `publishedAt = null`; `publishedBy = null`; `createdAt`/`updatedAt = Instant.now()` (mesmo instante reaproveitado para todos os objetos gerados nesta chamada).
- **`memberId`**: determinístico, gerado a partir do nome (`scaleName`) e do `teamId`, removendo acentos e caracteres não alfanuméricos:
  ```kotlin
  private fun buildMemberId(teamId: String, scaleName: String): String {
      val slug = java.text.Normalizer.normalize(scaleName, java.text.Normalizer.Form.NFD)
          .replace(Regex("\\p{Mn}+"), "")
          .lowercase(java.util.Locale.ROOT)
          .replace(Regex("[^a-z0-9]+"), "_")
          .trim('_')
      return "${teamId}_$slug"
  }
  ```
- **`Member`** por nome em `discovery.collaborators`: `memberId` (função acima), `teamId`, `displayName = scaleName`, `scaleName = scaleName` (o nome cru da planilha), `email = null`, `active = true`, `roles = emptyList()`, `defaultWorkPatternId = null`, `createdAt`/`updatedAt` = mesmo `Instant.now()` da fase.
- Para cada nome em `discovery.collaborators`, chamar `parser.parse(file, fileName, extension, selectedCollaborator = nome)` de novo; acumular `warnings`/`errors` desse resultado (evitar duplicar mensagens repetidas — pode usar `.distinct()` no final); para cada `ShiftDay` em `result.days`, gerar uma `ScheduleAssignment`.
- **Mapeamento `ShiftDay.type` → `AssignmentType`** (usar exatamente esta tabela, não improvisar):
  - `MANHA`, `TARDE`, `NOITE`, `MADRUGADA`, `HORA_EXTRA` (todos com `isWorkShift = true`) → `WORK_SHIFT`
  - `FOLGA` → `OFF`
  - `FERIAS` → `VACATION`
  - `AFASTAMENTO` → `ABSENCE`
  - `BH` → `OFF`
  - `ANIVERSARIO` → `OFF`
  - `INCONSISTENCIA`, `INDEFINIDO` → `NOTE_ONLY`
- **`shiftId`/`shiftName`**: só preenchidos quando `assignmentType == WORK_SHIFT`, vindos direto do enum: `shiftId = day.type.code`, `shiftName = day.type.label`. Nos demais casos, `null`.
- **`startDateTime`/`endDateTime`**: só quando `day.startTime`/`day.endTime` não forem `null` (ou seja, turnos com horário fixo — não se aplica a `HORA_EXTRA`, que não tem hora fixa no parser atual). Construir com `LocalTime.parse(day.startTime)`/`LocalTime.parse(day.endTime)` (formato `"HH:mm"`, já usado pelo parser) combinados com `day.date`. Se `day.crossesMidnight` for `true`, `endDateTime` usa `day.date.plusDays(1)` em vez de `day.date`.
- **`reason`**: para `OFF`/`VACATION`/`ABSENCE`, usar `day.sourceStatus ?: day.label`. Para os demais tipos, `null`.
- **`note`**: sempre `day.notes` (pode ser `null`).
- **`assignmentId`**: determinístico, `"${memberId}_${date em formato ISO (yyyy-MM-dd)}"`.
- **`ScheduleAssignment`** restante: `teamId`, `periodId` (o mesmo de `SchedulePeriod`), `memberId`, `memberEmail = null` (não depender de login/usuário), `scaleName` (nome cru), `date = day.date`, `locationMode = LocationMode.NOT_APPLICABLE`, `dailyHours = null`, `breakStartDateTime = null`, `breakEndDateTime = null`, `sourceFileId = null`, `createdAt`/`updatedAt` = mesmo `Instant.now()`.

### 3. `OnCallImportConverter.kt`

Converte o resultado do `PlantaoWorkbookParser` em `OnCallImportPreview`.

```kotlin
class OnCallImportConverter(
    private val parser: PlantaoWorkbookParser = PlantaoWorkbookParser()
) {
    fun convert(
        file: File,
        extension: String,
        sourceFileName: String,
        teamId: String,
        teamName: String,
        plantaoLabel: String? = null
    ): OnCallImportPreview {
        // implementação abaixo
    }
}
```

Regras de conversão:

- `PlantaoWorkbookParser.parse(file, extension, source)` **lança exceção** (`IllegalArgumentException`/`IllegalStateException`) em vez de retornar erros numa lista — envolver a chamada em `try/catch (e: Exception)` e, em caso de falha, retornar `OnCallImportPreview` com `period = null`, `assignments = emptyList()`, `errors = listOf(e.message ?: "Falha ao ler arquivo de plantão.")`.
- `label`: usar `plantaoLabel` se não for nulo/branco; caso contrário, usar o texto fixo `"Plantão"` (nunca `"Plantão COSI"` — ver `docs/spec/21`, seção 3).
- `periodId`: `"${teamId}_oncall_${yyyyMM}"`, onde `yyyyMM` vem de `data.startDateTime.toLocalDate()` formatado como `"yyyyMM"`.
- `OnCallPeriod`: `periodId` acima; `teamId`; `name = "Plantão ${data.startDateTime.toLocalDate()} a ${data.endDateTime.toLocalDate()}"`; `startDate = data.startDateTime.toLocalDate()`; `endDate = data.endDateTime.toLocalDate()`; `sourceType = ScheduleSourceType.MANUAL_IMPORT`; `active = false`; `sourceFileId = null`; `publishedAt = null`; `publishedBy = null`; `createdAt`/`updatedAt = Instant.now()`.
- Para cada `PlantaoShift` em `data.shifts`, gerar um `OnCallAssignment`: `onCallId = "${teamId}_${shift.id}"` (reaproveita o `id` já determinístico do `PlantaoShift`); `teamId`; `periodId`; `memberId = null`; `memberEmail = null`; `scaleName = shift.plantonista`; `startDateTime = shift.startDateTime`; `endDateTime = shift.endDateTime`; `label` (definido acima); `sourceFileId = null`; `active = true`; `notes = shift.source`; `createdAt`/`updatedAt = Instant.now()`.
- `warnings` do preview = `data.warnings` (podem vir vazios); `errors` vazio quando o parse tiver sucesso.

### 4. Função de smoke test local (sem UI)

No mesmo pacote, arquivo `LocalFixtureImportPreview.kt`:

```kotlin
data class LocalFixtureImportPreview(
    val schedule: ScheduleImportPreview,
    val onCall: OnCallImportPreview
)

suspend fun buildLocalFixturePreview(
    scaleFile: File,
    plantaoFile: File,
    teamId: String = "soc",
    teamName: String = "SOC"
): LocalFixtureImportPreview = withContext(Dispatchers.IO) {
    val schedule = ScheduleImportConverter().convert(
        file = scaleFile,
        fileName = scaleFile.name,
        extension = scaleFile.extension,
        teamId = teamId,
        teamName = teamName
    )
    val onCall = OnCallImportConverter().convert(
        file = plantaoFile,
        extension = plantaoFile.extension,
        sourceFileName = plantaoFile.name,
        teamId = teamId,
        teamName = teamName
    )
    LocalFixtureImportPreview(schedule, onCall)
}
```

Isso não é chamado por nenhuma tela — é só uma função utilitária pronta para uso manual/futuro.

## Validação obrigatória com os fixtures reais

Os arquivos abaixo são fixtures **locais**, fora do repositório:

- `/home/lvergani/Downloads/Escala-SOC-Controle-Julho.xls`
- `/home/lvergani/Downloads/Relatorio-PlantaoCOSI.xls`

Para validar a conversão contra esses arquivos reais:

1. Criar um teste JVM **temporário** em `app/src/test/java/br/com/leorvergani/escalasoc/data/schedule/importer/LocalFixtureImportPreviewManualCheckTest.kt`, que:
   - usa `org.junit.Assume.assumeTrue(file.exists())` para os dois arquivos (`File("/home/lvergani/Downloads/Escala-SOC-Controle-Julho.xls")` e `File("/home/lvergani/Downloads/Relatorio-PlantaoCOSI.xls")`), pulando o teste sem falhar caso algum não exista nesta máquina;
   - chama `buildLocalFixturePreview(...)` com `runBlocking` (ou `runTest`, o que já estiver disponível nas dependências de teste do projeto — verificar antes de adicionar dependência nova);
   - imprime com `println` (não precisa de assert forte, é só para gerar evidência no console): nome do time, `periodStart`/`periodEnd` da escala, quantidade de `members`, quantidade de `assignments`, quantidade de `warnings`/`errors` da escala, e o mesmo para o plantão (`periodStart`/`periodEnd`, quantidade de `assignments`, `warnings`/`errors`).
2. Rodar `./gradlew testDebugUnitTest --tests "br.com.leorvergani.escalasoc.data.schedule.importer.LocalFixtureImportPreviewManualCheckTest"` e capturar a saída completa (incluindo os `println`) para colar no relatório final.
3. **Depois de capturar a saída, apagar esse arquivo de teste** (`LocalFixtureImportPreviewManualCheckTest.kt`) antes de finalizar — ele referencia um caminho absoluto pessoal (`/home/lvergani/Downloads/...`) que não deve ficar commitado nem quebrar build/CI em outra máquina. Ele serve só para gerar a evidência desta fase, não para ficar no repositório.

Se algum dos dois arquivos não existir no momento da execução, reportar isso claramente no `CODEX_RESULT.md` em vez de travar a entrega.

## Regras obrigatórias

- não alterar `ScaleWorkbookParser.kt`, `PlantaoWorkbookParser.kt`, `ShiftDay.kt`, `ShiftType.kt`, `PlantaoShift.kt`, `ScaleParseResult.kt`;
- não alterar `data/schedule/ScheduleModels.kt`, `ScheduleEnums.kt`, nem nenhum repositório/mapper já existente em `data/schedule/`;
- não criar mapper Firestore nesta fase (isso é a fase seguinte, 7d-2);
- não gravar nada no Firebase/Firestore;
- não publicar nenhum período;
- não criar UI, tela, dashboard;
- não alterar `CalendarScreen`, `PlantaoScreen`;
- não alterar Dropbox, OneDrive ou atualização do app;
- não copiar os arquivos `.xls` de fixture para dentro do projeto, não commitá-los, não movê-los;
- não usar Hilt, Room, Retrofit ou WorkManager;
- não alterar `versionCode`/`versionName`;
- não copiar APK, não atualizar `version.json`.

Arquivos que você PODE criar (permanentes):
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/ScheduleImportPreview.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/ScheduleImportConverter.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/OnCallImportConverter.kt`
- `app/src/main/java/br/com/leorvergani/escalasoc/data/schedule/importer/LocalFixtureImportPreview.kt`

Arquivo temporário (criar, usar para validação, depois apagar antes de finalizar):
- `app/src/test/java/br/com/leorvergani/escalasoc/data/schedule/importer/LocalFixtureImportPreviewManualCheckTest.kt`

Nenhum outro arquivo do projeto deve ser modificado.

## Validação de build

- rodar `./gradlew clean assembleDebug`;
- rodar o teste temporário conforme descrito acima, capturar saída, depois apagar o arquivo de teste;
- `git diff --check` limpo;
- `git status` não deve mostrar nenhum arquivo `.xls`.

## Entrega final obrigatória (escreva isso em `docs/ai-workflow/CODEX_RESULT.md`)

- listar os 4 arquivos permanentes criados e um resumo do que cada um faz;
- explicar, em texto, como `ScaleParseResult` (chamado N+1 vezes) vira um único `ScheduleImportPreview`;
- explicar como `PlantaoData` vira `OnCallImportPreview`;
- colar a saída do teste temporário rodado contra os fixtures reais (contagem de members/assignments/warnings/errors e período, para escala e plantão) — ou explicar claramente se algum fixture não foi encontrado;
- confirmar que o arquivo de teste temporário foi apagado ao final;
- colar a saída final do `./gradlew clean assembleDebug` (sucesso ou erro completo);
- confirmar que nenhum arquivo fora da lista permitida foi alterado, que `versionCode`/`versionName` não mudaram, e que nenhum `.xls` foi commitado;
- informar qualquer dúvida/bloqueio, inclusive qualquer inconsistência encontrada nos arquivos reais (nomes não reconhecidos, datas fora do esperado, etc.).
```

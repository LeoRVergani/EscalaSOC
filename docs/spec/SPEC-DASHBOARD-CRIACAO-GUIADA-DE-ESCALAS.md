# SPEC — Dashboard: Criação Guiada de Escalas

**Status:** pronta para implementação  
**Escopo:** Dashboard React + Firestore  
**Dependência:** `SPEC-DB-UNIVERSAL-TIMES-E-ESCALAS.md`  
**Objetivo:** transformar o botão **Criar escala** em um assistente que pergunta time, tipo, período e configuração e abre o editor com a estrutura correta.

## 1. Fluxo principal

```text
1. Time
2. Tipo de escala
3. Período e configuração
4. Membros e geração
5. Preview
6. Editor
7. Publicação
```

O fluxo serve para SOC, NOC, Redes, Segurança e novos times sem telas separadas.

## 2. Tela inicial

Ações:

```text
Criar escala
Importar planilha
Abrir escala existente
Gerenciar times
Gerenciar modelos
```

Filtros:

- time;
- tipo;
- período;
- estado;
- origem;
- última alteração.

Estados:

```text
Rascunho
Prévia pronta
Publicada
Arquivada
Com inconsistências
```

## 3. Wizard

### Etapa 1 — Time

Fonte: `teams`.

Card:

```text
Nome
Setor
Membros ativos
Tipos permitidos
Escala atual
Responsáveis
```

Regras:

- somente `active=true`;
- lista não hard-coded;
- bloquear avanço sem seleção;
- guardar seleção ao voltar.

### Etapa 2 — Tipo

Fonte:

```text
teams.allowedScheduleTypes
```

Opções:

```text
6x1
12x36
Horário comercial
Plantão
```

Cada opção mostra:

- explicação;
- regra principal;
- se usa escala normal ou plantão;
- template padrão;
- possibilidade de copiar período anterior.

Regras:

- exibir apenas tipos permitidos;
- sugerir `defaultScheduleType`;
- não gravar nada antes da confirmação.

### Etapa 3 — Período e configuração

Campos comuns:

```text
Data inicial
Data final
Nome do período
Modelo de trabalho
Copiar período anterior
Observações
```

Validações:

- fim não pode preceder início;
- período não pode estar vazio;
- avisar sobre sobreposição;
- permitir rascunhos sobrepostos;
- impedir dois períodos publicados ativos do mesmo time/tipo.

#### 3.1 6x1

Campos:

```text
Template de turnos
Descanso mínimo
Máximo de dias consecutivos
Usar escala anterior como base
Iniciar vazio
```

MVP rápido:

- não criar algoritmo inteligente de distribuição;
- criar grade do período;
- copiar assignments anteriores quando solicitado;
- caso contrário abrir grade vazia;
- validar 6 dias e descanso mínimo no preview.

#### 3.2 12x36

Campos:

```text
Turno de 12 horas
Data âncora de trabalho
Grupo inicial trabalhando
Alternância dia/noite, quando aplicável
```

Geração:

- âncora é dia trabalhado;
- próximo dia é folga;
- repetir ciclo;
- permitir ajustes individuais;
- validar sobreposição e 36h.

#### 3.3 Horário comercial

Campos:

```text
Dias úteis
Entrada
Saída
Intervalo
Feriados e exceções
```

Geração:

- preencher dias úteis;
- fins de semana como folga;
- permitir exceções;
- sem algoritmo de rodízio.

#### 3.4 Plantão

Campos:

```text
Período
Horário padrão inicial
Horário padrão final
Permitir atravessar meia-noite
Modelo vazio ou rodízio simples
```

Resultado:

- criar `oncall_periods`;
- abrir editor de `oncall_assignments`;
- não criar `schedule_periods` para plantão puro.

### Etapa 4 — Membros

Fonte:

```text
members onde teamIds contém teamId e active=true
```

Funções:

- selecionar todos;
- remover membro somente desta escala;
- pesquisar;
- ordenar;
- papel exibido;
- turno inicial;
- âncora individual.

Regras:

- remover da escala não altera cadastro;
- membro inativo não entra automaticamente;
- avisar quando não há membros ativos;
- ainda não gravar no Firestore.

### Etapa 5 — Preview

Resumo:

```text
Time
Tipo
Período
Membros
Assignments
Folgas
Conflitos críticos
Atenções
Template
```

Validações:

- duplicidade;
- membro ausente;
- turno inexistente;
- data fora do período;
- descanso mínimo;
- sequência 6x1;
- ciclo 12x36;
- horário comercial em dia proibido;
- plantão sobreposto;
- fim anterior ao início.

Ações:

```text
Voltar e corrigir
Gerar rascunho
Cancelar
```

Não publicar diretamente.

## 4. Geração do rascunho

### Escalas normais

Criar:

```text
schedule_periods
schedule_assignments
```

Campos obrigatórios:

```text
status = DRAFT
active = false
source = DASHBOARD
schemaVersion = 2
```

### Plantão

Criar:

```text
oncall_periods
oncall_assignments
```

Campos:

```text
status = DRAFT
active = false
schemaVersion = 2
```

Usar lotes com progresso e retomada quando necessário.

## 5. Editor

Abrir filtrado por:

```text
time
período
tipo
```

Cabeçalho:

```text
Time
Tipo
Período
Estado
Fonte
Salvar
Validar
Publicar
Exportar
Modo compacto
Recolher filtros
```

A lista de membros permanece no topo. Drag-and-drop é usado quando aplicável.

Todo controle deve ser:

- funcional;
- oculto;
- ou desabilitado com explicação.

Nenhum botão decorativo.

## 6. Comportamento do editor

### 6x1

- grade mensal;
- turnos;
- folga;
- férias;
- observações;
- alerta de seis dias;
- alerta de descanso mínimo.

### 12x36

- grade mensal;
- trabalho/folga destacados;
- âncora de ciclo;
- alerta de quebra de ciclo;
- alerta de sobreposição.

### Horário comercial

- dias úteis;
- fins de semana;
- exceções;
- férias;
- treinamentos;
- intervalo.

### Plantão

- editor de início/fim;
- atravessar meia-noite;
- lista cronológica;
- sobreposição;
- resumo mensal.

## 7. Publicação

```text
DRAFT
→ validar
→ PREVIEW
→ confirmar
→ PUBLISHED + active=true
→ período anterior ARCHIVED + active=false
```

A publicação deve:

1. revalidar;
2. bloquear críticos;
3. permitir atenções com confirmação;
4. ativar o novo período;
5. arquivar o anterior do mesmo time/tipo;
6. gravar `publishedAt`;
7. registrar auditoria;
8. preservar histórico.

O KMP lê somente períodos `PUBLISHED + active=true`.

## 8. Importação

O wizard não substitui XLS/XLSX.

Entrada:

```text
Criar pela estrutura
Importar planilha
```

A importação deve:

- escolher time;
- detectar ou perguntar tipo;
- gerar preview;
- usar os mesmos validadores;
- produzir o mesmo schema;
- registrar `source_files` e `import_jobs`.

Não manter dois modelos finais.

## 9. Gerenciar times

Tela `Organização > Times`.

Campos:

```text
Nome
Código
Setor
Ativo
Responsáveis
Tipos permitidos
Tipo padrão
Modelo padrão
Ordem
```

Alterações não mudam períodos antigos.

## 10. Gerenciar modelos

Tela `Modelos de escala`.

Funções:

- listar `work_patterns`;
- criar;
- editar;
- duplicar;
- ativar/desativar;
- associar a time;
- escolher turnos;
- configurar regras.

No MVP, usar formulários próprios para os quatro tipos, sem editor JSON.

## 11. Melhorias gerais do Dashboard

- Home com resumo por time.
- Botão principal `Criar escala`.
- Filtros persistentes.
- Últimas escalas.
- Escalas com conflitos.
- Período publicado atual.
- Layout responsivo.
- Modo compacto.
- Painéis recolhíveis.
- Indicador de salvamento.
- Aviso offline.
- Preview obrigatório.
- Histórico sem exclusão destrutiva.
- Mensagens simples.
- Confirmação antes de substituir período ativo.

## 12. Impacto no KMP

Web/PWA e Android devem:

- exibir time;
- reconhecer `scheduleType`;
- renderizar 6x1, 12x36 e horário comercial no calendário;
- renderizar plantão na área própria;
- ler `shift_definitions`;
- não assumir SOC;
- mostrar fonte e sincronização;
- preservar cache e arquivo local;
- ignorar rascunhos.

## 13. Fases

### DASH-WIZARD-0

- modelos de tipo;
- leitura de times e tipos;
- wizard sem escrita;
- testes de navegação.

### DASH-WIZARD-1

- geradores dos quatro tipos;
- criação de rascunhos.

### DASH-WIZARD-2

- editor;
- validação;
- salvamento.

### DASH-WIZARD-3

- preview;
- publicação;
- arquivamento;
- auditoria.

### KMP-SCHEDULE-TYPES-1

- reconhecer os quatro tipos;
- UI genérica;
- turnos remotos;
- compatibilidade antiga.

## 14. Critérios de aceite

- `Criar escala` abre wizard.
- Times vêm do Firestore.
- Tipos vêm da configuração do time.
- Quatro tipos possuem formulários próprios.
- 6x1 gera grade editável.
- 12x36 gera ciclo pela âncora.
- Horário comercial preenche dias úteis.
- Plantão usa coleções próprias.
- Tudo começa como rascunho.
- Preview detecta conflitos.
- Publicação não apaga histórico.
- KMP lê somente publicado.
- Importação existente continua.
- Nenhum fluxo legado é removido.

# 32 — KMP Lab Visual + XLS + Web para Apresentacao

**Fase:** 9c-planejamento — POC apresentavel do Escala ICI em KMP paralelo
**Status:** Documentacao apenas. Nenhum codigo Android, dashboard, Gradle do app principal, Firebase, MSAL, parser XLS do app real, versao ou APK foi alterado nesta fase.

---

## 1. Objetivo

Evoluir o laboratorio KMP paralelo `EscalaICI-KMP-Lab` para uma versao demonstravel do app, com visual o mais fiel possivel ao app Android atual, importacao de arquivo XLS e execucao Web/Wasm no navegador.

Essa versao deve servir para apresentacao interna e validacao de viabilidade tecnica, sem substituir o app Android atual e sem tocar no dashboard React.

## 2. Regra de isolamento

Esta iniciativa deve continuar fora do app principal:

```text
/home/lvergani/AndroidStudioProjects/EscalaICI-KMP-Lab
```

Nao alterar:

- `app/` do Android principal;
- `app/build.gradle.kts`;
- parser XLS real do Android;
- MSAL;
- Firebase Android SDK;
- dashboard React/Vite;
- fluxo de atualizacao APK/Dropbox;
- versao do app Android principal.

O laboratorio pode ter seus proprios arquivos, dependencias, parser experimental e UI propria, mas a UI deve copiar a aparencia e a organizacao do app Android atual sempre que isso for viavel sem mover codigo.

## 3. O que ja existe

### FASE 9a

A spec estrategica existe em:

```text
docs/spec/27-KMP-PWA-IOS-ESTRATEGIA.md
```

Ela documenta a direcao KMP/PWA/iOS, os limites de plataforma e o plano gradual.

### FASE 9b

O laboratorio separado existe em:

```text
/home/lvergani/AndroidStudioProjects/EscalaICI-KMP-Lab
```

O laboratorio ja valida:

- target Android;
- target Web/Wasm;
- `commonMain`;
- UI Compose Multiplatform simples;
- mock de usuario `lvergani`;
- mock de time `SOC`;
- lista mock de 7 dias;
- botao `Atualizar mock`;
- PWA basico com `manifest.json`, `service-worker.js` e icone placeholder.

Validacoes ja registradas no README do laboratorio:

- `./gradlew :composeApp:assembleDebug`;
- `./gradlew :composeApp:wasmJsBrowserDistribution`;
- `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`;
- app Android do lab abriu no emulador;
- Web/Wasm respondeu em `http://localhost:8080/`.

## 4. O que falta nas specs atuais

A spec 27 cobre estrategia ampla, mas ainda nao detalha uma POC apresentavel com:

- visual mais parecido com o app real;
- paridade visual com o app Android atual para apresentacao;
- importacao de XLS dentro do laboratorio KMP;
- browser file picker para Web/Wasm;
- parser XLS experimental separado do parser Android real;
- dados reais da planilha convertidos para modelos KMP mockados/locais;
- fluxo de demonstracao para chefia;
- checklist objetivo de apresentacao;
- limites claros entre POC e produto.

Esta spec preenche essa lacuna.

## 5. Escopo da POC apresentavel

Criar uma versao do laboratorio com:

- tela inicial com identidade visual `Escala ICI`;
- visual alinhado ao app Android atual;
- navegacao inferior parecida com `Hoje`, `Escala`, `Importar`, `Alertas` e `Perfil`;
- card `Hoje`;
- card `Proximo turno`;
- resumo da semana;
- lista/calendario simples do periodo importado;
- tela ou painel `Importar XLS`;
- selecao de arquivo XLS no Android do lab;
- selecao de arquivo XLS no navegador Web/Wasm, se a biblioteca permitir;
- leitura experimental da planilha para preencher a escala;
- fallback para mock quando nao houver arquivo importado;
- mensagens claras de erro/limite para arquivos nao suportados;
- Web/Wasm rodando localmente para apresentacao.

## 6. Paridade visual com o Android atual

A POC deve mirar uma experiencia visual praticamente identica ao app Android atual, dentro dos limites do Compose Multiplatform.

Elementos a reproduzir:

- nome `Escala ICI`;
- paleta escura/verde-azulada usada no app atual;
- cards arredondados e hierarquia visual dos cards do Android;
- tela `Hoje` com usuario, proximo turno, clima quando mockado, resumo da semana e eventos;
- abas inferiores `Hoje`, `Escala`, `Importar`, `Alertas`, `Perfil`;
- lista/resumo semanal com dias e letras de turno;
- textos e rotulos em portugues iguais ou muito proximos;
- estados vazios e mensagens de erro no mesmo tom do app;
- visual responsivo no navegador, sem parecer dashboard administrativo.

Regras importantes:

- nao copiar arquivos de UI do app principal;
- nao mover componentes Compose do Android real;
- recriar no laboratorio apenas o necessario para demonstracao;
- quando houver diferenca entre Android e Web/Wasm, priorizar consistencia visual na apresentacao;
- documentar no README do laboratorio qualquer divergencia visivel.

## 7. Fora do escopo

Nao fazer nesta POC:

- login MSAL real;
- Firebase real;
- sync global;
- cache oficial do app;
- update APK;
- Dropbox;
- OneDrive/Graph;
- publicacao em loja;
- dashboard React;
- troca real de escala;
- notificacoes reais;
- iOS compilavel;
- migracao do app Android real para KMP.

## 8. Estrategia de XLS

O parser XLS do app Android real nao deve ser movido agora.

Para o laboratorio, existem duas alternativas aceitaveis:

### Opcao A — Parser experimental no KMP Lab

Criar um parser simples, proprio do laboratorio, para ler apenas o necessario da planilha de escala:

- nomes dos escalistas;
- dias do periodo;
- turnos basicos;
- folgas;
- observacoes simples, se for barato.

Vantagem: valida rapidamente a apresentacao.

Risco: pode divergir do parser oficial.

Mitigacao: deixar claro na UI e no README que e parser experimental da POC.

### Opcao B — Conversao intermediaria

Usar uma conversao local para JSON/CSV antes do KMP, e o laboratorio le esse formato.

Vantagem: mais facil de suportar no Web/Wasm.

Risco: reduz o impacto da demo, porque nao prova importacao XLS direta.

Recomendacao inicial: tentar a Opcao A. Se Web/Wasm bloquear leitura XLS por biblioteca, documentar limite e usar Opcao B apenas como fallback.

## 9. Bibliotecas e viabilidade tecnica

Antes de implementar, avaliar no laboratorio:

- se existe biblioteca Kotlin Multiplatform/Wasm viavel para XLS;
- se uma biblioteca JVM usada no Android tambem funciona no Wasm;
- se o navegador consegue entregar bytes do arquivo via file picker;
- se o tamanho do bundle Web/Wasm continua aceitavel para apresentacao;
- se o parser pode ficar em `commonMain` ou precisa de implementacoes separadas em `androidMain` e `wasmJsMain`.

Decisao esperada:

- modelos e normalizacao em `commonMain`;
- leitura de arquivo por plataforma;
- parser em `commonMain` somente se a biblioteca for realmente multiplataforma;
- caso contrario, parser experimental duplicado por plataforma ou conversao intermediaria.

## 10. Modelo minimo para a demo

Adicionar ou evoluir no laboratorio:

- `ImportedSchedule`;
- `ImportedScheduleDay`;
- `ImportedMember`;
- `ImportedShift`;
- `ImportResult`;
- `ImportWarning`;
- `ImportError`.

Esses modelos ainda nao precisam ser os modelos oficiais finais da FASE 9c real. Eles devem ser pequenos e voltados para a demonstracao.

## 11. UI esperada

Tela principal:

- cabecalho `Escala ICI`;
- identificacao do usuario demonstrativo;
- time demonstrativo;
- bottom navigation com `Hoje`, `Escala`, `Importar`, `Alertas`, `Perfil`;
- card `Hoje`;
- card `Proximo turno`;
- card `Resumo da semana`;
- calendario/lista do periodo;
- botao ou aba `Importar XLS`.

Tela/painel de importacao:

- botao `Selecionar XLS`;
- nome do arquivo selecionado;
- status da leitura;
- quantidade de dias importados;
- quantidade de colaboradores encontrados;
- avisos de importacao;
- botao `Usar dados importados`;
- botao `Voltar para mock`.

## 12. Criterios de aceite

A POC sera considerada apresentavel quando:

- Android do laboratorio compilar;
- Web/Wasm do laboratorio compilar;
- Web/Wasm abrir no navegador local;
- UI estiver visualmente alinhada ao app Android atual;
- UI nao parecer apenas uma tela tecnica de teste;
- navegacao inferior e telas principais existirem no laboratorio;
- mock inicial funcionar sem arquivo;
- importacao XLS funcionar em pelo menos uma plataforma do laboratorio;
- se a importacao XLS nao funcionar no Web/Wasm, a limitacao estiver documentada e houver fallback;
- nenhum arquivo do app Android principal for alterado;
- nenhum arquivo do dashboard React for alterado;
- README do laboratorio explicar como rodar a apresentacao.

## 13. Comandos esperados

Android:

```bash
cd /home/lvergani/AndroidStudioProjects/EscalaICI-KMP-Lab
./gradlew :composeApp:assembleDebug
~/Android/Sdk/platform-tools/adb install -r composeApp/build/outputs/apk/debug/composeApp-debug.apk
~/Android/Sdk/platform-tools/adb shell am start -n br.com.leorvergani.escalaici.kmp.lab/.MainActivity
```

Web/Wasm:

```bash
cd /home/lvergani/AndroidStudioProjects/EscalaICI-KMP-Lab
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

URL esperada:

```text
http://localhost:8080/
```

## 14. Plano sugerido

| Fase | Escopo |
|---|---|
| 9c-0 | Criar esta spec de POC apresentavel. |
| 9c-1 | Recriar no KMP Lab o visual do app Android atual para apresentacao. |
| 9c-2 | Criar modelos minimos de importacao no `commonMain`. |
| 9c-3 | Implementar file picker Android no laboratorio. |
| 9c-4 | Implementar file picker Web/Wasm no laboratorio. |
| 9c-5 | Avaliar biblioteca XLS e implementar parser experimental. |
| 9c-6 | Conectar resultado importado na UI. |
| 9c-7 | Gerar README/checklist de apresentacao. |

## 15. Riscos

### XLS em Web/Wasm pode ser limitado

Mitigacao: manter fallback JSON/CSV ou importar XLS apenas no Android do lab e documentar o limite.

### Parser experimental pode divergir do parser real

Mitigacao: nao chamar de parser oficial; usar apenas para POC e apresentacao.

### Visual bonito pode virar reescrita prematura

Mitigacao: manter a POC pequena, sem login, sem Firebase e sem compromisso de substituir o app atual.

### Paridade visual pode induzir expectativa de paridade funcional

Mitigacao: marcar a versao como POC/laboratorio e explicar que login, Firebase, sync, notificacoes e troca real continuam fora desta entrega.

### Bundle Web/Wasm pode ficar grande

Mitigacao: aceitar para apresentacao local; medir antes de pensar em PWA publico.

## 16. Recomendacao

Seguir com uma POC paralela e apresentavel no KMP Lab, sem tentar migrar o app real agora.

Prioridade:

1. Visual convincente;
2. Rodar Web/Wasm em navegador;
3. Importar XLS ou demonstrar claramente o limite;
4. Documentar o que e POC e o que falta para produto real.

O app Android atual e o dashboard React continuam sendo os produtos funcionais. O KMP Lab e uma vitrine tecnica e uma trilha futura de evolucao.

# Prompt Base para Futuras Alterações

Use este prompt ao pedir próximas mudanças no projeto Escala SOC.

```markdown
Você está no projeto Android Escala SOC.

Antes de alterar qualquer coisa:
- leia `docs/spec/`;
- use o estado atual do código como fonte de verdade;
- respeite as regras em `docs/spec/01-REGRAS-DO-PROJETO.md`;
- trate parser, Dropbox, OneDrive ADM e atualização do app como áreas sensíveis.

Objetivo da mudança:
[descrever aqui a alteração desejada]

Regras obrigatórias:
- fazer mudança cirúrgica;
- preservar funcionalidades existentes;
- não redesenhar telas inteiras sem pedido explícito;
- não mexer no parser sem necessidade explícita;
- não mexer em Dropbox/OneDrive/update sem pedido explícito;
- não alterar horários oficiais;
- não salvar senha;
- não usar App Secret dentro do Android;
- não logar tokens;
- não quebrar importação manual;
- não quebrar "Procurar escalas";
- não quebrar atualização via `version.json`;
- não usar Hilt, Room, Retrofit ou WorkManager sem aprovação;
- manter nomes de arquivos originais.

Se houver alteração de código:
1. Atualizar `app/build.gradle.kts` conforme SemVer:
   - PATCH para correção pequena;
   - MINOR para melhoria/função nova;
   - MAJOR para mudança grande/quebra de fluxo.
2. Aumentar `versionCode` em +1.
3. Rodar:
   `./gradlew clean assembleDebug`
4. Copiar o APK para:
   `/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`
5. Criar/atualizar:
   `/home/lvergani/Downloads/dropbox_update_scripts/version.json`
6. Usar o link do APK:
   `https://www.dropbox.com/scl/fi/sgoi2ykk9m1c4ebw0ggwo/EscalaSOC-latest.apk?rlkey=jyhffmy7ir4stmhd04xkho83n&st=2sy7gzs6&dl=1`

Se a alteração for apenas documentação:
- não atualizar `versionCode`;
- não atualizar `versionName`;
- não gerar APK;
- não criar `version.json` de release.

Entrega final obrigatória:
- listar arquivos alterados;
- confirmar se alterou código do app;
- confirmar se alterou `versionCode/versionName`;
- informar se rodou build;
- informar se gerou APK/version.json;
- resumir como validar a mudança.
```

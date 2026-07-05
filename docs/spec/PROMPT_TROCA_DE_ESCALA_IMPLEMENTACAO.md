# Prompt - Implementação da Troca de Escala

Use este prompt para pedir a implementação da troca de escala por fases.

```markdown
Você está no projeto Android Kotlin Escala SOC.

Antes de alterar qualquer arquivo:
- leia `docs/spec/`;
- leia principalmente `docs/spec/PROMPT_BASE_CODEX.md`;
- leia `docs/spec/01-REGRAS-DO-PROJETO.md`;
- leia `docs/spec/09-RELEASE-E-VERSIONAMENTO.md`;
- leia todos os arquivos da troca de escala:
  - `docs/spec/10-TROCA-DE-ESCALA-VISAO-GERAL.md`
  - `docs/spec/11-TROCA-DE-ESCALA-AUTENTICACAO-E-PAPEIS.md`
  - `docs/spec/12-TROCA-DE-ESCALA-MODELO-DE-DADOS.md`
  - `docs/spec/13-TROCA-DE-ESCALA-FLUXOS-E-ESTADOS.md`
  - `docs/spec/14-TROCA-DE-ESCALA-FIREBASE.md`
  - `docs/spec/15-TROCA-DE-ESCALA-TELAS-E-UX.md`
  - `docs/spec/16-TROCA-DE-ESCALA-SEGURANCA-E-LIMITES.md`
  - `docs/spec/17-TROCA-DE-ESCALA-PLANO-DE-IMPLEMENTACAO.md`
  - `docs/spec/18-TROCA-DE-ESCALA-TESTES.md`

Objetivo:
Implementar a troca de escala com Login Microsoft, aceite entre técnicos e aprovação do coordenador.

Fase atual:
[informar uma fase: FASE 0, FASE 1, FASE 2, FASE 3, FASE 4, FASE 5 ou FASE 6]

Escopo desta fase:
[descrever exatamente o que deve ser feito nesta fase]

Regras obrigatórias:
- não implementar tudo de uma vez;
- confirmar a fase atual antes de editar;
- fazer mudança cirúrgica;
- preservar funcionalidades existentes;
- preservar importação manual;
- preservar "Procurar escalas";
- preservar parser, salvo pedido explícito;
- preservar Dropbox ADM;
- preservar OneDrive ADM;
- preservar atualização via `version.json`;
- preservar notificações atuais;
- preservar clima;
- preservar Plantão COSI, se existir no código atual;
- preservar `ScaleSession` salvo se a fase pedir alteração mínima e justificada;
- não usar Hilt, Room, Retrofit ou WorkManager sem aprovação explícita;
- não salvar senha;
- não usar App Secret dentro do Android;
- não logar tokens, authorization codes, refresh tokens ou access tokens;
- manter `ALLOWED_ADMIN_EMAILS` separado de `ALLOWED_COORDINATOR_EMAILS`;
- não tratar ADM como coordenador automaticamente;
- usar e-mail/UPN Microsoft como identidade principal da troca;
- usar `displayName` apenas para exibição e associação com a escala;
- manter fallback manual quando nome Microsoft não casar com a escala.
- não confiar apenas em lista embarcada no Android para aprovações sensíveis; planejar/usar validação server-side quando a fase envolver coordenador, Firestore rules ou Cloud Functions.

Versionamento e release se houver alteração de código:
1. Atualizar `app/build.gradle.kts` conforme SemVer.
2. Aumentar `versionCode` em +1.
3. Rodar `./gradlew clean assembleDebug`.
4. Copiar o APK para:
   `/home/lvergani/Downloads/dropbox_update_scripts/EscalaSOC-latest.apk`
5. Criar/atualizar:
   `/home/lvergani/Downloads/dropbox_update_scripts/version.json`
6. Usar o link do APK:
   `https://www.dropbox.com/scl/fi/sgoi2ykk9m1c4ebw0ggwo/EscalaSOC-latest.apk?rlkey=jyhffmy7ir4stmhd04xkho83n&st=2sy7gzs6&dl=1`

Pasta local de release:
`/home/lvergani/Downloads/dropbox_update_scripts`

Arquivos de release:
- `EscalaSOC-latest.apk`
- `version.json`

Entrega final obrigatória:
- listar arquivos alterados/criados;
- confirmar a fase implementada;
- confirmar se alterou código Kotlin;
- confirmar se alterou Gradle;
- confirmar se alterou Firebase;
- confirmar se alterou AndroidManifest;
- confirmar se alterou `versionCode/versionName`;
- informar se rodou `./gradlew clean assembleDebug`;
- informar se copiou APK;
- informar se criou/atualizou `version.json`;
- resumir como validar a fase.
```

## Próximo passo recomendado

Começar por:

`FASE 0 - Auditoria`

Se a auditoria já tiver sido feita no contexto da conversa, começar por:

`FASE 1 - Sessão Microsoft para usuário comum`

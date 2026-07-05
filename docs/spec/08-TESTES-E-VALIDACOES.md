# Testes e Validações

Use este checklist em alterações futuras. Para esta etapa de documentação, não há necessidade de build, APK ou validação funcional em aparelho.

## Importação

- [ ] Escolher arquivo manual pelo seletor Android.
- [ ] Validar arquivo `.xls`.
- [ ] Validar erro para arquivo inválido/vazio/grande.
- [ ] Verificar card "Escala analisada e salva".
- [ ] Verificar abas `Escala` e `Escalistas`.
- [ ] Verificar período detectado.
- [ ] Verificar dias processados.
- [ ] Validar técnico selecionado.
- [ ] Trocar técnico e confirmar atualização dos dados.
- [ ] Usar "Procurar escalas" via Dropbox.
- [ ] Confirmar que a escala baixada do Dropbox é salva e parseada.

## OneDrive ADM

- [ ] Entrar como ADM.
- [ ] Validar e-mail autorizado.
- [ ] Bloquear e-mail não autorizado.
- [ ] Buscar escala do mês atual.
- [ ] Confirmar arquivo selecionado.
- [ ] Detectar mês anterior.
- [ ] Validar parser sobre arquivo baixado.
- [ ] Confirmar preparação de `Escala-SOC-Controle-Atual.xls`.

## Dropbox ADM

- [ ] Conectar Dropbox.
- [ ] Retornar ao app via redirect `br.com.leorvergani.escalasoc://dropbox-auth`.
- [ ] Publicar escala.
- [ ] Verificar caminho `/EscalaSOC/Escala-SOC-Controle-Atual.xls`.
- [ ] Verificar data/tamanho/rev se disponível.
- [ ] Confirmar que o botão "Procurar escalas" baixa a escala publicada.

## Atualização

- [ ] Verificar `version.json`.
- [ ] Confirmar `versionCode` remoto maior que local.
- [ ] Confirmar `apkUrl`.
- [ ] Verificar APK `EscalaSOC-latest.apk`.
- [ ] Permitir instalação por fonte desconhecida quando Android exigir.
- [ ] Instalar atualização.
- [ ] Confirmar nova versão no card Aplicativo.

## Visual

- [ ] Hoje.
- [ ] Escala.
- [ ] Importar.
- [ ] Alertas.
- [ ] Perfil.
- [ ] Bottom navigation com Hoje, Escala, Importar, Alertas e Perfil.
- [ ] Cores de turno no calendário.
- [ ] Legenda com as mesmas cores do calendário.
- [ ] Textos sem corte crítico em tela pequena.
- [ ] Cards sem bordas/gradientes excessivos.

## Parser

- [ ] Rodar testes unitários existentes quando o parser for alterado.
- [ ] Testar planilha real em `referencias/escala-real/`.
- [ ] Confirmar turnos oficiais.
- [ ] Confirmar folga/férias/BH/afastamento/inconsistência.
- [ ] Confirmar que importação manual continua funcionando.
- [ ] Confirmar que Dropbox continua funcionando.

## Build

Obrigatório quando houver alteração de código:

```bash
./gradlew clean assembleDebug
```

Não obrigatório para alteração apenas em `docs/spec/`.

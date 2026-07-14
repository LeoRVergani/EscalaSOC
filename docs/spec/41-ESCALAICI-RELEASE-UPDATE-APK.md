# 41 — EscalaICI: release, APK, update e versionamento

**Fase:** documentação de processo de release/update — spec-only.
**Status:** PROPOSTA. Nenhum APK é gerado, nenhum Gradle é executado, nenhum
script de release é alterado, nenhum upload é feito e nenhum commit é criado
por este documento.

Este spec consolida as regras de release do Escala ICI KMP/PWA descritas no
README do lab e em `EscalaICI-KMP-Lab/docs/PENDENCIAS-EXTERNAS.md`.

## 1. Objetivo

Registrar o processo correto de versionamento, build de release, assinatura,
manifesto de update via Dropbox e identidade de pacote do Escala ICI
(`EscalaICI-KMP-Lab`).

O objetivo principal é evitar que uma sessão futura confunda:

- app Android oficial antigo `EscalaSOC`;
- app novo Escala ICI KMP lab;
- campos do `version.json` de cada app;
- keystore de assinatura de cada app;
- processo manual do Escala ICI com scripts automáticos do `EscalaSOC`.

## 2. Estado real hoje

| Item | Estado |
|---|---|
| App Android oficial antigo | `EscalaSOC`, pacote próprio, release próprio. |
| App novo KMP | `Escala ICI`, repositório `EscalaICI-KMP-Lab`, `applicationId = br.com.leorvergani.escalaici.kmp.lab`. |
| Keystore KMP | `escalaici-kmp-lab.jks`, própria do KMP lab. |
| Update KMP | APK via Dropbox usando campos `kmp*` no mesmo `version.json` do app oficial. |
| Upload KMP | Sempre manual pelo usuário. |
| Último release documentado no README lido | `versionCode 13`, `versionName 0.6.3`. |

Este documento não altera nenhum desses valores.

## 3. Regra de `versionCode` e `versionName`

Toda versão publicada do Escala ICI deve ter `versionCode` novo e maior que o
anterior. Nunca duplicar `versionCode`.

Regras:

- `versionCode` é inteiro monotônico crescente;
- `versionName` é rótulo humano da versão;
- release publicado nunca reutiliza `versionCode` anterior;
- `versionCode` do Gradle e qualquer constante manual usada pelo app precisam
  ficar sincronizados;
- `kmpVersionCode` no `version.json` deve bater com o APK publicado;
- `kmpVersionName` no `version.json` deve bater com o `versionName` do APK;
- se uma build foi gerada mas não publicada, a decisão de reaproveitar ou
  avançar versão deve ser explícita antes do release seguinte.

Regra prática:

```text
novo APK publicado => versionCode maior que o último APK publicado
```

Duplicar `versionCode` faz o Android tratar a versão como igual ou antiga e
pode impedir atualização.

## 4. Build de release

O build de release documentado para o KMP lab é:

```bash
cd /home/lvergani/AndroidStudioProjects/EscalaICI-KMP-Lab
./gradlew clean :composeApp:assembleRelease
```

Saída esperada:

```text
composeApp/build/outputs/apk/release/composeApp-release.apk
```

Este spec não executa esse comando. Ele só registra o processo.

## 5. Assinatura e keystore

O Escala ICI KMP lab usa keystore próprio:

```text
escalaici-kmp-lab.jks
```

Regras não negociáveis:

- nunca trocar o keystore sem fase própria e aprovação explícita;
- nunca recriar o keystore por conveniência;
- nunca usar o keystore do `EscalaSOC`;
- nunca usar o keystore do KMP lab para assinar o `EscalaSOC`;
- debug e release do KMP lab devem continuar compatíveis para atualização
  in-place, conforme processo já estabelecido no README;
- `keystore.properties` e senhas nunca devem ser impressos, commitados ou
  pedidos por IA sem necessidade real.

Trocar a assinatura quebra atualização in-place. O Android recusa instalar por
cima um APK assinado com certificado diferente. Para o usuário, isso vira nova
instalação/desinstalação e pode perder dados locais.

## 6. Processo local de release do Escala ICI

Processo real documentado:

```text
1. Build local de release.
2. Rodar gerar_update_escalaici_local.sh na pasta de release manual.
3. Editar version.json manualmente nos campos kmp*.
4. Usuário sobe EscalaICI-latest.apk manualmente para o Dropbox.
5. Usuário sobe version.json manualmente para o Dropbox.
```

Pasta do processo manual:

```text
/home/lvergani/Downloads/dropbox_update_scripts
```

Script do Escala ICI:

```text
gerar_update_escalaici_local.sh
```

Esse script prepara arquivos localmente e imprime instruções. Ele não deve
fazer upload via API do Dropbox.

## 7. Update via Dropbox

O Escala ICI reaproveita o mesmo `version.json` hospedado no Dropbox que o app
oficial já usa, mas com campos próprios.

Campos do app oficial `EscalaSOC`:

| Campo | Dono |
|---|---|
| `versionCode` | `EscalaSOC` |
| `versionName` | `EscalaSOC` |
| `apkUrl` | `EscalaSOC` |
| `changelog` | `EscalaSOC` |

Campos do Escala ICI KMP:

| Campo | Dono |
|---|---|
| `kmpVersionCode` | Escala ICI KMP |
| `kmpVersionName` | Escala ICI KMP |
| `kmpApkUrl` | Escala ICI KMP |
| `kmpChangelog` | Escala ICI KMP |

Exemplo estrutural, sem valores reais de URL:

```json
{
  "versionCode": 123,
  "versionName": "x.y.z",
  "apkUrl": "url-do-escalasoc",
  "changelog": "mudanças do EscalaSOC",
  "kmpVersionCode": 13,
  "kmpVersionName": "0.6.3",
  "kmpApkUrl": "url-do-escalaici",
  "kmpChangelog": "mudanças do Escala ICI"
}
```

O app oficial ignora campos desconhecidos. O Escala ICI lê somente os campos
`kmp*` para seu próprio update.

## 8. Regra forte: upload do Escala ICI é sempre manual

Para este app, o upload ao Dropbox é manual.

Não automatizar:

- não rodar scripts antigos do `EscalaSOC` para publicar o Escala ICI;
- não chamar `upload_update_dropbox.py` para este app;
- não criar automação nova com API do Dropbox;
- não tentar consertar o upload automático sem pedido explícito;
- não subir arquivo usando credencial/token de Dropbox por conta própria.

Motivo: o processo real estabelecido em `PENDENCIAS-EXTERNAS.md` é manual
porque os scripts automáticos deram problema para este app. O usuário sobe os
dois arquivos pelo site/app do Dropbox.

Arquivos que o usuário sobe:

```text
EscalaICI-latest.apk
version.json
```

## 9. Diferença entre `EscalaSOC` e Escala ICI

| Aspecto | `EscalaSOC` | Escala ICI KMP |
|---|---|---|
| Papel | App Android antigo/oficial do SOC. | App KMP novo/oficial em migração. |
| Repositório | `/home/lvergani/AndroidStudioProjects/EscalaSOC` | `/home/lvergani/AndroidStudioProjects/EscalaICI-KMP-Lab` |
| Pacote | Próprio do app antigo. | `br.com.leorvergani.escalaici.kmp.lab` |
| Keystore | Próprio do `EscalaSOC`. | `escalaici-kmp-lab.jks`. |
| Campos de update | `versionCode`, `versionName`, `apkUrl`, `changelog`. | `kmpVersionCode`, `kmpVersionName`, `kmpApkUrl`, `kmpChangelog`. |
| Upload | Processo próprio do app oficial. | Manual, nunca API Dropbox para este app. |

Nunca misturar os campos. Nunca publicar APK do KMP no campo `apkUrl` do app
oficial. Nunca publicar APK do `EscalaSOC` no campo `kmpApkUrl`.

## 10. Regra de `applicationId`

O `applicationId` atual do Escala ICI KMP lab é:

```text
br.com.leorvergani.escalaici.kmp.lab
```

Não trocar sem fase própria e aprovação explícita do usuário.

Trocar `applicationId` significa outro pacote Android:

- o Android trata como outro app;
- não atualiza por cima do app instalado;
- usuários podem perder dados locais se precisarem desinstalar;
- redirect URI MSAL Android muda;
- FileProvider/autoridades internas mudam;
- links, documentação e release precisam ser revistos;
- `version.json` pode apontar para um APK que não atualiza o pacote antigo.

Mesmo que o nome visível seja "Escala ICI", o pacote histórico continua sendo
a identidade técnica instalada.

## 11. Identidade oficial final

Decidir uma identidade final de produto é decisão de produto, não decisão
autônoma de IA.

Itens que exigem aprovação explícita:

- nome de pacote definitivo;
- nome visível definitivo;
- ícone definitivo;
- keystore/estratégia de assinatura definitiva;
- eventual publicação em loja;
- nome de loja;
- estratégia de migração de usuários já instalados;
- regra para abandonar ou manter o sufixo histórico `kmp.lab`.

Se um dia o pacote mudar para uma identidade final sem `kmp.lab`, isso deve
ser tratado como uma fase própria de migração, com plano de dados locais,
MSAL, update, comunicação e rollback.

## 12. Pontos em que uma IA deve parar

Uma sessão futura deve parar e pedir confirmação antes de:

- alterar `applicationId`;
- trocar nome de pacote;
- mexer em keystore;
- pedir senha de keystore;
- alterar scripts de upload Dropbox;
- automatizar upload do Escala ICI;
- editar campos `versionCode`/`apkUrl` do `EscalaSOC` para publicar KMP;
- publicar APK;
- rodar build de release quando a tarefa for só documentação;
- decidir nome/ícone de produto final;
- mexer em console Microsoft, Firebase ou Dropbox.

## 13. Regras desta tarefa

- [ ] Este documento é apenas documentação.
- [ ] Nenhum APK foi gerado por esta tarefa.
- [ ] Nenhum comando Gradle foi necessário para esta tarefa.
- [ ] Nenhum script de release foi alterado.
- [ ] Nenhum upload ao Dropbox foi feito.
- [ ] Nenhum `git commit` foi criado.
- [ ] O processo registra `versionCode` sempre crescente.
- [ ] O processo separa campos `version*` do `EscalaSOC` e `kmp*` do Escala ICI.
- [ ] O processo afirma que upload do Escala ICI é sempre manual.
- [ ] O processo afirma que `escalaici-kmp-lab.jks` não deve ser trocado.
- [ ] O processo afirma que o keystore do `EscalaSOC` não deve ser usado no KMP.
- [ ] O processo afirma que `applicationId` não deve ser trocado sem fase própria e aprovação explícita.

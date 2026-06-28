# Escala SOC — Arquitetura & Guia Completo

## 1. Visão Geral da Arquitetura

O app segue **Clean Architecture** com separação em camadas:

```
Presentation (UI)
      ↓ observa StateFlow
  ViewModel
      ↓ chama
  Use Cases (Domain)
      ↓ lê/escreve via interface
  Repository
      ↙           ↘
Local (Room)    Remote (Graph)
```

**Princípios adotados:**
- **Unidirecional**: UI observa `StateFlow`; eventos sobem via lambdas
- **Imutabilidade**: `data class` para todos os modelos; `copy()` para atualizações
- **Fail-safe**: exceções capturadas nos ViewModels, nunca propagadas para UI sem tratamento
- **Sem segredos no código**: client_id fica no `msal_auth_config.json` (não é secret); nenhum token armazenado em `SharedPreferences` sem criptografia

---

## 2. Estrutura de Pastas

```
app/src/main/java/br/com/leorvergani/escalasoc/
│
├── core/
│   ├── AppModule.kt              ← Hilt: Room, DAO
│   ├── notifications/            ← (Fase 2) NotificationHelper
│   └── utils/                   ← extensões Kotlin gerais
│
├── data/
│   ├── local/
│   │   ├── dao/
│   │   │   └── ShiftDayDao.kt
│   │   ├── database/
│   │   │   ├── AppDatabase.kt
│   │   │   └── Converters.kt
│   │   └── entity/
│   │       └── ShiftEntities.kt  ← ShiftDayEntity + ShiftAlertEntity
│   ├── parser/
│   │   ├── ScheduleDto.kt        ← DTOs Kotlin Serialization
│   │   ├── JsonScheduleParser.kt ← parse + mapeamento
│   │   └── FakeScheduleData.kt   ← JSON fake para MVP
│   ├── remote/
│   │   └── GraphRepository.kt    ← (Fase 2, comentado)
│   └── repository/
│       └── ScheduleRepository.kt ← combina Room + fake + Graph
│
├── domain/
│   ├── model/
│   │   └── ShiftModels.kt        ← ShiftType, ShiftDay, ShiftAlert, MonthSchedule
│   └── usecase/
│       └── UseCases.kt           ← 6 use cases
│
├── ui/
│   ├── theme/
│   │   ├── Color.kt              ← paleta completa SOC
│   │   └── Theme.kt              ← Material 3 dark theme
│   ├── navigation/
│   │   └── AppNavigation.kt      ← NavHost + BottomNavigation
│   ├── components/
│   │   ├── SocComponents.kt      ← ShiftCard, AlertCard, InfoRow, SectionHeader
│   │   └── CalendarMonthView.kt  ← grade mensal colorida
│   ├── home/
│   │   ├── HomeViewModel.kt
│   │   └── HomeScreen.kt
│   ├── calendar/
│   │   ├── CalendarViewModel.kt
│   │   └── CalendarScreen.kt
│   ├── alerts/
│   │   ├── AlertsViewModel.kt
│   │   └── AlertsScreen.kt
│   └── settings/
│       ├── SettingsViewModel.kt
│       └── SettingsScreen.kt
│
├── EscalaSocApplication.kt       ← @HiltAndroidApp + canais de notificação
└── MainActivity.kt               ← @AndroidEntryPoint + POST_NOTIFICATIONS
```

---

## 3. Versões das Dependências (Junho 2026)

| Biblioteca              | Versão      | Fonte confirmada |
|-------------------------|-------------|------------------|
| Kotlin                  | 2.1.20      | kotlinlang.org   |
| AGP                     | 8.7.0       | developer.android.com |
| KSP                     | 2.1.20-1.0.32 | github.com/google/ksp |
| Compose BOM             | 2026.06.00  | developer.android.com |
| Navigation Compose      | 2.9.0       | maven.google.com |
| Hilt                    | 2.52        | dagger.dev |
| Room                    | 2.8.4       | developer.android.com |
| DataStore               | 1.2.1       | developer.android.com |
| WorkManager             | 2.11.0      | maven.google.com |
| Retrofit                | 2.11.0      | github.com/square/retrofit |
| OkHttp                  | 4.12.0      | square.github.io/okhttp |
| Kotlin Serialization    | 1.7.3       | github.com/Kotlin/kotlinx.serialization |
| MSAL Android            | 8.3.2       | central.sonatype.com |

> ⚠️ **Sempre confirme versões** em https://maven.google.com ou https://central.sonatype.com  
> antes de sincronizar. Versões mudam com frequência.

---

## 4. Plano de Implementação por Fases

### Fase 1 — MVP (dados fake + importação JSON manual) ✅
- [x] Tema escuro SOC completo
- [x] Modelos de domínio imutáveis
- [x] Room + TypeConverters + DAO
- [x] Parser JSON com Kotlin Serialization
- [x] Dados fake July/2026 realistas (viola 11h e 6x1)
- [x] 6 Use Cases (próximo plantão, folga, 11h, 6x1, comparação, build alertas)
- [x] HomeScreen com card de próximo plantão, dias consecutivos, alertas
- [x] CalendarScreen com grade mensal colorida + bottom sheet de detalhes
- [x] AlertsScreen com filtros por severidade
- [x] SettingsScreen com importação SAF (JSON)
- [x] Bottom Navigation com badge de alertas
- [x] Hilt DI

### Fase 2 — Integração Microsoft Graph
- [ ] Configurar App Registration no Microsoft Entra
- [ ] Inicializar MSAL com `msal_auth_config.json`
- [ ] Login interativo (browser-delegated)
- [ ] Token silencioso (cache MSAL)
- [ ] Listar arquivos da pasta OneDrive configurada
- [ ] Baixar e importar o arquivo mais recente
- [ ] Comparar escala nova × anterior → gerar alertas de alteração
- [ ] WorkManager: verificar OneDrive periodicamente (ex: a cada 6h)
- [ ] Persistir token de forma segura (MSAL já usa EncryptedSharedPreferences)

### Fase 3 — Notificações e Polimento
- [ ] WorkManager diário: notificar plantão/folga amanhã
- [ ] WorkManager: verificar inconsistências após importação
- [ ] Notificações detalhadas com deep link para a tela de alertas
- [ ] DataStore: persistir preferências de notificação entre sessões
- [ ] Parser XLSX (Apache POI ou lib compatível com Android)
- [ ] Widget Android de próximo plantão
- [ ] Tela de histórico de escalas anteriores

---

## 5. Como Rodar no Android Studio

### Pré-requisitos
- Android Studio Ladybug ou superior
- JDK 17+
- Android SDK 35+
- Git

### Passos

```bash
# 1. Clone ou crie o projeto
# No Android Studio: File > New > New Project > Empty Activity
# Package: br.com.leorvergani.escalasoc

# 2. Substitua gradle/libs.versions.toml pelo arquivo fornecido

# 3. Substitua app/build.gradle.kts pelo arquivo fornecido

# 4. Em settings.gradle.kts, adicione o repositório MSAL:
#    maven { url = uri("https://pkgs.dev.azure.com/...") }

# 5. Sincronize o Gradle: File > Sync Project with Gradle Files

# 6. Copie todos os arquivos .kt para os pacotes correspondentes

# 7. Verifique o AndroidManifest.xml

# 8. Execute no emulador ou dispositivo: Run > Run 'app'
```

### Configuração do MSAL (Fase 2)
```bash
# Gere o hash da sua assinatura de debug:
keytool -exportcert -alias androiddebugkey \
    -keystore ~/.android/debug.keystore \
    -storepass android | openssl sha1 -binary | openssl base64

# Substitua PLACEHOLDER_SIGNATURE_HASH no AndroidManifest.xml
# e em msal_auth_config.json pelo resultado acima.

# Registre o app em: https://entra.microsoft.com
# Preencha msal_auth_config.json com seu client_id
```

---

## 6. Decisões Técnicas

### Por que Hilt?
Hilt é o padrão Android para DI, integrado ao Compose e WorkManager. Remove boilerplate de factory de ViewModel e simplifica testes. Alternativa manual via `CompositionLocal` seria viável para projetos pequenos, mas dificulta escalar.

### Por que Room 2.8.4 e não Room 3.0?
Room 3.0 ainda está em alpha (junho/2026). Para um app corporativo, estabilidade é prioridade. Room 2.8.4 é a versão estável e documentada. A migração futura é simples — Room 3.0 usa o mesmo modelo de anotações.

### Por que Kotlin Serialization e não Moshi?
Kotlin Serialization é first-party Kotlin, integrado nativamente ao Kotlin Multiplatform, não usa reflexão em runtime (mais rápido), e tem suporte nativo no plugin Compose. Moshi é excelente, mas exige mais configuração para KSP.

### Por que string ISO-8601 no Room e não Long?
Armazenar `LocalDate` como "2026-07-15" torna o banco legível via SQLite browser sem conversão. Long (epoch days) seria microscopicamente mais eficiente, mas sacrifica legibilidade sem ganho prático.

### Por que não MANAGE_EXTERNAL_STORAGE?
Permissão banida na Play Store para apps não específicos de gerenciamento de arquivos. O Storage Access Framework (SAF) — `ActivityResultContracts.OpenDocument` — é a alternativa correta, segura e aprovada pelo Google.

### Por que o app é sempre escuro?
Analistas de SOC trabalham em ambientes com monitores escuros. Alternar para tema claro prejudica a adaptação visual durante turno noturno. O tema escuro também reduz a emissão de luz, importante em salas de operação com iluminação controlada.

---

## 7. Melhorias Futuras Sugeridas

1. **Widget de plantão**: Mostre o próximo turno na tela inicial do Android (RemoteViews + WorkManager).
2. **Apple Watch / Wear OS**: Exibir resumo do dia no relógio.
3. **Backup automático em nuvem**: Use Android Backup Service para sincronizar Room entre dispositivos.
4. **Multi-colaborador**: Mostrar a escala de toda a equipe SOC (se a API corporativa permitir).
5. **Integração Google Calendar**: Exportar turnos como eventos do Google Calendar com `CalendarProvider`.
6. **Parsing de XLSX**: Usar Apache POI (versão Android) ou uma biblioteca como `com.github.TarCV:xlsx-lite` para ler XLS/XLSX nativamente.
7. **Biometria**: Proteger dados sensíveis com autenticação biométrica antes de exibir a escala.
8. **Modo offline completo**: Room já garante offline, mas adicionar sync inteligente com timestamp de última atualização.
9. **Notificações ricas**: Usar `Notification.BigTextStyle` com o horário completo do turno.
10. **Analytics de plantão**: Histogramas de horas trabalhadas por mês/turno.

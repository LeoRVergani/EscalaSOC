# Instruções para Aplicação das Alterações Visuais Premium

Este documento contém as orientações para o Codex aplicar as atualizações de UI/UX no projeto **Escala SOC**, transformando o visual atual no design **Premium Dark Mode** solicitado.

## Resumo das Alterações
1.  **Design System:** Atualização completa da paleta de cores (`Color.kt`) e tipografia (`Theme.kt`) para o padrão SOC Premium.
2.  **Componentes:** Refatoração de `SocComponents.kt` com novos cards, headers e logos desenhados em Compose.
3.  **Calendário:** Mudança do grid para estilo "pontos coloridos" e adição de card de detalhes de alta fidelidade.
4.  **Importação:** Criação da `ImportScaleScreen.kt` com visual idêntico ao mockup.
5.  **Dashboard:** Adaptação da `HomeScreen.kt` para o estilo de resumo semanal.
6.  **Navegação:** Atualização da `AppNavigation.kt` com novas abas e ícones modernos.

## Arquivos a serem substituídos/criados

### 1. Design System
- `ui/theme/Color.kt`: Substituir conteúdo para nova paleta.
- `ui/theme/Theme.kt`: Atualizar tipografia e ColorScheme.

### 2. Componentes e UI
- `ui/components/SocComponents.kt`: Substituir por novos componentes premium.
- `ui/components/CalendarMonthView.kt`: Atualizar grid para estilo mockup.

### 3. Telas
- `ui/calendar/CalendarScreen.kt`: Atualizar layout para incluir header e card de detalhes.
- `ui/home/HomeScreen.kt`: Adaptar para visual de resumo.
- `ui/settings/ImportScaleScreen.kt`: **CRIAR NOVO ARQUIVO** com o conteúdo fornecido.

### 4. Navegação e Dados
- `ui/navigation/AppNavigation.kt`: Atualizar rotas e ícones da Bottom Bar.
- `data/parser/FakeScheduleData.kt`: Atualizar JSON fake para Julho 2026.

## Comando de Validação
Após aplicar as alterações, execute o comando abaixo para garantir que o projeto continua compilando:

```bash
./gradlew assembleDebug
```

---
**Nota:** Todas as alterações foram projetadas para serem compatíveis com a arquitetura atual do projeto (Kotlin + Compose + Material 3 + Hilt).

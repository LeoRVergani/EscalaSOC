package br.com.leorvergani.escalasoc.ui.theme

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────
//  Paleta Principal — Fundo SOC Premium
// ─────────────────────────────────────────────────────────────
val SocBackground        = Color(0xFF0B0F19) // Fundo principal
val SocSurface           = Color(0xFF1A2235) // Superfície de cards
val SocSurfaceElevated   = Color(0xFF252F45) // Variante de card elevada
val SocOutline           = Color(0xFF2D3748) // Bordas / divisores / Border

// ─────────────────────────────────────────────────────────────
//  Primárias e acento
// ─────────────────────────────────────────────────────────────
val SocPrimary           = Color(0xFF3B82F6) // Azul principal (Primary)
val SocPrimaryContainer  = Color(0xFF1E3A8A) // Container do primário (Deep Blue)
val SocOnPrimary         = Color(0xFFFFFFFF)
val SocOnPrimaryContainer= Color(0xFFDBEAFE)

val SocSecondary         = Color(0xFF60A5FA) // Azul claro / acento
val SocOnSecondary       = Color(0xFF0D1B2A)

// ─────────────────────────────────────────────────────────────
//  Texto
// ─────────────────────────────────────────────────────────────
val SocOnBackground      = Color(0xFFF3F4F6) // Texto principal (TextPrimary)
val SocOnSurface         = Color(0xFFF3F4F6) // Texto em cards
val SocOnSurfaceVariant  = Color(0xFF9CA3AF) // Texto secundário (TextSecondary)

// ─────────────────────────────────────────────────────────────
//  Cores de turno — Alinhadas aos Mockups
// ─────────────────────────────────────────────────────────────
val ShiftManha           = Color(0xFF3B82F6) // Manhã — Azul (Morning)
val ShiftManhaContainer  = Color(0xFF1E3A8A).copy(alpha = 0.3f)
val ShiftOnManha         = Color(0xFFDBEAFE)

val ShiftTarde           = Color(0xFFF59E0B) // Tarde — Âmbar/Laranja (Warning/Tarde)
val ShiftTardeContainer  = Color(0xFF451A03).copy(alpha = 0.3f)
val ShiftOnTarde         = Color(0xFFFEF3C7)

val ShiftNoite           = Color(0xFF2563EB) // Noite — Azul Profundo (BlueDeep/Noite)
val ShiftNoiteContainer  = Color(0xFF1E3A8A).copy(alpha = 0.3f)
val ShiftOnNoite         = Color(0xFFDBEAFE)

val ShiftMadrugada       = Color(0xFF8B5CF6) // Madrugada — Roxo (Night/Madrugada)
val ShiftMadrugadaContainer = Color(0xFF2E1065).copy(alpha = 0.3f)
val ShiftOnMadrugada     = Color(0xFFEDE9FE)

val ShiftFolga           = Color(0xFF10B981) // Folga — Verde (Success/Folga)
val ShiftFolgaContainer  = Color(0xFF064E3B).copy(alpha = 0.3f)
val ShiftOnFolga         = Color(0xFFD1FAE5)

val ShiftFerias          = Color(0xFF0EA5E9) // Férias — Azul Sky
val ShiftFeriasContainer = Color(0xFF0C4A6E).copy(alpha = 0.3f)
val ShiftOnFerias        = Color(0xFFE0F2FE)

val ShiftBH              = Color(0xFFF59E0B) // BH — Âmbar
val ShiftBHContainer     = Color(0xFF451A03).copy(alpha = 0.3f)
val ShiftOnBH            = Color(0xFFFEF3C7)

val ShiftAfastamento     = Color(0xFF6B7280) // Afastamento — Cinza
val ShiftAfastamentoContainer = Color(0xFF1F2937).copy(alpha = 0.3f)
val ShiftOnAfastamento   = Color(0xFFF3F4F6)

// ─────────────────────────────────────────────────────────────
//  Alertas por severidade
// ─────────────────────────────────────────────────────────────
val AlertInfo            = Color(0xFF3B82F6) 
val AlertInfoContainer   = Color(0xFF1E3A8A).copy(alpha = 0.2f)
val AlertOnInfo          = Color(0xFFDBEAFE)

val AlertWarning         = Color(0xFFF59E0B) 
val AlertWarningContainer= Color(0xFF451A03).copy(alpha = 0.2f)
val AlertOnWarning       = Color(0xFFFEF3C7)

val AlertCritical        = Color(0xFFEF4444) // Crítico — Vermelho (Critical)
val AlertCriticalContainer = Color(0xFF450A0A).copy(alpha = 0.2f)
val AlertOnCritical      = Color(0xFFFEE2E2)

val AlertInconsistency   = Color(0xFF8B5CF6)
val AlertInconsistencyContainer = Color(0xFF2E1065).copy(alpha = 0.2f)
val AlertOnInconsistency = Color(0xFFEDE9FE)

// ─────────────────────────────────────────────────────────────
//  Utilitárias
// ─────────────────────────────────────────────────────────────
val SocError             = Color(0xFFEF4444)
val SocOnError           = Color(0xFFFFFFFF)
val SocErrorContainer    = Color(0xFF450A0A)
val SocOnErrorContainer  = Color(0xFFFEE2E2)
val SocTertiary          = Color(0xFF10B981)
val SocOnTertiary        = Color(0xFFFFFFFF)
val SocTertiaryContainer = Color(0xFF064E3B)
val SocOnTertiaryContainer = Color(0xFFD1FAE5)

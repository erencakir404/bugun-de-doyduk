package com.erencakir.bugundedoyduk.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Bugün de Doyduk — Sıcak Krem + Katalog Kobalt Mavisi (#0122D7) + Pişmiş Toprak
// =========================================================================

// Special Brand & Accent Tokens
val Terracotta = Color(0xFFD96B43)
val TerracottaSoft = Color(0xFFFCECE6)
val SageTint = Color(0xFFE8ECFC)             // Yumuşak porselen kobalt buz tonu
val WarmBorder = Color(0xFFE6E2D8)
val SuccessGreen = Color(0xFF1E6F43)
val WarningAmber = Color(0xFFC76A15)
val IconSweetBlue = Color(0xFF0122D7)        // Katalog 2. satır 4. sütun birebir kobalt mavisi
val IconSkyGlow = Color(0xFF2F66FF)          // Aynı serinin doğal açık parıltı tonu

// Dedicated Voice Studio Tokens (Derin gece-kobalt ses stüdyosu)
val StudioStart = Color(0xFF091B75)
val StudioEnd = Color(0xFF040921)
val StudioSurface = Color(0xFF10248A)
val StudioSurfaceHigh = Color(0xFF1A32A6)
val StudioBorder = Color(0xFF3550CC)
val StudioOnSurface = Color(0xFFF6F8FF)
val StudioOnSurfaceVariant = Color(0xFFC8D3FA)

// Light Theme — Sıcak Krem (#F5F2EB) + Saf Beyaz Kart (#FFFFFF) + Kobalt Mavi (#0122D7) + Pişmiş Toprak (#A0401C)
val LightPrimary = Color(0xFF0122D7)         // Katalog 2. satır 4. sütun (WCAG AAA 9.87:1 on white)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFE8ECFC)
val LightOnPrimaryContainer = Color(0xFF00158A)

val LightSecondary = Color(0xFFA0401C)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFCECE6)
val LightOnSecondaryContainer = Color(0xFF722200)

val LightTertiary = Color(0xFF2F66FF)        // Katalog 2. satır 2. sütun (doğal parlak kobalt vurgu)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFE2EAFF)
val LightOnTertiaryContainer = Color(0xFF001A99)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)

val LightBackground = Color(0xFFF5F2EB)
val LightOnBackground = Color(0xFF161A26)
val LightSurface = Color(0xFFF5F2EB)
val LightSurfaceDim = Color(0xFFE8E4DA)
val LightSurfaceBright = Color(0xFFFCF9F2)
val LightSurfaceVariant = Color(0xFFE8ECFC)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF8F6F0)
val LightSurfaceContainer = Color(0xFFFFFFFF)
val LightSurfaceContainerHigh = Color(0xFFEBE8E1)
val LightSurfaceContainerHighest = Color(0xFFE8ECFC)
val LightOnSurface = Color(0xFF161A26)
val LightOnSurfaceVariant = Color(0xFF535A6B)
val LightOutline = Color(0xFF6D7588)
val LightOutlineVariant = Color(0xFFE6E2D8)

// Dark Theme — Derin Gece Mavisi (#05091F) + Kobalt Kartlar (#111F66) + Yumuşak Kobalt Parıltı (#7CA0FF)
val DarkPrimary = Color(0xFF7CA0FF)
val DarkOnPrimary = Color(0xFF00105C)
val DarkPrimaryContainer = Color(0xFF0E238A)
val DarkOnPrimaryContainer = Color(0xFFE8ECFC)

val DarkSecondary = Color(0xFFFFB59C)
val DarkOnSecondary = Color(0xFF5C1900)
val DarkSecondaryContainer = Color(0xFF832C07)
val DarkOnSecondaryContainer = Color(0xFFFFDBCF)

val DarkTertiary = Color(0xFF9BB8FF)
val DarkOnTertiary = Color(0xFF001566)
val DarkTertiaryContainer = Color(0xFF152FA8)
val DarkOnTertiaryContainer = Color(0xFFE2EAFF)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF05091F)
val DarkOnBackground = Color(0xFFF6F8FF)
val DarkSurface = Color(0xFF0A1342)
val DarkSurfaceDim = Color(0xFF05091F)
val DarkSurfaceBright = Color(0xFF1A2D85)
val DarkSurfaceVariant = Color(0xFF111F66)
val DarkSurfaceContainerLowest = Color(0xFF05091F)
val DarkSurfaceContainerLow = Color(0xFF0A1342)
val DarkSurfaceContainer = Color(0xFF111F66)
val DarkSurfaceContainerHigh = Color(0xFF1A2D85)
val DarkSurfaceContainerHighest = Color(0xFF243BA3)
val DarkOnSurface = Color(0xFFF6F8FF)
val DarkOnSurfaceVariant = Color(0xFFC8D3FA)
val DarkOutline = Color(0xFF7893E8)
val DarkOutlineVariant = Color(0xFF2C419E)

// Compatibility aliases
val BrandWarmOrange = Terracotta
val VoiceStudioTop = StudioStart
val VoiceStudioBottom = StudioEnd
val VoiceStudioAccent = DarkPrimary

// Equipment Accent Gradient Colors
val EquipNoCookStart = LightPrimary
val EquipNoCookEnd = LightTertiary
val EquipKettleStart = LightSecondary
val EquipKettleEnd = Terracotta
val EquipMicrowaveStart = Color(0xFF0122D7)
val EquipMicrowaveEnd = Color(0xFF4F82FF)

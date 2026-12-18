package com.erencakir.bugundedoyduk.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Bugün de Doyduk — Modern Yemek & Tasarruf Paleti (60–30–10 Kuralı)
// %60 Sıcak Kırık Beyaz (#FAF8F5) • %30 Saf Beyaz Kart & Sıcak Kömür
// %10 Koyu Orman Yeşili (#1B5E3F) + İştah Açıcı Terracotta (#D95326)
// =========================================================================

// Special Brand & Accent Tokens
val Terracotta = Color(0xFFD95326)
val TerracottaSoft = Color(0xFFFDECE6)
val SageTint = Color(0xFFE5F2EC)             // Yumuşak taze adaçayı/nane tonu
val WarmBorder = Color(0xFFEAE5DD)
val SuccessGreen = Color(0xFF1B5E3F)
val WarningAmber = Color(0xFFC76A15)
val IconSweetBlue = Color(0xFF1B5E3F)        // Marka ana vurgusu (Orman Yeşili)
val IconSkyGlow = Color(0xFF2E855B)          // Doğal açık yaprak parıltısı

// Dedicated Voice Studio Tokens (Derin gece-orman ses stüdyosu)
val StudioStart = Color(0xFF0E3524)
val StudioEnd = Color(0xFF071A11)
val StudioSurface = Color(0xFF14422D)
val StudioSurfaceHigh = Color(0xFF1E563B)
val StudioBorder = Color(0xFF337856)
val StudioOnSurface = Color(0xFFF6FBF8)
val StudioOnSurfaceVariant = Color(0xFFC4DFD0)

// Light Theme — Sıcak Kırık Beyaz (#FAF8F5) + Saf Beyaz Kart (#FFFFFF) + Orman Yeşili (#1B5E3F) + Terracotta (#D95326)
val LightPrimary = Color(0xFF1B5E3F)         // WCAG AAA (7.9:1 on white) — Taze, ekonomik, güvenilir
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFE5F2EC)
val LightOnPrimaryContainer = Color(0xFF0D3824)

val LightSecondary = Color(0xFFD95326)       // Sıcak iştah açıcı mercan/terracotta vurgu
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFDECE6)
val LightOnSecondaryContainer = Color(0xFF6B2108)

val LightTertiary = Color(0xFF2E7D57)        // İkincil yumuşak yaprak yeşili
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFDFF1E8)
val LightOnTertiaryContainer = Color(0xFF0F3D26)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)

val LightBackground = Color(0xFFFAF8F5)      // Göz yormayan sıcak kırık beyaz
val LightOnBackground = Color(0xFF1C1917)    // Sıcak koyu kömür (saf siyahtan daha okunaklı)
val LightSurface = Color(0xFFFAF8F5)
val LightSurfaceDim = Color(0xFFEDE8E0)
val LightSurfaceBright = Color(0xFFFFFDFB)
val LightSurfaceVariant = Color(0xFFE5F2EC)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF6F3EE)
val LightSurfaceContainer = Color(0xFFFFFFFF)
val LightSurfaceContainerHigh = Color(0xFFF0ECE5)
val LightSurfaceContainerHighest = Color(0xFFE5F2EC)
val LightOnSurface = Color(0xFF1C1917)
val LightOnSurfaceVariant = Color(0xFF6B6560)
val LightOutline = Color(0xFF8A827A)
val LightOutlineVariant = Color(0xFFEAE5DD)

// Dark Theme — Gece Yurtta Göz Yormayan Sıcak Antrasit (#121312) + Taze Zümrüt (#4AD08B) + Yumuşak Mercan (#FF8C66)
val DarkPrimary = Color(0xFF4AD08B)
val DarkOnPrimary = Color(0xFF062917)
val DarkPrimaryContainer = Color(0xFF15422B)
val DarkOnPrimaryContainer = Color(0xFFD5F5E4)

val DarkSecondary = Color(0xFFFF8C66)
val DarkOnSecondary = Color(0xFF521805)
val DarkSecondaryContainer = Color(0xFF6E250B)
val DarkOnSecondaryContainer = Color(0xFFFFDBCF)

val DarkTertiary = Color(0xFF7BE0AD)
val DarkOnTertiary = Color(0xFF072E1B)
val DarkTertiaryContainer = Color(0xFF1B5237)
val DarkOnTertiaryContainer = Color(0xFFDFF7EA)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF121312)
val DarkOnBackground = Color(0xFFF3F1ED)
val DarkSurface = Color(0xFF171918)
val DarkSurfaceDim = Color(0xFF121312)
val DarkSurfaceBright = Color(0xFF282B29)
val DarkSurfaceVariant = Color(0xFF1F2320)
val DarkSurfaceContainerLowest = Color(0xFF0E0F0E)
val DarkSurfaceContainerLow = Color(0xFF171918)
val DarkSurfaceContainer = Color(0xFF1E211F)
val DarkSurfaceContainerHigh = Color(0xFF272B28)
val DarkSurfaceContainerHighest = Color(0xFF313633)
val DarkOnSurface = Color(0xFFF3F1ED)
val DarkOnSurfaceVariant = Color(0xFFB5B0A8)
val DarkOutline = Color(0xFF7C7770)
val DarkOutlineVariant = Color(0xFF2F3330)

// Compatibility aliases
val BrandWarmOrange = Terracotta
val VoiceStudioTop = StudioStart
val VoiceStudioBottom = StudioEnd
val VoiceStudioAccent = DarkPrimary

// Equipment Accent Gradient Colors
val EquipNoCookStart = LightPrimary
val EquipNoCookEnd = LightTertiary
val EquipKettleStart = LightSecondary
val EquipKettleEnd = Color(0xFFF28A5B)
val EquipMicrowaveStart = Color(0xFF256D4A)
val EquipMicrowaveEnd = Color(0xFF4BA378)

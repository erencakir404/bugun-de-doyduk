package com.erencakir.bugundedoyduk.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Bugün de Doyduk — Modern Minimal Yemek & Market Tasarım Sistemi
// Koyu Tema: #101713 zemin • #1C2520 kart • #242E28 ikincil kart
//            #70D6A0 mint yeşil • #24543C koyu yeşil • #F18A55 kontrollü turuncu
// Açık Tema: Özel yüksek kontrastlı ferah gün ışığı karşılığı
// =========================================================================

// Special Brand & Controlled Accent Tokens
val Terracotta = Color(0xFFD95829)
val TerracottaSoft = Color(0xFFFDF0EA)
val SageTint = Color(0xFFE6F2EC)
val WarmBorder = Color(0xFFDDE5DF)
val SuccessGreen = Color(0xFF1B5E3F)
val WarningAmber = Color(0xFFD97724)
val IconSweetBlue = Color(0xFF1B5E3F)
val IconSkyGlow = Color(0xFF2E855B)

// Dedicated Voice Studio Tokens
val StudioStart = Color(0xFF13221A)
val StudioEnd = Color(0xFF0B120E)
val StudioSurface = Color(0xFF1C2520)
val StudioSurfaceHigh = Color(0xFF242E28)
val StudioBorder = Color(0xFF31453A)
val StudioOnSurface = Color(0xFFF4F7F4)
val StudioOnSurfaceVariant = Color(0xFFC2CEC7)

// Light Theme — Ferah, düz, yüksek kontrastlı açık tema (yalnızca önemli alanlarda yeşil, fiyat/uyarıda turuncu)
val LightPrimary = Color(0xFF1B5E3F)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFE4F1EA)
val LightOnPrimaryContainer = Color(0xFF0F3824)

val LightSecondary = Color(0xFFD95829)       // Kontrollü turuncu: yalnızca fiyat, uyarı ve kritik rozetler
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFCEEE7)
val LightOnSecondaryContainer = Color(0xFF6B2209)

val LightTertiary = Color(0xFFB37918)        // Sıcak bal/altın tonu: yıldızlı fırsatlar, ekipman ve puan vurgusu
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFBF1DA)
val LightOnTertiaryContainer = Color(0xFF4D3204)

val LightError = Color(0xFFC43232)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFCE8E8)
val LightOnErrorContainer = Color(0xFF7F1D1D)

val LightBackground = Color(0xFFF6F8F6)
val LightOnBackground = Color(0xFF141C17)
val LightSurface = Color(0xFFF6F8F6)
val LightSurfaceDim = Color(0xFFE8EDE9)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAF0EC)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF1F5F2)
val LightSurfaceContainer = Color(0xFFFFFFFF)
val LightSurfaceContainerHigh = Color(0xFFECF1ED)
val LightSurfaceContainerHighest = Color(0xFFE2EAE4)
val LightOnSurface = Color(0xFF141C17)
val LightOnSurfaceVariant = Color(0xFF56635B)
val LightOutline = Color(0xFF7D8B82)
val LightOutlineVariant = Color(0xFFDDE5DF)

// Dark Theme — Derin antrasit-çam nötr zemin (#0F1412) + kartlar (#19201D / #222B27)
//              Üçlü doğal mutfak uyumu: Mint Yeşil (#70D6A0) + Sıcak Terracotta (#F18A55) + Sıcak Bal Altın (#EBC274)
val DarkPrimary = Color(0xFF70D6A0)
val DarkOnPrimary = Color(0xFF082616)
val DarkPrimaryContainer = Color(0xFF1F4231)
val DarkOnPrimaryContainer = Color(0xFFDDF7E8)

val DarkSecondary = Color(0xFFF18A55)        // Kontrollü sıcak turuncu: Bütçe, fiyat, kasa ve alerjen uyarıları
val DarkOnSecondary = Color(0xFF3A1504)
val DarkSecondaryContainer = Color(0xFF3E2215)
val DarkOnSecondaryContainer = Color(0xFFFFDEC9)

val DarkTertiary = Color(0xFFF5C869)         // Zengin sıcak bal-altın: koyu orman yeşiliyle doğal lüks kontrast (bütçe, süre, sesli rehber, fırsatlar)
val DarkOnTertiary = Color(0xFF291C00)
val DarkTertiaryContainer = Color(0xFF433314)
val DarkOnTertiaryContainer = Color(0xFFFFEFC7)

val DarkError = Color(0xFFE87575)
val DarkOnError = Color(0xFF4A0E0E)
val DarkErrorContainer = Color(0xFF521C1C)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF0F1412)
val DarkOnBackground = Color(0xFFF4F7F4)
val DarkSurface = Color(0xFF0F1412)
val DarkSurfaceDim = Color(0xFF0B100E)
val DarkSurfaceBright = Color(0xFF26302B)
val DarkSurfaceVariant = Color(0xFF19201D)
val DarkSurfaceContainerLowest = Color(0xFF0B0F0D)
val DarkSurfaceContainerLow = Color(0xFF141B18)
val DarkSurfaceContainer = Color(0xFF19201D)
val DarkSurfaceContainerHigh = Color(0xFF222B27)
val DarkSurfaceContainerHighest = Color(0xFF2B3631)
val DarkOnSurface = Color(0xFFF4F7F4)
val DarkOnSurfaceVariant = Color(0xFFBECAC3)
val DarkOutline = Color(0xFF6B7971)
val DarkOutlineVariant = Color(0xFF2B3731)

// Compatibility aliases
val BrandWarmOrange = Terracotta
val VoiceStudioTop = StudioStart
val VoiceStudioBottom = StudioEnd
val VoiceStudioAccent = DarkPrimary

// Equipment Accent Gradient Colors
val EquipNoCookStart = LightPrimary
val EquipNoCookEnd = LightTertiary
val EquipKettleStart = LightSecondary
val EquipKettleEnd = Color(0xFFF18A55)
val EquipMicrowaveStart = Color(0xFF24543C)
val EquipMicrowaveEnd = Color(0xFF4BA378)

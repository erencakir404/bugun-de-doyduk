package com.erencakir.bugundedoyduk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.erencakir.bugundedoyduk.data.model.MarketOption

data class SupermarketBrandStyle(
    val shortMark: String,
    val bgColor: Color,
    val fgColor: Color,
    val borderColor: Color
)

/**
 * 12 Türkiye süpermarketi için ayırt edici, yüksek kontrastlı ve hafif vektörel marka rozetleri.
 */
fun MarketOption.brandStyle(): SupermarketBrandStyle = when (this) {
    MarketOption.BIM -> SupermarketBrandStyle(
        shortMark = "BİM",
        bgColor = Color(0xFFD91E2A),
        fgColor = Color.White,
        borderColor = Color(0xFF1A3A7A)
    )
    MarketOption.SOK -> SupermarketBrandStyle(
        shortMark = "ŞOK",
        bgColor = Color(0xFFFFD000),
        fgColor = Color(0xFF1A1600),
        borderColor = Color(0xFFE02020)
    )
    MarketOption.A101 -> SupermarketBrandStyle(
        shortMark = "101",
        bgColor = Color(0xFF00A8E1),
        fgColor = Color.White,
        borderColor = Color(0xFF0077A8)
    )
    MarketOption.MIGROS -> SupermarketBrandStyle(
        shortMark = "M",
        bgColor = Color(0xFFFF6A00),
        fgColor = Color.White,
        borderColor = Color(0xFFCC5200)
    )
    MarketOption.CARREFOURSA -> SupermarketBrandStyle(
        shortMark = "C",
        bgColor = Color(0xFF004E9E),
        fgColor = Color.White,
        borderColor = Color(0xFFE30613)
    )
    MarketOption.TARIM_KREDI -> SupermarketBrandStyle(
        shortMark = "TK",
        bgColor = Color(0xFF197A3C),
        fgColor = Color(0xFFFFF5D6),
        borderColor = Color(0xFFD9A520)
    )
    MarketOption.METRO -> SupermarketBrandStyle(
        shortMark = "M",
        bgColor = Color(0xFF002D72),
        fgColor = Color(0xFFFFD100),
        borderColor = Color(0xFF1A4B9C)
    )
    MarketOption.FURPA -> SupermarketBrandStyle(
        shortMark = "F",
        bgColor = Color(0xFFCF242A),
        fgColor = Color.White,
        borderColor = Color(0xFFF48C06)
    )
    MarketOption.OZDILEK -> SupermarketBrandStyle(
        shortMark = "Ö",
        bgColor = Color(0xFF007A55),
        fgColor = Color.White,
        borderColor = Color(0xFF00A876)
    )
    MarketOption.MUGI -> SupermarketBrandStyle(
        shortMark = "MG",
        bgColor = Color(0xFF9E2A2B),
        fgColor = Color(0xFFFFF3E0),
        borderColor = Color(0xFFE09F3E)
    )
    MarketOption.YUNUS -> SupermarketBrandStyle(
        shortMark = "Y",
        bgColor = Color(0xFF0277BD),
        fgColor = Color.White,
        borderColor = Color(0xFF4FC3F7)
    )
    MarketOption.ONUR -> SupermarketBrandStyle(
        shortMark = "O",
        bgColor = Color(0xFF0F6B9E),
        fgColor = Color.White,
        borderColor = Color(0xFFF39200)
    )
    MarketOption.EN_UCUZ -> SupermarketBrandStyle(
        shortMark = "★",
        bgColor = Color(0xFF1B5E3F),
        fgColor = Color(0xFFFFE082),
        borderColor = Color(0xFF70D6A0)
    )
}

/**
 * Her yerde kullanılabilen kompakt süpermarket logo ikonu (yuvarlatılmış squircle rozet).
 */
@Composable
fun SupermarketLogoIcon(
    market: MarketOption,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val style = market.brandStyle()
    val fontSize = when {
        style.shortMark.length >= 3 -> (size.value * 0.34f).sp
        style.shortMark.length == 2 -> (size.value * 0.40f).sp
        else -> (size.value * 0.52f).sp
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(style.bgColor)
            .border(1.dp, style.borderColor.copy(alpha = 0.78f), RoundedCornerShape(size * 0.32f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = style.shortMark,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.ExtraBold,
            color = style.fgColor,
            maxLines = 1
        )
    }
}

/**
 * Logo + Süpermarket adı birlikte kompakt etiket (kartlar, malzeme satırları ve şehir kartları için).
 */
@Composable
fun SupermarketLogoChip(
    market: MarketOption,
    modifier: Modifier = Modifier,
    showStar: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SupermarketLogoIcon(market = market, size = 18.dp)
            Text(
                text = if (showStar) "${market.label} ★" else market.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

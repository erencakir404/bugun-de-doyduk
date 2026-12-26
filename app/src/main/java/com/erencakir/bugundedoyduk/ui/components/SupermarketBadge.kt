package com.erencakir.bugundedoyduk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
    val borderColor: Color,
    val accentColor: Color = borderColor
)

/**
 * 20 Türkiye ulusal & bölgesel süpermarketi için gerçek marka renk paleti ve
 * ayırt edici vektörel logo stilleri (0 ms GPU çizimi, sıfır bitmap yükü).
 */
fun MarketOption.brandStyle(): SupermarketBrandStyle = when (this) {
    MarketOption.BIM -> SupermarketBrandStyle(
        shortMark = "BİM",
        bgColor = Color(0xFF002F6C),      // BİM resmi lacivert
        fgColor = Color.White,
        borderColor = Color(0xFFE30613),  // BİM resmi kırmızı şerit
        accentColor = Color(0xFFE30613)
    )
    MarketOption.SOK -> SupermarketBrandStyle(
        shortMark = "ŞOK",
        bgColor = Color(0xFFFFD100),      // ŞOK resmi parlak sarı
        fgColor = Color(0xFF1A1400),
        borderColor = Color(0xFFE30613),  // ŞOK kırmızı vurgusu
        accentColor = Color(0xFFE30613)
    )
    MarketOption.A101 -> SupermarketBrandStyle(
        shortMark = "A101",
        bgColor = Color(0xFF00B5E2),      // A101 resmi turkuaz
        fgColor = Color.White,
        borderColor = Color(0xFF0088B0),
        accentColor = Color(0xFFE6F8FD)
    )
    MarketOption.MIGROS -> SupermarketBrandStyle(
        shortMark = "M",
        bgColor = Color(0xFFFF6600),      // Migros resmi turuncu
        fgColor = Color.White,
        borderColor = Color(0xFFD95300),
        accentColor = Color(0xFFFFD1A8)
    )
    MarketOption.CARREFOURSA -> SupermarketBrandStyle(
        shortMark = "C",
        bgColor = Color.White,            // CarrefourSA resmi beyaz zemin üstü mavi-kırmızı elmas C
        fgColor = Color(0xFF004E9E),
        borderColor = Color(0xFF004E9E),
        accentColor = Color(0xFFE30613)
    )
    MarketOption.TARIM_KREDI -> SupermarketBrandStyle(
        shortMark = "TK",
        bgColor = Color(0xFF007A33),      // Tarım Kredi KOOP resmi orman yeşili
        fgColor = Color.White,
        borderColor = Color(0xFFE5A823),  // Altın başak sarısı
        accentColor = Color(0xFFFFD54F)
    )
    MarketOption.METRO -> SupermarketBrandStyle(
        shortMark = "METRO",
        bgColor = Color(0xFF002D72),      // Metro resmi koyu lacivert
        fgColor = Color(0xFFFFD100),      // Metro resmi sarı yazı
        borderColor = Color(0xFFFFD100),
        accentColor = Color(0xFFFFD100)
    )
    MarketOption.FILE -> SupermarketBrandStyle(
        shortMark = "FİLE",
        bgColor = Color(0xFF78BE20),      // FİLE Market resmi fıstık yeşili
        fgColor = Color.White,
        borderColor = Color(0xFF2E6B1E),
        accentColor = Color(0xFF1B5E20)
    )
    MarketOption.HAKMAR -> SupermarketBrandStyle(
        shortMark = "HK",
        bgColor = Color(0xFFD32F2F),      // Hakmar Express resmi kırmızı
        fgColor = Color(0xFFFFEB3B),      // Sarı yazı
        borderColor = Color(0xFFFFC107),
        accentColor = Color(0xFFFFC107)
    )
    MarketOption.FURPA -> SupermarketBrandStyle(
        shortMark = "FURPA",
        bgColor = Color(0xFFE30613),      // Furpa Bursa resmi kırmızı
        fgColor = Color.White,
        borderColor = Color(0xFFFFCC00),  // Furpa sarı şerit
        accentColor = Color(0xFFFFCC00)
    )
    MarketOption.OZDILEK -> SupermarketBrandStyle(
        shortMark = "Ö",
        bgColor = Color(0xFF008556),      // Özdilek resmi zümrüt yeşili
        fgColor = Color.White,
        borderColor = Color(0xFF00B876),
        accentColor = Color(0xFFA7F3D0)
    )
    MarketOption.MUGI -> SupermarketBrandStyle(
        shortMark = "MUGİ",
        bgColor = Color(0xFF8B1E24),      // Mugi Muş resmi bordo
        fgColor = Color(0xFFFFF3E0),
        borderColor = Color(0xFFF4A261),
        accentColor = Color(0xFFF4A261)
    )
    MarketOption.YUNUS -> SupermarketBrandStyle(
        shortMark = "Y",
        bgColor = Color(0xFF0288D1),      // Yunus Market resmi okyanus mavisi
        fgColor = Color.White,
        borderColor = Color(0xFF4FC3F7),
        accentColor = Color(0xFFB3E5FC)
    )
    MarketOption.ONUR -> SupermarketBrandStyle(
        shortMark = "ONUR",
        bgColor = Color(0xFF005BAA),      // Onur Market resmi kraliyet mavisi
        fgColor = Color.White,
        borderColor = Color(0xFFF58220),  // Onur turuncu şerit
        accentColor = Color(0xFFF58220)
    )
    MarketOption.KIM -> SupermarketBrandStyle(
        shortMark = "KİM",
        bgColor = Color(0xFFD50000),      // Kim Market resmi kırmızı
        fgColor = Color.White,
        borderColor = Color(0xFF8E0000),
        accentColor = Color(0xFFFFCDD2)
    )
    MarketOption.HAPPY_CENTER -> SupermarketBrandStyle(
        shortMark = "HC",
        bgColor = Color(0xFFE53935),      // Happy Center resmi kırmızı + sarı gülümseme yayı
        fgColor = Color.White,
        borderColor = Color(0xFFFFD600),
        accentColor = Color(0xFFFFD600)
    )
    MarketOption.PEHLIVANOGLU -> SupermarketBrandStyle(
        shortMark = "PEH",
        bgColor = Color(0xFF2E7D32),      // Pehlivanoğlu Ege resmi yeşil + kırmızı
        fgColor = Color.White,
        borderColor = Color(0xFFD32F2F),
        accentColor = Color(0xFFD32F2F)
    )
    MarketOption.GROSERI -> SupermarketBrandStyle(
        shortMark = "GR",
        bgColor = Color(0xFF00897B),      // Groseri Çukurova resmi yeşil + turuncu
        fgColor = Color.White,
        borderColor = Color(0xFFFB8C00),
        accentColor = Color(0xFFFB8C00)
    )
    MarketOption.CAGDAS -> SupermarketBrandStyle(
        shortMark = "ÇAĞ",
        bgColor = Color(0xFF0D47A1),      // Çağdaş Market Ankara resmi lacivert + kırmızı
        fgColor = Color.White,
        borderColor = Color(0xFFE53935),
        accentColor = Color(0xFFE53935)
    )
    MarketOption.MOPAS -> SupermarketBrandStyle(
        shortMark = "MP",
        bgColor = Color(0xFFC62828),      // Mopaş resmi kırmızı + yeşil
        fgColor = Color.White,
        borderColor = Color(0xFF2E7D32),
        accentColor = Color(0xFF66BB6A)
    )
    MarketOption.EN_UCUZ -> SupermarketBrandStyle(
        shortMark = "★",
        bgColor = Color(0xFF1B5E3F),
        fgColor = Color(0xFFFFE082),
        borderColor = Color(0xFF70D6A0),
        accentColor = Color(0xFFFFE082)
    )
}

/**
 * Her yerde kullanılabilen gerçek marka kimliğine sadık, yüksek kontrastlı vektörel süpermarket logosu.
 * Özel Canvas amblemleri (CarrefourSA kırmızı-mavi elmas, BİM kırmızı-lacivert çift şerit, ŞOK sarı-kırmızı,
 * Tarım Kredi altın başak, Yunus dalga yayı, Happy Center gülümseme yayı, FİLE yaprak şeridi vb.) ile
 * her zincir ilk bakışta tanınır.
 */
@Composable
fun SupermarketLogoIcon(
    market: MarketOption,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val style = market.brandStyle()
    val shape = RoundedCornerShape(size * 0.28f)
    val fontSize = when {
        style.shortMark.length >= 5 -> (size.value * 0.24f).sp
        style.shortMark.length == 4 -> (size.value * 0.28f).sp
        style.shortMark.length == 3 -> (size.value * 0.33f).sp
        style.shortMark.length == 2 -> (size.value * 0.40f).sp
        else -> (size.value * 0.50f).sp
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(style.bgColor)
            .border(1.dp, style.borderColor.copy(alpha = 0.85f), shape),
        contentAlignment = Alignment.Center
    ) {
        // Gerçek marka kimliği vektörel imza aksanları (Canvas — 0 bitmap tahsisi)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            when (market) {
                MarketOption.BIM -> {
                    // BİM resmi kırmızı üst-sol ve alt aksan bandı
                    drawRect(
                        color = Color(0xFFE30613),
                        topLeft = Offset(0f, h * 0.78f),
                        size = Size(w, h * 0.22f)
                    )
                }
                MarketOption.SOK -> {
                    // ŞOK resmi kırmızı alt şerit + kırmızı köşe vurgusu
                    drawRect(
                        color = Color(0xFFE30613),
                        topLeft = Offset(0f, h * 0.80f),
                        size = Size(w, h * 0.20f)
                    )
                }
                MarketOption.CARREFOURSA -> {
                    // CarrefourSA resmi sol kırmızı ok + sağ mavi ok elmas amblemi
                    val leftTri = Path().apply {
                        moveTo(w * 0.10f, h * 0.50f)
                        lineTo(w * 0.46f, h * 0.14f)
                        lineTo(w * 0.46f, h * 0.86f)
                        close()
                    }
                    val rightTri = Path().apply {
                        moveTo(w * 0.90f, h * 0.50f)
                        lineTo(w * 0.54f, h * 0.14f)
                        lineTo(w * 0.54f, h * 0.86f)
                        close()
                    }
                    drawPath(leftTri, color = Color(0xFFE30613))
                    drawPath(rightTri, color = Color(0xFF004E9E))
                    drawCircle(color = Color.White, radius = w * 0.23f, center = Offset(w * 0.50f, h * 0.50f))
                }
                MarketOption.TARIM_KREDI -> {
                    // Tarım Kredi KOOP altın başak alt yayı
                    drawArc(
                        color = Color(0xFFFFD54F),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.16f, h * 0.50f),
                        size = Size(w * 0.68f, h * 0.36f),
                        style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                    )
                }
                MarketOption.YUNUS -> {
                    // Yunus Market resmi okyanus dalgası alt yayı
                    drawArc(
                        color = Color(0xFFB3E5FC),
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(w * 0.14f, h * 0.68f),
                        size = Size(w * 0.72f, h * 0.28f),
                        style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                    )
                }
                MarketOption.HAPPY_CENTER -> {
                    // Happy Center sarı gülümseme yayı
                    drawArc(
                        color = Color(0xFFFFD600),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.18f, h * 0.54f),
                        size = Size(w * 0.64f, h * 0.34f),
                        style = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
                    )
                }
                MarketOption.FURPA, MarketOption.ONUR, MarketOption.PEHLIVANOGLU, MarketOption.GROSERI, MarketOption.CAGDAS, MarketOption.MOPAS, MarketOption.FILE -> {
                    // Resmi ikinci marka rengi alt şeridi
                    drawRoundRect(
                        color = style.accentColor,
                        topLeft = Offset(w * 0.12f, h * 0.80f),
                        size = Size(w * 0.76f, h * 0.12f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                }
                else -> Unit
            }
        }
        Text(
            text = style.shortMark,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.Black,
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

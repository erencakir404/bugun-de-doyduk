package com.erencakir.bugundedoyduk.ui.profile

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.erencakir.bugundedoyduk.data.local.MonthlySavingsScorecard
import com.erencakir.bugundedoyduk.data.local.SavingsScorecardCalculator
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.domain.UserUsageMode
import com.erencakir.bugundedoyduk.ui.components.naturalPressScale
import com.erencakir.bugundedoyduk.ui.theme.tabular

/**
 * Aylık Doğrulanabilir Tasarruf Karnesi & Mutfak Bütçesi Bileşeni.
 * Yalnızca gerçek market karşılaştırmalarından ve tamamlanan tariflerden gelen
 * doğrulanmış rakamları gösterir — asla yapay tasarruf rakamı üretmez.
 */
@Composable
fun SavingsScorecardContent(
    scorecard: MonthlySavingsScorecard,
    usageMode: UserUsageMode,
    onSetMonthlyBudget: (Double) -> Unit,
    onOpenShoppingList: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Üst başlık ve dönem rozeti
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${scorecard.monthDisplayLabel} Tasarruf Karnen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = "Doğrulanmış Veri",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        // 2x2 Gerçek İstatistik Kutuları
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScorecardMetricTile(
                label = "Alışveriş Tasarrufu",
                value = TurkishText.formatTl(scorecard.verifiedSavingsTl),
                accent = MaterialTheme.colorScheme.primary,
                accentBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.weight(1f)
            )
            ScorecardMetricTile(
                label = "Hazırlanan Tarif",
                value = "${scorecard.cookedRecipesCount}",
                accent = MaterialTheme.colorScheme.tertiary,
                accentBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.50f),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScorecardMetricTile(
                label = "Karşılaştırılan Sepet",
                value = "${scorecard.comparedBasketsCount}",
                accent = MaterialTheme.colorScheme.primary,
                accentBg = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.weight(1f)
            )
            ScorecardMetricTile(
                label = "Kayıtlı Alışveriş",
                value = TurkishText.formatTl(scorecard.totalRecordedSpendTl),
                accent = MaterialTheme.colorScheme.secondary,
                accentBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.weight(1f)
            )
        }

        if (!scorecard.hasAnyVerifiedActivity) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Henüz doğrulanmış alışveriş veya tarif kaydın yok.",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Marketler sekmesinden sepetini tamamlayıp kaydettiğinde veya bir tarifi bitirdiğinde gerçek tasarrufun buraya otomatik işlenir (sahte rakam gösterilmez).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        onClick = onOpenShoppingList,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.naturalPressScale(0.95f)
                    ) {
                        Text(
                            text = "Marketler & Sepetimi Aç →",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else {
            scorecard.bestSavedMarketLabel?.let { bestMarket ->
                Text(
                    text = "🏪 Bu ay en çok kazandıran market: $bestMarket",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        // Aylık Mutfak Bütçesi Takibi
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aylık Mutfak Bütçesi",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (scorecard.monthlyBudgetTl > 0.0) {
                        TurkishText.formatTl(scorecard.monthlyBudgetTl)
                    } else {
                        "Belirlenmedi"
                    },
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (scorecard.monthlyBudgetTl > 0.0) {
                val remaining = scorecard.remainingBudgetTl ?: 0.0
                val isOver = remaining < 0.0
                LinearProgressIndicator(
                    progress = { scorecard.budgetUsageFraction },
                    color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = if (isOver) {
                        "⚠ Bütçe ${TurkishText.formatTl(-remaining)} aşıldı"
                    } else {
                        "Kalan aylık bütçe: ${TurkishText.formatTl(remaining)}"
                    },
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Hızlı bütçe hedefi seçimi (Kullanıcı moduna göre mantıklı seçenekler)
            val budgetPresets = listOf(
                usageMode.defaultMonthlyBudgetTl.toInt(),
                3_500,
                5_000,
                8_000,
                10_000,
                15_000
            ).distinct().sorted()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                budgetPresets.forEach { preset ->
                    val selected = scorecard.monthlyBudgetTl.toInt() == preset
                    Surface(
                        onClick = { onSetMonthlyBudget(preset.toDouble()) },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.naturalPressScale(0.95f)
                    ) {
                        Text(
                            text = "${TurkishText.formatTl(preset.toDouble()).replace(",00", "")}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Paylaşılabilir Tasarruf Karnesi Butonu
        Button(
            onClick = {
                val report = SavingsScorecardCalculator.buildShareableReport(scorecard)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Bugün de Doyduk — ${scorecard.monthDisplayLabel} Tasarruf Karnem")
                    putExtra(Intent.EXTRA_TEXT, report)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Tasarruf Karneni Paylaş"))
                }
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .naturalPressScale(0.96f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Tasarruf Karnemi Paylaş",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ScorecardMetricTile(
    label: String,
    value: String,
    accent: Color,
    accentBg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accentBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

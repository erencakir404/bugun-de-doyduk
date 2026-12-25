package com.erencakir.bugundedoyduk.ui.profile

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.model.UserProfile
import com.erencakir.bugundedoyduk.domain.ChefRankPolicy
import com.erencakir.bugundedoyduk.domain.ChefTier
import com.erencakir.bugundedoyduk.domain.ModerationPolicy
import com.erencakir.bugundedoyduk.domain.UserUsageMode
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.ui.components.RecipeCard
import com.erencakir.bugundedoyduk.ui.components.naturalPressScale
import com.erencakir.bugundedoyduk.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date

private val avatarPalette = listOf(
    Color(0xFFE05336),
    Color(0xFF1F8A5B),
    Color(0xFF1B5E3F),
    Color(0xFF9333EA),
    Color(0xFFD97706),
    Color(0xFF0891B2)
)

private enum class AuthTab(val label: String) {
    LOGIN("Giriş"),
    REGISTER("Kayıt Ol"),
    OTP("Doğrulama Kodu")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onRecipeClick: (String) -> Unit,
    onQuickGuideClick: (RecipeWithCost) -> Unit,
    onOpenShoppingList: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)
    val termsCopyrightUrl = stringResource(R.string.terms_copyright_url)
    val adminScreenshotsAllowed by viewModel.adminReportScreenshotsAllowed.collectAsStateWithLifecycle()
    val voiceSettings by viewModel.voiceSettings.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val usageMode by viewModel.usageMode.collectAsStateWithLifecycle()
    val savingsScorecard by viewModel.savingsScorecard.collectAsStateWithLifecycle()
    val shoppingCount by viewModel.shoppingCount.collectAsStateWithLifecycle()
    val favoriteCount by viewModel.favoriteCount.collectAsStateWithLifecycle()
    val myRecipes by viewModel.myRecipes.collectAsStateWithLifecycle()
    val myCommentCount by viewModel.myCommentCount.collectAsStateWithLifecycle()
    val authBusy by viewModel.authBusy.collectAsStateWithLifecycle()
    val authMessage by viewModel.authMessage.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val otpPreviewCode by viewModel.otpPreviewCode.collectAsStateWithLifecycle()
    val otpSentEmail by viewModel.otpSentEmail.collectAsStateWithLifecycle()
    val isSyncingPrices by viewModel.isSyncingPrices.collectAsStateWithLifecycle()
    val priceSyncMessage by viewModel.priceSyncMessage.collectAsStateWithLifecycle()
    val priceSyncState by viewModel.priceSyncState.collectAsStateWithLifecycle()
    val userWarning by viewModel.userWarning.collectAsStateWithLifecycle()
    val openReports by viewModel.openReports.collectAsStateWithLifecycle()
    val bannedEmails by viewModel.bannedEmails.collectAsStateWithLifecycle()
    val securityAlerts by viewModel.securityAlerts.collectAsStateWithLifecycle()
    val pendingBanAppeals by viewModel.pendingBanAppeals.collectAsStateWithLifecycle()
    val moderationBusy by viewModel.moderationBusy.collectAsStateWithLifecycle()
    val moderationFeedback by viewModel.moderationFeedback.collectAsStateWithLifecycle()
    val blockedAuthors by viewModel.blockedAuthorCount.collectAsStateWithLifecycle()
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var directBanEmail by rememberSaveable { mutableStateOf("") }
    var directBanReason by rememberSaveable { mutableStateOf("") }
    val timeFormatter = remember { SimpleDateFormat("dd MMM HH:mm", TurkishText.LOCALE) }

    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showVoiceStudioSheet by remember { mutableStateOf(false) }
    var showAuthSheet by remember { mutableStateOf(false) }
    var authInitialTab by remember { mutableStateOf(AuthTab.REGISTER) }
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }
    var showAdminModerationSubScreen by rememberSaveable { mutableStateOf(false) }
    var expandedRankTitle by rememberSaveable { mutableStateOf<String?>(null) }

    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }

    BackHandler(enabled = showAdminModerationSubScreen) {
        showAdminModerationSubScreen = false
    }

    BackHandler(enabled = !showAdminModerationSubScreen && expandedSection != null) {
        expandedSection = null
    }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            showAuthSheet = false
        }
        if (!ModerationPolicy.isVerifiedAdmin(currentUser)) {
            showAdminModerationSubScreen = false
        }
    }

    if (showAdminModerationSubScreen && ModerationPolicy.isVerifiedAdmin(currentUser)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        onClick = { showAdminModerationSubScreen = false },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(40.dp)
                            .naturalPressScale(0.94f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Profil'e Dön",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Yönetim & Moderasyon",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Rol bazlı yetkili yönetici ekranı (SHA-256 doğrulandı)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = viewModel::refreshModerationPanel,
                    enabled = !moderationBusy
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Yenile")
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Herkes İçin Ekran Görüntüsü & Video İzni",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (adminScreenshotsAllowed) {
                                        "AÇIK: Sen dahil tüm kullanıcılar ekran görüntüsü/video alabilir (canlı)"
                                    } else {
                                        "KAPALI: Sadece sana özel açık — diğer kullanıcılara kilitli (FLAG_SECURE)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = adminScreenshotsAllowed,
                                onCheckedChange = viewModel::setAdminReportScreenshotsAllowed
                            )
                        }
                    }

                    moderationFeedback?.let { fb ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = fb,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Text(
                        text = "Açık Şikayetler (${openReports.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (openReports.isEmpty()) {
                        Text(
                            text = "Bekleyen şikayet bildirimi yok.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        openReports.forEach { rep ->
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
                                        text = "[${rep.targetType}] ${rep.targetTitle.ifBlank { rep.targetId }}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Yazar: ${rep.targetAuthorName} • Neden: ${rep.reason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.adminWarnUser(rep) },
                                            enabled = !moderationBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Uyar", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.adminDeleteReportedContent(rep) },
                                            enabled = !moderationBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("İçeriği Sil", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.adminBanReportedAuthor(rep) },
                                            enabled = !moderationBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Sil & E-posta Engelle", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(
                                            onClick = { viewModel.adminDismissReport(rep.id) },
                                            enabled = !moderationBusy
                                        ) {
                                            Text("Kapat", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Doğrudan E-posta Kalıcı Engelleme",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedTextField(
                        value = directBanEmail,
                        onValueChange = { directBanEmail = it },
                        label = { Text("Engellenecek E-posta") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = directBanReason,
                        onValueChange = { directBanReason = it },
                        label = { Text("Engel Nedeni (isteğe bağlı)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val target = directBanEmail.trim()
                            val reason = directBanReason.trim().ifBlank { "Topluluk kuralları ihlali" }
                            viewModel.adminBanEmailDirectly(target, reason)
                            directBanEmail = ""
                            directBanReason = ""
                        },
                        enabled = !moderationBusy && directBanEmail.contains("@"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("E-postayı Kalıcı Engelle")
                    }

                    if (bannedEmails.isNotEmpty()) {
                        Text(
                            text = "Engelli E-postalar (${bannedEmails.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        bannedEmails.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.email, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(entry.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(
                                    onClick = { viewModel.adminUnbanEmail(entry.email) },
                                    enabled = !moderationBusy
                                ) {
                                    Text("Kaldır", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Ban Özür & İtiraz Başvuruları (${pendingBanAppeals.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (pendingBanAppeals.isEmpty()) {
                        Text(
                            text = "Bekleyen ban itirazı yok.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        pendingBanAppeals.forEach { appeal ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = appeal.email,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = appeal.apologyMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = { viewModel.adminApproveBanAppeal(appeal.email) },
                                            enabled = !moderationBusy
                                        ) {
                                            Text("Onayla & Banı Kaldır (Son Şans)")
                                        }
                                        TextButton(
                                            onClick = { viewModel.adminRejectBanAppeal(appeal.email) },
                                            enabled = !moderationBusy
                                        ) {
                                            Text("Reddet", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val shelfApp = androidx.compose.ui.platform.LocalContext.current.applicationContext as com.erencakir.bugundedoyduk.BugundeDoydukApp
                    val shelfPriceRepo = shelfApp.container.priceAlertRepository
                    val shelfReports by shelfPriceRepo.shelfPriceReports.collectAsStateWithLifecycle()
                    val pendingShelfReports = remember(shelfReports) { shelfReports.filter { it.status == "PENDING" } }
                    var shelfReviewNote by remember { mutableStateOf<String?>(null) }

                    Text(
                        text = "🏷 Topluluk Raf Fiyatı Bildirimleri (${pendingShelfReports.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    shelfReviewNote?.let { note ->
                        Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (pendingShelfReports.isEmpty()) {
                        Text(
                            text = "Onay bekleyen raf fiyatı bildirimi yok.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        pendingShelfReports.forEach { rpt ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${rpt.productName} • ${rpt.marketLabel} (${rpt.city})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Bildirilen raf fiyatı: ${com.erencakir.bugundedoyduk.domain.TurkishText.formatTl(rpt.reportedPriceTl)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = {
                                                shelfReviewNote = shelfPriceRepo.reviewShelfPriceReport(rpt.id, approve = true)
                                            }
                                        ) {
                                            Text("Onayla & Güncelle")
                                        }
                                        TextButton(
                                            onClick = {
                                                shelfReviewNote = shelfPriceRepo.reviewShelfPriceReport(rpt.id, approve = false)
                                            }
                                        ) {
                                            Text("Reddet", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Klon & Tersine Mühendislik Alarmları (${securityAlerts.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (securityAlerts.isEmpty()) {
                        Text(
                            text = "Kayıtlı yetkisiz klon/kurcalama alarmı yok.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        securityAlerts.forEach { alert ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${alert.reason} • ${alert.reportedPackage}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "İmza: ${alert.certPrefix} • ${alert.installer} • v${alert.appVersion} • ${timeFormatter.format(Date(alert.createdAt))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = { viewModel.adminDeleteSecurityAlert(alert.id) },
                                        enabled = !moderationBusy
                                    ) {
                                        Text("Sil", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(84.dp))
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Marka üst başlığı
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.erencakir.bugundedoyduk.ui.components.BrandLogoAvatar(
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Hesap ve Profil",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${stringResource(R.string.app_name)} • v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (shoppingCount > 0) {
                Surface(
                    onClick = onOpenShoppingList,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.naturalPressScale(0.95f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Sepet ($shoppingCount)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Aktif topluluk uyarısı varsa en üstte göster
        userWarning?.let { warn ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = ModerationPolicy.formatWarningBanner(warn.warningCount, warn.lastReason),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        authMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        authError?.let { err ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // 1. HESAP VE PROFİL KARTI
        val user = currentUser
        if (user == null) {
            CompactAuthBannerCard(
                onOpenRegisterOrLogin = {
                    authInitialTab = AuthTab.REGISTER
                    viewModel.clearAuthFeedback()
                    showAuthSheet = true
                },
                onOpenOtp = {
                    authInitialTab = AuthTab.OTP
                    viewModel.clearAuthFeedback()
                    showAuthSheet = true
                }
            )
        } else {
            UserProfileCard(
                user = user,
                recipeCount = myRecipes.size,
                commentCount = myCommentCount,
                favoriteCount = favoriteCount,
                onEditClick = { showEditProfileSheet = true }
            )
        }

        // 2. KİŞİSEL TERCİHLER (Bölümlendirilmiş, daraltılabilir sade liste)
        Text(
            text = "Kişisel tercihler",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp)
        )

        val ambientApp = LocalContext.current.applicationContext as com.erencakir.bugundedoyduk.BugundeDoydukApp
        val ambient = ambientApp.container.ambientMusicEngine
        val musicPlaying by ambient.isPlaying.collectAsStateWithLifecycle()
        val selectedTrack by ambient.selectedTrack.collectAsStateWithLifecycle()
        val musicVolume by ambient.volume.collectAsStateWithLifecycle()
        val autoSeq by ambient.autoSequence.collectAsStateWithLifecycle()
        val currentRankBadge = remember(myRecipes.size) { ChefRankPolicy.evaluate(myRecipes.size) }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Satır 0: Tasarruf Karnesi & Aylık Mutfak Bütçesi (Doğrulanmış gerçek istatistikler)
                ProfilePreferenceRow(
                    icon = Icons.Rounded.Savings,
                    title = "Tasarruf karnesi & bütçe",
                    subtitle = if (savingsScorecard.hasAnyVerifiedActivity) {
                        "${savingsScorecard.monthDisplayLabel} • ${TurkishText.formatTl(savingsScorecard.verifiedSavingsTl)} tasarruf • ${savingsScorecard.cookedRecipesCount} tarif"
                    } else {
                        "${savingsScorecard.monthDisplayLabel} • Gerçek market tasarrufunu ve bütçeni takip et"
                    },
                    expanded = expandedSection == "scorecard",
                    onClick = { toggleSection("scorecard") }
                )
                AnimatedVisibility(visible = expandedSection == "scorecard") {
                    SavingsScorecardContent(
                        scorecard = savingsScorecard,
                        usageMode = usageMode,
                        onSetMonthlyBudget = viewModel::setMonthlyBudget,
                        onOpenShoppingList = onOpenShoppingList
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Satır 0B: Kullanıcı Modu (KYK / Öğrenci Evi / Aile / Bireysel)
                ProfilePreferenceRow(
                    icon = Icons.Rounded.Tune,
                    title = "Kullanıcı modu",
                    subtitle = "${usageMode.emoji} ${usageMode.label} • Porsiyon, ekipman ve bütçe uyumu",
                    expanded = expandedSection == "usage_mode",
                    onClick = { toggleSection("usage_mode") }
                )
                AnimatedVisibility(visible = expandedSection == "usage_mode") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserUsageMode.entries.forEach { mode ->
                            val active = usageMode == mode
                            Surface(
                                onClick = { viewModel.setUsageMode(mode) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .naturalPressScale(0.97f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${mode.emoji} ${mode.label}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (active) {
                                        Text(
                                            text = "✓ Aktif",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Satır A: Görünüm ve tema
                ProfilePreferenceRow(
                    icon = Icons.Rounded.Brightness6,
                    title = "Görünüm ve tema",
                    subtitle = "Açık, koyu, sistem • Seçili: ${themeMode.label}",
                    expanded = expandedSection == "theme",
                    onClick = { toggleSection("theme") }
                )
                AnimatedVisibility(visible = expandedSection == "theme") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val active = themeMode == mode
                            Surface(
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = CircleShape,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .naturalPressScale(0.95f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Satır B: Şehir ve marketler
                ProfilePreferenceRow(
                    icon = Icons.Rounded.LocationOn,
                    title = "Şehir ve marketler",
                    subtitle = "Konum ve fiyat tercihleri • $selectedCity",
                    expanded = expandedSection == "city",
                    onClick = { toggleSection("city") }
                )
                AnimatedVisibility(visible = expandedSection == "city") {
                    Box(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp)) {
                        com.erencakir.bugundedoyduk.ui.components.CityMarketSelectorCard(
                            selectedCity = selectedCity,
                            onSelectCity = viewModel::setSelectedCity
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Satır C: Ses ve müzik
                ProfilePreferenceRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Ses ve müzik",
                    subtitle = if (musicPlaying) {
                        "${selectedTrack.emoji} ${selectedTrack.title} • Hız ${String.format(TurkishText.LOCALE, "%.2f×", voiceSettings.ai33Speed)}"
                    } else {
                        "Ambiyans, hız (${String.format(TurkishText.LOCALE, "%.2f×", voiceSettings.ai33Speed)}) ve ses ayarı"
                    },
                    expanded = expandedSection == "audio",
                    onClick = { toggleSection("audio") }
                )
                AnimatedVisibility(visible = expandedSection == "audio") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🌿 Rahatlatıcı Doğa Müziği",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "6 melodik ambiyans • Sesli asistanda otomatik susar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = musicPlaying,
                                onCheckedChange = { ambient.setPlaying(it) }
                            )
                        }

                        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.erencakir.bugundedoyduk.data.voice.AmbientTrack.entries.forEach { track ->
                                val isSelected = track == selectedTrack
                                Surface(
                                    onClick = { ambient.selectTrack(track, autoPlay = true) },
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.naturalPressScale(0.94f)
                                ) {
                                    Text(
                                        text = "${track.emoji} ${track.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ses %${(musicVolume * 100).toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = musicVolume,
                                onValueChange = { ambient.setVolume(it) },
                                valueRange = 0.05f..1f,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { ambient.nextTrack() },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.naturalPressScale(0.94f)
                            ) {
                                Text(
                                    text = "⏭ Sonraki",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sırayla otomatik geçiş (90 sn)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = autoSeq,
                                onCheckedChange = { ambient.setAutoSequence(it) }
                            )
                        }

                        OutlinedButton(
                            onClick = { showVoiceStudioSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sesli Rehber Konuşma Hızını Ayarla (${String.format(TurkishText.LOCALE, "%.2f×", voiceSettings.ai33Speed)})")
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Satır D: Şef rütbeleri (Dokunulduğunda açılan sade rozet sistemi)
                ProfilePreferenceRow(
                    icon = Icons.Rounded.WorkspacePremium,
                    title = "Şef rütbeleri",
                    subtitle = "Rozetler ve ilerleme • ${currentRankBadge.displayLabel}",
                    expanded = expandedSection == "ranks",
                    onClick = { toggleSection("ranks") }
                )
                AnimatedVisibility(visible = expandedSection == "ranks") {
                    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Özgün tarif paylaştıkça rütben yükselir (${myRecipes.size} özgün tarif). Detayını görmek için rütbeye dokun:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ChefTier.entries.filter { it.minUniqueRecipes > 0 }.forEach { tier ->
                            val tierColor = Color(if (isDark) tier.darkAccentColorHex else tier.accentColorHex)
                            val reached = myRecipes.size >= tier.minUniqueRecipes
                            val isRankOpen = expandedRankTitle == tier.name
                            Surface(
                                onClick = {
                                    expandedRankTitle = if (isRankOpen) null else tier.name
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (reached) tierColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${if (reached) "✓ " else ""}${tier.symbol} ${tier.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (reached) tierColor else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${tier.minUniqueRecipes}+ tarif",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AnimatedVisibility(visible = isRankOpen) {
                                        Text(
                                            text = tier.shortBenefit,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. HESAP VE GÜVENLİK
        Text(
            text = "Hesap ve güvenlik",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp)
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Satır 1: Gizlilik ve güvenlik
                ProfilePreferenceRow(
                    icon = Icons.Rounded.Shield,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    title = "Gizlilik ve güvenlik",
                    subtitle = "Şifre değiştirme, engellenenler ve hesap yönetimi",
                    expanded = expandedSection == "security",
                    onClick = { toggleSection("security") }
                )
                AnimatedVisibility(visible = expandedSection == "security") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (user != null) {
                            var currentPw by rememberSaveable { mutableStateOf("") }
                            var newPw by rememberSaveable { mutableStateOf("") }
                            Text(
                                text = "Çift Doğrulamalı Şifre Değiştir",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = currentPw,
                                onValueChange = { currentPw = it },
                                label = { Text("Mevcut Şifren") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    autoCorrectEnabled = false
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newPw,
                                onValueChange = { newPw = it },
                                label = { Text("Yeni Şifre (en az 6 karakter)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    autoCorrectEnabled = false
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    viewModel.changePasswordWithTwoFactor(currentPw, newPw)
                                    currentPw = ""
                                    newPw = ""
                                },
                                enabled = !authBusy && currentPw.isNotBlank() && newPw.length >= 6,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Şifreyi Güncelle")
                            }
                        } else {
                            Text(
                                text = "Şifre değiştirme ve hesap yönetimi için e-posta ile giriş yapabilirsin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (blockedAuthors.isNotEmpty()) {
                            OutlinedButton(
                                onClick = viewModel::clearLocalBlocks,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Engellenen Kullanıcıları Temizle (${blockedAuthors.size})")
                            }
                        }

                        if (user != null) {
                            OutlinedButton(
                                onClick = { showDeleteAccountDialog = true },
                                enabled = !authBusy,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hesabımı Kalıcı Olarak Sil")
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Satır 2: Bildirimler ve fiyat güncelleme
                ProfilePreferenceRow(
                    icon = Icons.Rounded.Notifications,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    title = "Bildirimler ve fiyat güncelleme",
                    subtitle = if (priceSyncState.autoSyncEnabled) {
                        "Otomatik fiyat kontrolü açık • 12 süpermarket"
                    } else {
                        "Yalnızca manuel fiyat kontrolü"
                    },
                    expanded = expandedSection == "notifications",
                    onClick = { toggleSection("notifications") }
                )
                AnimatedVisibility(visible = expandedSection == "notifications") {
                    val notifRepo = ambientApp.container.priceAlertRepository
                    val dropAlertsEnabled by notifRepo.notificationsEnabled.collectAsStateWithLifecycle()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "İndirim & Fiyat Alarmı Bildirimleri",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Takip ettiğin ürünlerde indirim olunca bildirim gönder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = dropAlertsEnabled,
                                onCheckedChange = { notifRepo.setNotificationsEnabled(it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Otomatik Fiyat Senkronizasyonu",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "6 saatte bir ve ağ bağlantısı geldiğinde ETag kontrolü",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = priceSyncState.autoSyncEnabled,
                                onCheckedChange = viewModel::setAutoPriceSync
                            )
                        }

                        val lastSyncLabel = if (priceSyncState.lastSyncEpochMs > 0L) {
                            "Son kontrol: ${timeFormatter.format(Date(priceSyncState.lastSyncEpochMs))} • ${priceSyncState.lastStatusText}"
                        } else {
                            priceSyncState.lastStatusText
                        }
                        Text(
                            text = lastSyncLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedButton(
                            onClick = viewModel::refreshPrices,
                            enabled = !isSyncingPrices && !priceSyncState.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isSyncingPrices || priceSyncState.isSyncing) {
                                    "12 Market Fiyatı Kontrol Ediliyor…"
                                } else {
                                    "12 Süpermarket Fiyatını Şimdi Kontrol Et"
                                }
                            )
                        }

                        priceSyncMessage?.let { feedback ->
                            Text(
                                text = feedback,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Satır 3: Yasal bilgiler
                ProfilePreferenceRow(
                    icon = Icons.Rounded.Description,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    title = "Yasal bilgiler",
                    subtitle = "Gizlilik politikası, telif hakları ve yurt kuralları",
                    expanded = expandedSection == "legal",
                    onClick = { toggleSection("legal") }
                )
                AnimatedVisibility(visible = expandedSection == "legal") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Yurtta Yasak Cihazlar: Uygulamadaki hiçbir tarif odada ocak, rezistanslı ısıtıcı, tost makinesi veya elektrikli ızgara gerektirmez. ${stringResource(R.string.dorm_rule_disclaimer)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = com.erencakir.bugundedoyduk.data.security.AppCopyrightNotice.RIGHTS_STATEMENT,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl)))
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Gizlilik Politikası", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(termsCopyrightUrl)))
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Telif & Haklar", maxLines = 1)
                            }
                        }
                    }
                }

                if (user != null) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    ProfilePreferenceRow(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        iconTint = MaterialTheme.colorScheme.error,
                        title = "Oturumu kapat",
                        subtitle = "@${user.username.ifBlank { "ogrenci" }} oturumunu sonlandır",
                        expanded = false,
                        onClick = { showSignOutDialog = true }
                    )
                }
            }
        }

        // Kullanıcının paylaştığı tarifler
        if (user != null && myRecipes.isNotEmpty()) {
            Text(
                text = "Paylaştığın Tarifler (${myRecipes.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
            myRecipes.forEach { item ->
                RecipeCard(
                    item = item,
                    onClick = { onRecipeClick(item.recipe.id) },
                    onToggleFavorite = {},
                    showAuthor = false,
                    onQuickGuideClick = { onQuickGuideClick(item) }
                )
            }
        }

        // YALNIZCA YETKİLİ YÖNETİCİ HESABINDA GÖRÜNEN AYRI YÖNETİM EKRANI GİRİŞİ
        if (ModerationPolicy.isVerifiedAdmin(currentUser)) {
            Surface(
                onClick = { showAdminModerationSubScreen = true },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.naturalPressScale(0.98f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Yönetim & Moderasyon Paneli",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ayrı yönetici ekranı • ${openReports.size} şikayet • ${securityAlerts.size} güvenlik kaydı",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Aç",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(78.dp))
    }

    if (showSignOutDialog && currentUser != null) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
                Text("Oturumu Kapat")
            },
            text = {
                Text(
                    "@${currentUser?.username?.ifBlank { "ogrenci" }} hesabından çıkış yapmak istediğine emin misin? Favorilerin ve yerel ayarların cihazında korunur."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        viewModel.signOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Evet, Çıkış Yap")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showDeleteAccountDialog && currentUser != null) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = {
                com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
                Text("Hesabını Kalıcı Olarak Sil")
            },
            text = {
                Text(
                    "Hesabın (${currentUser?.email}), profil bilgilerin ve bulut oturumun kalıcı olarak silinecek. Bu işlem geri alınamaz. Devam etmek istiyor musun?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        viewModel.deleteMyAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Evet, Hesabımı Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showAuthSheet && currentUser == null) {
        val authSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAuthSheet = false },
            sheetState = authSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                authError?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                authMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                EmailAuthCard(
                    initialTab = authInitialTab,
                    isBusy = authBusy,
                    otpPreviewCode = otpPreviewCode,
                    otpSentEmail = otpSentEmail,
                    isCloudAvailable = viewModel.isCloudAuthAvailable,
                    onLogin = viewModel::signIn,
                    onRegister = viewModel::register,
                    onRequestOtp = viewModel::requestOtp,
                    onVerifyOtp = viewModel::verifyOtp,
                    onSendPasswordReset = viewModel::sendPasswordReset,
                    onSubmitBanAppeal = viewModel::submitBanAppeal
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showEditProfileSheet && currentUser != null) {
        EditProfileSheet(
            user = currentUser!!,
            onDismiss = { showEditProfileSheet = false },
            onSave = { name, username, uni, bio, colorIdx ->
                viewModel.updateProfile(name, username, uni, bio, colorIdx)
                showEditProfileSheet = false
            }
        )
    }

    if (showVoiceStudioSheet) {
        VoiceGuideSettingsSheet(
            viewModel = viewModel,
            onDismiss = {
                viewModel.stopVoicePlayback()
                showVoiceStudioSheet = false
            }
        )
    }
}

@Composable
private fun ProfilePreferenceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .naturalPressScale(0.99f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CompactAuthBannerCard(
    onOpenRegisterOrLogin: () -> Unit,
    onOpenOtp: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "E-posta ile Katıl",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Telefon gerekmez — tarif paylaş, yorum yap ve profilini oluştur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenRegisterOrLogin,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(46.dp)
                ) {
                    Text("Giriş / Kayıt Ol", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onOpenOtp,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text("6 Haneli Kod", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun EmailAuthCard(
    initialTab: AuthTab = AuthTab.REGISTER,
    isBusy: Boolean,
    otpPreviewCode: String?,
    otpSentEmail: String?,
    isCloudAvailable: Boolean,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onRequestOtp: (String) -> Unit,
    onVerifyOtp: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onSubmitBanAppeal: (String, String) -> Unit
) {
    var selectedTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var university by rememberSaveable { mutableStateOf("") }
    var otpCode by rememberSaveable { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedBorderColor = MaterialTheme.colorScheme.primary
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "E-posta ile Katıl",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Telefon numarası gerekmez — e-posta + şifre veya 6 haneli doğrulama koduyla kendi profilini oluştur, tarif paylaş ve yorum yap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3 Sekme: Giriş / Kayıt Ol / Doğrulama Kodu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuthTab.entries.forEach { tab ->
                    val active = selectedTab == tab
                    Surface(
                        onClick = { selectedTab = tab },
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("E-posta Adresi") },
                placeholder = { Text("ornek@ogrenci.edu.tr") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            when (selectedTab) {
                AuthTab.LOGIN -> {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Şifre") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onLogin(email, password) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("E-posta ile Giriş Yap")
                    }
                    TextButton(
                        onClick = { onSendPasswordReset(email) },
                        enabled = !isBusy,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = "Şifremi Unuttum (E-posta ile Yenile)",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    var showAppealForm by rememberSaveable { mutableStateOf(false) }
                    var appealMsg by rememberSaveable { mutableStateOf("") }
                    TextButton(
                        onClick = { showAppealForm = !showAppealForm },
                        enabled = !isBusy,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = "Banlı Hesap? 1 Defaya Mahsus Özür / İtiraz",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showAppealForm) {
                        OutlinedTextField(
                            value = appealMsg,
                            onValueChange = { appealMsg = it.take(500) },
                            label = { Text("Özür & Bir Daha Tekrarlamama Taahhüdü (en az 20 krk)") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSubmitBanAppeal(email, appealMsg)
                                appealMsg = ""
                                showAppealForm = false
                            },
                            enabled = !isBusy && email.contains("@") && appealMsg.trim().length >= ModerationPolicy.MIN_APPEAL_MESSAGE_LENGTH,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("1 Defaya Mahsus İtirazı Gönder")
                        }
                    }
                }

                AuthTab.REGISTER -> {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Ad Soyad / Görünen Ad") },
                        placeholder = { Text("Örn. Deniz Kaya") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Şifre (en az 6 karakter)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = university,
                        onValueChange = { university = it },
                        label = { Text("Üniversite / Yurt (isteğe bağlı)") },
                        placeholder = { Text("Örn. Muş Alparslan Üni • KYK") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onRegister(email, password, displayName, university) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("Profil Oluştur ve Katıl")
                    }
                }

                AuthTab.OTP -> {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Ad Soyad (yeni hesapsa)") },
                        placeholder = { Text("Örn. Deniz Kaya") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onRequestOtp(email) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (otpSentEmail != null) "Yeni 6 Haneli Kod İste" else "Doğrulama Kodu Gönder")
                    }

                    otpPreviewCode?.let { code ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Yerel Test Doğrulama Kodu: $code",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "Bulut/SMTP bağlanınca e-postana iletilir",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                TextButton(onClick = { otpCode = code }) {
                                    Text("Doldur")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("6 Haneli Doğrulama Kodu") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onVerifyOtp(email, otpCode, displayName) },
                        enabled = !isBusy && otpCode.length == 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("Kodu Doğrula ve Giriş Yap")
                    }
                }
            }

            if (!isCloudAvailable) {
                Text(
                    text = "Bilgi: Hesabın şu an cihazında (Room) güvenle saklanır; Firebase google-services.json eklendiğinde buluta da otomatik senkronize olur.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UserProfileCard(
    user: UserProfile,
    recipeCount: Int,
    commentCount: Int,
    favoriteCount: Int,
    onEditClick: () -> Unit
) {
    val avatarColor = avatarPalette[user.avatarColorIndex.coerceIn(0, avatarPalette.lastIndex)]
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.initials,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val chefBadge = remember(recipeCount) { ChefRankPolicy.evaluate(recipeCount) }
                    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    val rankAccentColor = Color(
                        if (isDarkTheme) chefBadge.tier.darkAccentColorHex else chefBadge.tier.accentColorHex
                    )
                    val rankBgColor = Color(
                        if (isDarkTheme) chefBadge.tier.darkBadgeBgHex else chefBadge.tier.badgeBgHex
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${chefBadge.tier.symbol} ${user.displayName}",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (chefBadge.tier.minUniqueRecipes >= 5) rankAccentColor else MaterialTheme.colorScheme.onSurface
                        )
                        if (user.isEmailVerified) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Doğrulanmış e-posta",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "@${user.username}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = rankAccentColor
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = rankBgColor
                        ) {
                            Text(
                                text = chefBadge.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = rankAccentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${user.email} • (E-postan diğer kullanıcılara gizlidir)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (user.university.isNotBlank()) {
                        Text(
                            text = user.university,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Profili Düzenle",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (user.bio.isNotBlank()) {
                Text(
                    text = user.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ProfileStatBox(value = recipeCount.toString(), label = "Tarifin")
                ProfileStatBox(value = commentCount.toString(), label = "Yorumun")
                ProfileStatBox(value = favoriteCount.toString(), label = "Favorin")
            }
        }
    }
}

@Composable
private fun ProfileStatBox(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayName by remember { mutableStateOf(user.displayName) }
    var username by remember { mutableStateOf(user.username) }
    var university by remember { mutableStateOf(user.university) }
    var bio by remember { mutableStateOf(user.bio) }
    var colorIndex by remember { mutableIntStateOf(user.avatarColorIndex) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Profilini Düzenle", style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                avatarPalette.forEachIndexed { idx, color ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (idx == colorIndex) 3.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable { colorIndex = idx }
                    )
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Ad Soyad") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Kullanıcı Adı") },
                prefix = { Text("@") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = university,
                onValueChange = { university = it },
                label = { Text("Üniversite / Yurt") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Kısa Biyografi") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(displayName, username, university, bio, colorIndex) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Profili Kaydet")
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceGuideSettingsSheet(
    viewModel: ProfileViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val saved by viewModel.voiceSettings.collectAsStateWithLifecycle()
    val voiceFeedback by viewModel.voiceFeedback.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isVoiceSpeaking.collectAsStateWithLifecycle()
    val isLoading by viewModel.isVoiceLoading.collectAsStateWithLifecycle()

    var speechSpeed by remember(saved.ai33Speed) { mutableFloatStateOf(saved.ai33Speed) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Ses Ayarı",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Adım adım sesli rehberin okuma hızını kendi mutfak ritmine göre ayarlayabilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Konuşma Hızı",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = String.format(TurkishText.LOCALE, "%.2f×", speechSpeed),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = speechSpeed,
                    onValueChange = { speechSpeed = it },
                    valueRange = 0.75f..1.30f
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (isSpeaking) viewModel.stopVoicePlayback()
                        else viewModel.testGuideVoice(speechSpeed)
                    },
                    enabled = !isLoading,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        when {
                            isLoading -> "Hazırlanıyor…"
                            isSpeaking -> "Durdur"
                            else -> "Test Et"
                        }
                    )
                }

                Button(
                    onClick = { viewModel.saveVoiceSpeed(speechSpeed) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Kaydet")
                }
            }

            voiceFeedback?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun InfoFeatureCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChefRankAndSecurityCard(
    user: UserProfile,
    uniqueRecipeCount: Int,
    isBusy: Boolean,
    onChangePassword2FA: (currentPassword: String, newPassword: String) -> Unit
) {
    val badge = remember(uniqueRecipeCount) { ChefRankPolicy.evaluate(uniqueRecipeCount) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showPasswordForm by rememberSaveable { mutableStateOf(false) }
    var currentPw by rememberSaveable { mutableStateOf("") }
    var newPw by rememberSaveable { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Şef Rütbeleri & Hesap Güvenliği",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Yalnızca daha önce paylaşılmamış özgün tarifler rütbeye sayılır (kopya/tekrar tarifler otomatik reddedilir). Mevcut rütben: ${badge.displayLabel} ($uniqueRecipeCount özgün tarif).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ChefTier.entries.filter { it.minUniqueRecipes > 0 }.forEach { tier ->
                    val tierColor = Color(if (isDark) tier.darkAccentColorHex else tier.accentColorHex)
                    val reached = uniqueRecipeCount >= tier.minUniqueRecipes
                    Text(
                        text = "${if (reached) "✓" else "•"} ${tier.symbol} ${tier.title} (${tier.minUniqueRecipes}+ tarif): ${tier.shortBenefit}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                        color = if (reached) tierColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Çift Doğrulamalı Şifre Değiştir",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (user.isEmailVerified) {
                            "1/2 E-posta doğrulandı ✓ • 2/2 Mevcut şifre onayı gerekli"
                        } else {
                            "1/2 E-posta onayı + 2/2 Mevcut şifre doğrulaması gerekir"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { showPasswordForm = !showPasswordForm }) {
                    Text(if (showPasswordForm) "Gizle" else "Değiştir")
                }
            }

            if (showPasswordForm) {
                OutlinedTextField(
                    value = currentPw,
                    onValueChange = { currentPw = it },
                    label = { Text("Mevcut Şifren") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it },
                    label = { Text("Yeni Şifre (en az 6 karakter)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onChangePassword2FA(currentPw, newPw)
                        currentPw = ""
                        newPw = ""
                    },
                    enabled = !isBusy && currentPw.isNotBlank() && newPw.length >= 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Çift Doğrulama ile Şifreyi Güncelle")
                }
            }
        }
    }
}

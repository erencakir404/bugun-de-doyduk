package com.erencakir.bugundedoyduk

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.work.WorkManager
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.erencakir.bugundedoyduk.domain.IntegrityReport
import com.erencakir.bugundedoyduk.domain.ModerationPolicy
import com.erencakir.bugundedoyduk.ui.navigation.BugundeDoydukRoot
import com.erencakir.bugundedoyduk.ui.theme.BugundeDoydukTheme
import com.erencakir.bugundedoyduk.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.system.exitProcess

class MainActivity : ComponentActivity() {
    private var integrityReport by mutableStateOf<IntegrityReport?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        // Tapjacking / görünmez katman (overlay) tıklama hırsızlığı engeli (OWASP MASVS-PLATFORM-3)
        window.decorView.filterTouchesWhenObscured = true

        // Çalışma zamanı bütünlük kontrolü — yetkisiz klon/yeniden paketlenmiş APK'larda anında dondurma + Kill-Switch
        val bootReport = AppIntegrityGuard.evaluateInstall(this, forceRecheck = true)
        integrityReport = bootReport
        val app = application as BugundeDoydukApp
        val lockedAtBoot = !bootReport.isAuthentic || app.isIntegrityLocked

        if (lockedAtBoot) {
            enforceHardFreeze()
            setContent {
                LaunchedEffect(Unit) {
                    delay(2_200L)
                    terminateTamperedProcess()
                }
                BugundeDoydukTheme(darkTheme = true) {
                    BackHandler(enabled = true) { /* Geri tuşu tamamen kilitli */ }
                    TamperLockScreen(
                        report = bootReport,
                        onOpenOfficialStore = {
                            runCatching {
                                startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/apps/details?id=com.erencakir.bugundedoyduk")
                                    )
                                )
                            }
                        },
                        onExit = { terminateTamperedProcess() }
                    )
                }
            }
            return
        }

        val appContainer = app.container

        // Varsayılan Release Ekran & USB UI-Ağacı Kazıma Koruması (Anti-AI-Klonlama & Anti-UIAutomator)
        // Yalnızca oturumu açık doğrulanmış yönetici "Ekran Görüntüsü / Sunum İzni"ni açık bıraktıysa
        // ilk açılış karesinden itibaren (Splash dahil) yansıtma açık başlar; aksi halde %100 kilitlidir.
        val bootAdminAllowed = ModerationPolicy.isAdminEmail(
            appContainer.authRepository.currentUser.value?.email
        ) && appContainer.themePreferenceManager.adminReportScreenshotsAllowed.value
        if (!BuildConfig.DEBUG && !bootAdminAllowed) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
            }
        }

        setContent {
            val themeMode by appContainer.themePreferenceManager.themeMode.collectAsStateWithLifecycle()
            val currentUser by appContainer.authRepository.currentUser.collectAsStateWithLifecycle()
            val allowAdminScreenshots by appContainer.themePreferenceManager.adminReportScreenshotsAllowed.collectAsStateWithLifecycle()
            val isAuthorizedAdmin = ModerationPolicy.isAdminEmail(currentUser?.email)
            val shouldBlockScreenshots = !BuildConfig.DEBUG && !(isAuthorizedAdmin && allowAdminScreenshots)

            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !useDarkTheme
                    controller.isAppearanceLightNavigationBars = !useDarkTheme
                    if (shouldBlockScreenshots) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
                            view.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
                        }
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_NO)
                            view.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_NO)
                        }
                    }
                }
            }

            // Sürekli çalışma zamanı bekçisi (Watchdog): oturum sırasında debugger/ptrace/Frida bağlanırsa anında dondurur ve sonlandırır
            LaunchedEffect(Unit) {
                if (!BuildConfig.DEBUG) {
                    while (true) {
                        delay(5_000L)
                        val liveReport = AppIntegrityGuard.evaluateInstall(this@MainActivity, forceRecheck = true)
                        if (!liveReport.isAuthentic) {
                            integrityReport = liveReport
                            enforceHardFreeze()
                            delay(1_800L)
                            terminateTamperedProcess()
                            break
                        }
                    }
                }
            }

            BugundeDoydukTheme(darkTheme = useDarkTheme) {
                val report = integrityReport
                if (report != null && !report.isAuthentic) {
                    BackHandler(enabled = true) { /* Geri tuşu tamamen kilitli */ }
                    TamperLockScreen(
                        report = report,
                        onOpenOfficialStore = {
                            runCatching {
                                startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/apps/details?id=com.erencakir.bugundedoyduk")
                                    )
                                )
                            }
                        },
                        onExit = { terminateTamperedProcess() }
                    )
                } else {
                    BugundeDoydukRoot(container = appContainer)
                }
            }
        }
    }

    private fun enforceHardFreeze() {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
        }
        runCatching { WorkManager.getInstance(applicationContext).cancelAllWork() }
    }

    private fun terminateTamperedProcess() {
        runCatching { WorkManager.getInstance(applicationContext).cancelAllWork() }
        finishAndRemoveTask()
        Process.killProcess(Process.myPid())
        exitProcess(0)
    }

    override fun onResume() {
        super.onResume()
        val report = AppIntegrityGuard.evaluateInstall(this, forceRecheck = true)
        integrityReport = report
        val app = application as BugundeDoydukApp
        if (!report.isAuthentic || app.isIntegrityLocked) {
            enforceHardFreeze()
            return
        }

        val appContainer = app.container
        // Uygulamaya geri dönüldüğünde ambiyans müziği kullanıcıda açıksa devam etsin
        appContainer.ambientMusicEngine.resumeFromBackground()
        // Uygulama ön plana her döndüğünde (15 dk aralıkla, ETag 304 ile ~0 KB) otomatik fiyat kontrolü
        lifecycleScope.launch(Dispatchers.IO) {
            if (appContainer.connectivityObserver.isCurrentlyOnline()) {
                appContainer.recipeRepository.autoSyncMarketPricesIfStale()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Ana ekrana çıkıldığında veya başka uygulamaya geçildiğinde arka plan müziğini anında durdur
        runCatching {
            (application as BugundeDoydukApp).container.ambientMusicEngine.pauseForBackground()
        }
    }
}

@Composable
private fun TamperLockScreen(
    report: IntegrityReport,
    onOpenOfficialStore: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GppBad,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Uygulama Güvenlik Nedeniyle Donduruldu",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Bu kurulum orijinal imza, marka bütünlüğü veya çalışma zamanı kanca doğrulamasından geçemedi. Veri erişimi, arka plan servisleri ve ekran görüntüsü tamamen kilitlendi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "İhlal Kodu: ${report.status.name} • Paket: ${report.reportedPackage}\n© 2026 Bugün de Doyduk — Tüm Hakları Saklıdır (5846 FSEK / 6769 SMK)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onOpenOfficialStore,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Resmi Google Play Sürümünü İndir")
                }
                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Uygulamayı Kapat")
                }
            }
        }
    }
}

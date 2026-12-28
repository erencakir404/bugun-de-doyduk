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
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.erencakir.bugundedoyduk.data.remote.AppUpdateNotifier
import com.erencakir.bugundedoyduk.data.remote.RemoteReleaseNotice
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.erencakir.bugundedoyduk.domain.IntegrityReport
import com.erencakir.bugundedoyduk.domain.ModerationPolicy
import com.erencakir.bugundedoyduk.ui.components.RecipePhotoHelper
import com.erencakir.bugundedoyduk.ui.navigation.BugundeDoydukRoot
import com.erencakir.bugundedoyduk.ui.security.ProvideGlobalWindowSecurity
import com.erencakir.bugundedoyduk.ui.theme.BugundeDoydukTheme
import com.erencakir.bugundedoyduk.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.system.exitProcess

class MainActivity : ComponentActivity() {
    private var integrityReport by mutableStateOf<IntegrityReport?>(null)
    private var pendingReleaseNotice by mutableStateOf<RemoteReleaseNotice?>(null)
    private var flexibleUpdateReadyToInstall by mutableStateOf(false)
    private var dismissedNoticeVersionCode: Int = 0
    private var lastResumeDeepCheckMs: Long = 0L
    private var appUpdateManager: AppUpdateManager? = null
    private val installStateListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            flexibleUpdateReadyToInstall = true
            AppUpdateNotifier.notifyUpdateDownloadedReady(applicationContext)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dış kaynaklı güvenilmeyen Intent extra yüklerini temizle (Intent fuzzing / deep-link injection engeli)
        runCatching { intent?.replaceExtras(Bundle()) }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        // Tapjacking / görünmez katman (overlay) tıklama hırsızlığı engeli (OWASP MASVS-PLATFORM-3)
        window.decorView.filterTouchesWhenObscured = true

        // Çalışma zamanı bütünlük kontrolü — hızlı önbellekli kontrol (< 1 ms, sıfır açılış beklemesi);
        // derin APK/Frida/ptrace taraması aşağıda arka plan iş parçacığında (Dispatchers.Default) anında başlar.
        val bootReport = AppIntegrityGuard.evaluateFastBoot(this)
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

        // Google Play otomatik uygulama içi güncelleme + bildirim denetimi (ilk kareden 1.8 sn sonra, 0 ms açılış etkisi)
        lifecycleScope.launch(Dispatchers.IO) {
            delay(1_800L)
            AppUpdateNotifier.ensureChannel(applicationContext)
            checkGooglePlayInAppUpdate(isResumeCheck = false)
            val remoteNotice = AppUpdateNotifier.checkRemoteReleaseAndNotify(applicationContext)
            if (remoteNotice != null && remoteNotice.versionCode > dismissedNoticeVersionCode) {
                withContext(Dispatchers.Main) {
                    pendingReleaseNotice = remoteNotice
                }
            }
        }

        // Güvenli fail-closed başlangıç: İlk kare çizilmeden önce Room/Firebase başlatmadan
        // FLAG_SECURE anında kilitlenir; yönetici/küresel izin akışı setContent içinde 0 ms gecikmeyle güncellenir.
        if (!BuildConfig.DEBUG) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (!BuildConfig.DEBUG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
        }

        setContent {
            val themeMode by appContainer.themePreferenceManager.themeMode.collectAsStateWithLifecycle()
            val currentUser by appContainer.authRepository.currentUser.collectAsStateWithLifecycle()
            val allowPublicScreenshots by appContainer.themePreferenceManager.adminReportScreenshotsAllowed.collectAsStateWithLifecycle()
            val isAuthorizedAdmin = ModerationPolicy.isVerifiedAdmin(currentUser)
            // Yönetici her zaman serbest; diğer kullanıcılar yalnızca küresel izin açıksa serbest
            val shouldBlockScreenshots = !BuildConfig.DEBUG && !isAuthorizedAdmin && !allowPublicScreenshots

            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }
            val view = LocalView.current
            if (!view.isInEditMode) {
                LaunchedEffect(useDarkTheme, shouldBlockScreenshots) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !useDarkTheme
                    controller.isAppearanceLightNavigationBars = !useDarkTheme
                    if (shouldBlockScreenshots) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                    if (!BuildConfig.DEBUG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
                        view.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
                    }
                }
            }

            // Sürekli çalışma zamanı bekçisi (Watchdog): arka plan iş parçacığında (Dispatchers.Default) çalışır;
            // ilk açılışta hemen derin doğrulama yapar, ardından 30 saniyede bir sıfır UI takılmasıyla denetler.
            LaunchedEffect(Unit) {
                if (!BuildConfig.DEBUG) {
                    var firstPass = true
                    while (true) {
                        if (!firstPass) delay(30_000L)
                        firstPass = false
                        val liveReport = withContext(Dispatchers.Default) {
                            AppIntegrityGuard.evaluateInstall(this@MainActivity, forceRecheck = true)
                        }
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
                ProvideGlobalWindowSecurity(
                    shouldBlockScreenshots = shouldBlockScreenshots,
                    activityWindow = window
                ) {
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
                        if (flexibleUpdateReadyToInstall) {
                            AlertDialog(
                                onDismissRequest = { flexibleUpdateReadyToInstall = false },
                                title = {
                                    Text("Güncelleme Hazır ✅", fontWeight = FontWeight.Bold)
                                },
                                text = {
                                    Text("Yeni Bugün de Doyduk sürümü indirildi. Yenilikleri etkinleştirmek için uygulamayı şimdi yeniden başlatın.")
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            flexibleUpdateReadyToInstall = false
                                            runCatching { appUpdateManager?.completeUpdate() }
                                        }
                                    ) {
                                        Text("Yeniden Başlat")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { flexibleUpdateReadyToInstall = false }) {
                                        Text("Sonra")
                                    }
                                }
                            )
                        } else {
                            val notice = pendingReleaseNotice
                            if (notice != null && notice.versionCode > dismissedNoticeVersionCode) {
                                AlertDialog(
                                    onDismissRequest = {
                                        if (!notice.mandatory) {
                                            dismissedNoticeVersionCode = notice.versionCode
                                            pendingReleaseNotice = null
                                        }
                                    },
                                    title = {
                                        Text(
                                            "Yeni Güncelleme Yayında 🚀 (${notice.versionName})",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    text = {
                                        Text(notice.releaseNotes)
                                    },
                                    confirmButton = {
                                        Button(
                                            onClick = {
                                                dismissedNoticeVersionCode = notice.versionCode
                                                pendingReleaseNotice = null
                                                runCatching {
                                                    startActivity(AppUpdateNotifier.buildPlayStoreIntent(this@MainActivity))
                                                }
                                            }
                                        ) {
                                            Text("Google Play'den Güncelle")
                                        }
                                    },
                                    dismissButton = if (!notice.mandatory) {
                                        {
                                            TextButton(
                                                onClick = {
                                                    dismissedNoticeVersionCode = notice.versionCode
                                                    pendingReleaseNotice = null
                                                }
                                            ) {
                                                Text("Daha Sonra")
                                            }
                                        }
                                    } else null
                                )
                            }
                        }
                    }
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
        val app = application as BugundeDoydukApp
        val appContainer = app.container

        // Google Play otomatik uygulama içi güncelleme + bildirim denetimi (ilk kareden 1.8 sn sonra, 0 ms açılış etkisi)
        lifecycleScope.launch(Dispatchers.IO) {
            delay(1_800L)
            AppUpdateNotifier.ensureChannel(applicationContext)
            checkGooglePlayInAppUpdate(isResumeCheck = false)
            val remoteNotice = AppUpdateNotifier.checkRemoteReleaseAndNotify(applicationContext)
            if (remoteNotice != null && remoteNotice.versionCode > dismissedNoticeVersionCode) {
                withContext(Dispatchers.Main) {
                    pendingReleaseNotice = remoteNotice
                }
            }
        }
        // Uygulamaya geri dönüldüğünde ambiyans müziği kullanıcıda açıksa devam etsin
        appContainer.ambientMusicEngine.resumeFromBackground()

        // Bütünlük kontrolü + ETag fiyat senkronunu arka plan iş parçacığında çalıştır (5 sn debounce, 0 ms UI donması)
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastResumeDeepCheckMs >= 5_000L) {
            lastResumeDeepCheckMs = now
            lifecycleScope.launch(Dispatchers.Default) {
                val report = AppIntegrityGuard.evaluateInstall(this@MainActivity, forceRecheck = true)
                withContext(Dispatchers.Main) {
                    integrityReport = report
                    if (!report.isAuthentic || app.isIntegrityLocked) {
                        enforceHardFreeze()
                    }
                }
                if (report.isAuthentic && !app.isIntegrityLocked) {
                    withContext(Dispatchers.IO) {
                        if (appContainer.connectivityObserver.isCurrentlyOnline()) {
                            appContainer.recipeRepository.autoSyncMarketPricesIfStale()
                            checkGooglePlayInAppUpdate(isResumeCheck = true)
                        }
                    }
                }
            }
        }
    }

    private fun checkGooglePlayInAppUpdate(isResumeCheck: Boolean) {
        if (BuildConfig.DEBUG) return
        runCatching {
            val manager = appUpdateManager ?: AppUpdateManagerFactory.create(applicationContext).also {
                appUpdateManager = it
                runCatching { it.registerListener(installStateListener) }
            }
            manager.appUpdateInfo.addOnSuccessListener { info ->
                runCatching {
                    if (info.installStatus() == InstallStatus.DOWNLOADED) {
                        flexibleUpdateReadyToInstall = true
                        return@addOnSuccessListener
                    }
                    val updateReady = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                        info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                    if (!updateReady) return@addOnSuccessListener

                    val preferredType = when {
                        info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) &&
                            (isResumeCheck && info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) ->
                            AppUpdateType.IMMEDIATE
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) && !isResumeCheck ->
                            AppUpdateType.FLEXIBLE
                        info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) && !isResumeCheck ->
                            AppUpdateType.IMMEDIATE
                        else -> null
                    }
                    if (preferredType != null && !isFinishing && !isDestroyed) {
                        @Suppress("DEPRECATION")
                        manager.startUpdateFlowForResult(
                            info,
                            this@MainActivity,
                            AppUpdateOptions.newBuilder(preferredType).build(),
                            1901
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { appUpdateManager?.unregisterListener(installStateListener) }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        intent.replaceExtras(Bundle())
        super.onNewIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        // Arka plana geçildiğinde geçici kamera önbelleğini sıfırlayarak temizle ve müziği durdur
        RecipePhotoHelper.purgeTempCameraFiles(this)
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

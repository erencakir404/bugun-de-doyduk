package com.erencakir.bugundedoyduk.ui.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.Window
import android.view.WindowManager
import android.view.inspector.WindowInspector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import com.erencakir.bugundedoyduk.BuildConfig

/**
 * Uygulama geneli pencere güvenlik durumu (yönetici / küresel ekran görüntüsü politikası).
 */
val LocalShouldBlockScreenshots = staticCompositionLocalOf { !BuildConfig.DEBUG }

/**
 * Ana Activity penceresi dışında Jetpack Compose'un oluşturduğu tüm ayrı alt pencerelere
 * (`ModalBottomSheet`, `AlertDialog`, `Dialog`, `Popup`) otomatik olarak:
 * 1. Tapjacking koruması (`filterTouchesWhenObscured = true`),
 * 2. USB `uiautomator dump` ve yetkisiz AI ekran ağacı kazıma engeli (`ACCESSIBILITY_DATA_SENSITIVE_YES`, API 34+),
 * 3. Küresel ekran görüntüsü politikasına bağlı `FLAG_SECURE` bayrağını
 * anlık olarak uygular.
 */
object WindowSecurityEnforcer {

    fun hardenViewHierarchy(rootView: View, blockScreenshots: Boolean) {
        rootView.filterTouchesWhenObscured = true
        if (!BuildConfig.DEBUG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            rootView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
        }
        // Alt pencere / DialogWindow varsa FLAG_SECURE bayrağını senkronla
        findWindowFromView(rootView)?.let { win ->
            applyWindowFlags(win, blockScreenshots)
        }
    }

    fun applyWindowFlags(window: Window, blockScreenshots: Boolean) {
        window.decorView.filterTouchesWhenObscured = true
        if (blockScreenshots) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (!BuildConfig.DEBUG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
        }
    }

    /**
     * Süreç içindeki açık tüm kök pencereleri (ModalBottomSheetWindow, Dialog, PopupLayout dahil)
     * tarayıp güvenlik bayraklarını zorlar (API 29+ WindowInspector).
     */
    fun sweepAllProcessWindows(activityWindow: Window?, blockScreenshots: Boolean) {
        activityWindow?.let { applyWindowFlags(it, blockScreenshots) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val views = WindowInspector.getGlobalWindowViews()
                for (v in views) {
                    hardenViewHierarchy(v, blockScreenshots)
                    // WindowManager.LayoutParams üzerinden kök pencere bayrağını da güncelle
                    val lp = v.layoutParams as? WindowManager.LayoutParams
                    if (lp != null) {
                        val hasSecure = (lp.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
                        if (blockScreenshots && !hasSecure) {
                            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_SECURE
                            updateViewLayoutSafely(v, lp)
                        } else if (!blockScreenshots && hasSecure) {
                            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_SECURE.inv()
                            updateViewLayoutSafely(v, lp)
                        }
                    }
                }
            }
        }
    }

    private fun updateViewLayoutSafely(view: View, lp: WindowManager.LayoutParams) {
        runCatching {
            if (view.isAttachedToWindow) {
                val wm = view.context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.updateViewLayout(view, lp)
            }
        }
    }

    private fun findWindowFromView(view: View): Window? {
        var current: View? = view
        while (current != null) {
            if (current is DialogWindowProvider) return current.window
            val parent = current.parent
            current = parent as? View
        }
        return findActivity(view.context)?.window
    }

    private tailrec fun findActivity(context: Context?): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    fun markDescendantsSensitive(view: View) {
        if (BuildConfig.DEBUG || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        view.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                view.getChildAt(i)?.let { child ->
                    child.filterTouchesWhenObscured = true
                    child.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
                }
            }
        }
    }
}

/**
 * Kök Activity içeriğini sararak odak değişimlerinde ve yeni alt pencere (BottomSheet / Dialog)
 * açılışlarında tüm pencereleri otomatik olarak sertleştirir.
 */
@Composable
fun ProvideGlobalWindowSecurity(
    shouldBlockScreenshots: Boolean,
    activityWindow: Window,
    content: @Composable () -> Unit
) {
    val hostView = LocalView.current
    LaunchedEffect(shouldBlockScreenshots) {
        WindowSecurityEnforcer.sweepAllProcessWindows(activityWindow, shouldBlockScreenshots)
    }
    DisposableEffect(hostView, shouldBlockScreenshots) {
        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener {
            WindowSecurityEnforcer.sweepAllProcessWindows(activityWindow, shouldBlockScreenshots)
        }
        hostView.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        onDispose {
            runCatching {
                hostView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            }
        }
    }
    CompositionLocalProvider(LocalShouldBlockScreenshots provides shouldBlockScreenshots) {
        content()
    }
}

/**
 * Herhangi bir `Dialog`, `AlertDialog` veya `ModalBottomSheet` açıldığında yalnızca açılışta ve
 * ekran görüntüsü izni değiştiğinde çalışır (her recomposition'da JNI çağrısı yapmaz!).
 */
@Composable
fun SecureChildWindowEffect() {
    val view = LocalView.current
    val blockScreenshots = LocalShouldBlockScreenshots.current
    if (!view.isInEditMode) {
        LaunchedEffect(view, blockScreenshots) {
            WindowSecurityEnforcer.hardenViewHierarchy(view, blockScreenshots)
            WindowSecurityEnforcer.markDescendantsSensitive(view.rootView)
            WindowSecurityEnforcer.sweepAllProcessWindows(null, blockScreenshots)
        }
    }
}

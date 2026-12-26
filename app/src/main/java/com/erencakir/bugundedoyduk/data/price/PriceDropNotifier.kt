package com.erencakir.bugundedoyduk.data.price

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.erencakir.bugundedoyduk.MainActivity
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.domain.PriceDropEvent
import com.erencakir.bugundedoyduk.domain.TurkishText

/**
 * Favori ürünlerde fiyat düşüşü yakalandığında yerel Android bildirimi gönderir.
 * Android 13+ (API 33+) üzerinde POST_NOTIFICATIONS iznini güvenle kontrol eder.
 */
object PriceDropNotifier {
    const val CHANNEL_ID = "bdd_price_drop_alerts"
    private const val CHANNEL_NAME = "Fiyat Düşüş Alarmları"
    private const val CHANNEL_DESC = "Takip ettiğiniz 20 süpermarket (9 ulusal + 11 bölgesel) ürünlerinde fiyat düştüğünde bildirim gönderir."

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyPriceDrops(context: Context, events: List<PriceDropEvent>): Boolean {
        if (events.isEmpty() || !hasPermission(context)) return false
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            401,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, body) = if (events.size == 1) {
            val e = events.first()
            val brandSuffix = if (e.brand.isNotBlank()) " (${e.brand})" else ""
            "✨ ★ İndirim Fırsatı: ${e.productName}" to
                "★ ${e.cheapestMarket.label}$brandSuffix: ${TurkishText.formatTl(e.oldPriceTl)} → ${TurkishText.formatTl(e.newPriceTl)} (-${TurkishText.formatTl(e.dropTl)}, %${e.dropPercent} indirim!)"
        } else {
            val top = events.first()
            "✨ ★ ${events.size} Üründe İndirim & Kampanya!" to
                "★ ${top.productName} ${top.cheapestMarket.label}'de ${TurkishText.formatTl(top.newPriceTl)} (-${TurkishText.formatTl(top.dropTl)}) ve ${events.size - 1} fırsat daha."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(
                4000 + (events.first().normalizedKey.hashCode() and 0x0FFF),
                notification
            )
            true
        }.getOrDefault(false)
    }
}

package com.erencakir.bugundedoyduk.ui.components

import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Uzun süreli kullanımda bellek şişmesi (GC Thrashing) ve ana iş parçacığı görsel çözme takılmalarını
 * tamamen ortadan kaldıran bayt-sınırlı görsel motoru:
 * - Adet bazlı sınırsız büyüme yerine bayt-bütçeli (`LruCache.sizeOf` KB) önbellek kullanır.
 * - Yerleşik WebP fotoğraflarını kart boyutuna tam uygun `640 px` genişlik + `RGB_565` formatına
 *   (`~430 KB` / görsel) indirger ve `prepareToDraw()` ile GPU doku yüklemesini `Dispatchers.IO`'da hazırlar.
 * - `1024x1024` (`4.2 MB`) `brand_logo` görselini ana iş parçacığında `painterResource` ile çözmek yerine
 *   tek seferde `128x128` (`64 KB`) olarak önbellekler.
 * - Android `onTrimMemory` sinyallerine anında yanıt vererek GC baskısını sıfırda tutar.
 */
object RecipePhotoHelper {

    private const val TARGET_WIDTH = 640
    private const val TARGET_HEIGHT = 420
    private const val MAX_BASE64_LENGTH = 96_000
    private const val DRAWABLE_MAX_WIDTH_PX = 640
    private const val LOGO_MAX_PX = 128

    // Bayt-bütçeli (KB cinsinden) önbellekler: tüm 48 tarif (~20 MB) rahatça sığar ama RAM asla şişmez!
    private val maxHeapKb: Int = (Runtime.getRuntime().maxMemory() / 1024L).toInt().coerceAtLeast(65_536)
    private val drawableCacheMaxKb: Int = min(maxHeapKb / 7, 26 * 1024).coerceAtLeast(12 * 1024)
    private val customCacheMaxKb: Int = min(maxHeapKb / 20, 8 * 1024).coerceAtLeast(4 * 1024)

    private val bitmapCache = object : LruCache<Int, ImageBitmap>(customCacheMaxKb) {
        override fun sizeOf(key: Int, value: ImageBitmap): Int =
            ((value.width * value.height * 2) / 1024).coerceAtLeast(1)
    }

    private val drawableBitmapCache = object : LruCache<Int, ImageBitmap>(drawableCacheMaxKb) {
        override fun sizeOf(key: Int, value: ImageBitmap): Int =
            ((value.width * value.height * 2) / 1024).coerceAtLeast(1)
    }

    @Volatile
    private var cachedBrandLogo: ImageBitmap? = null

    @Suppress("DEPRECATION")
    fun onTrimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> {
                bitmapCache.evictAll()
                drawableBitmapCache.trimToSize(drawableCacheMaxKb / 3)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                bitmapCache.trimToSize(customCacheMaxKb / 2)
                drawableBitmapCache.trimToSize(drawableCacheMaxKb / 2)
            }
        }
    }

    fun purgeTempCameraFiles(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "camera_photos")
            dir.listFiles()?.forEach { shredAndDelete(it) }
        }
    }

    private fun shredAndDelete(file: File) {
        runCatching {
            if (file.exists() && file.isFile) {
                val wipeLen = minOf(file.length(), 8192L).toInt()
                if (wipeLen > 0) {
                    RandomAccessFile(file, "rws").use { raf ->
                        raf.seek(0L)
                        raf.write(ByteArray(wipeLen))
                    }
                }
                file.delete()
            }
        }
    }

    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        dir.listFiles()?.forEach { shredAndDelete(it) }
        val file = File(dir, "dish_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun getCachedBrandLogo(): ImageBitmap? = cachedBrandLogo

    fun decodeBrandLogoSync(context: Context): ImageBitmap? {
        cachedBrandLogo?.let { return it }
        return runCatching {
            val res = context.applicationContext.resources
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inScaled = false
            }
            BitmapFactory.decodeResource(res, R.drawable.brand_logo, bounds)
            var sample = 1
            while ((bounds.outWidth / sample) >= LOGO_MAX_PX * 2 &&
                (bounds.outHeight / sample) >= LOGO_MAX_PX * 2
            ) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeResource(res, R.drawable.brand_logo, opts) ?: return null
            val finalBmp = if (raw.width > LOGO_MAX_PX) {
                Bitmap.createScaledBitmap(raw, LOGO_MAX_PX, LOGO_MAX_PX, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else {
                raw
            }
            finalBmp.prepareToDraw()
            finalBmp.asImageBitmap().also { cachedBrandLogo = it }
        }.getOrNull()
    }

    fun getCachedDrawable(@DrawableRes resId: Int): ImageBitmap? = drawableBitmapCache.get(resId)

    fun decodeDrawableSync(context: Context, @DrawableRes resId: Int): ImageBitmap? {
        drawableBitmapCache.get(resId)?.let { return it }
        return runCatching {
            val resources = context.applicationContext.resources
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inScaled = false
            }
            BitmapFactory.decodeResource(resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while ((bounds.outWidth / (sampleSize * 2)) >= DRAWABLE_MAX_WIDTH_PX) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inScaled = false
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = BitmapFactory.decodeResource(resources, resId, opts) ?: return null
            val finalBmp = if (decoded.width > DRAWABLE_MAX_WIDTH_PX) {
                val ratio = DRAWABLE_MAX_WIDTH_PX.toFloat() / decoded.width.toFloat()
                val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, DRAWABLE_MAX_WIDTH_PX, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            finalBmp.prepareToDraw()
            finalBmp.asImageBitmap().also { drawableBitmapCache.put(resId, it) }
        }.getOrNull()
    }

    suspend fun warmUpDrawables(context: Context, resIds: Collection<Int>) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        decodeBrandLogoSync(appCtx)
        resIds.distinct().take(16).forEach { id ->
            if (drawableBitmapCache.get(id) == null) {
                decodeDrawableSync(appCtx, id)
            }
        }
    }

    fun encodeUriToBase64(context: Context, uri: Uri): String? {
        val isOwnTempCameraUri = uri.authority == "${context.packageName}.fileprovider"
        return try {
            encodeUriToBase64Internal(context, uri)
        } finally {
            if (isOwnTempCameraUri) {
                purgeTempCameraFiles(context)
            }
        }
    }

    private fun encodeUriToBase64Internal(context: Context, uri: Uri): String? = runCatching {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > TARGET_WIDTH * 2 &&
            (bounds.outHeight / sampleSize) > TARGET_HEIGHT * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val rotationDegrees = readExifRotation(context, uri)
        val oriented = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        val scale = max(
            TARGET_WIDTH.toFloat() / oriented.width.toFloat(),
            TARGET_HEIGHT.toFloat() / oriented.height.toFloat()
        )
        val scaledW = (oriented.width * scale).roundToInt().coerceAtLeast(TARGET_WIDTH)
        val scaledH = (oriented.height * scale).roundToInt().coerceAtLeast(TARGET_HEIGHT)
        val scaled = Bitmap.createScaledBitmap(oriented, scaledW, scaledH, true).also {
            if (it !== oriented) oriented.recycle()
        }
        val cropX = ((scaledW - TARGET_WIDTH) / 2).coerceAtLeast(0)
        val cropY = ((scaledH - TARGET_HEIGHT) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(scaled, cropX, cropY, TARGET_WIDTH, TARGET_HEIGHT).also {
            if (it !== scaled) scaled.recycle()
        }

        val out = ByteArrayOutputStream()
        var quality = 76
        var encoded: String
        do {
            out.reset()
            cropped.compress(Bitmap.CompressFormat.JPEG, quality, out)
            encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            quality -= 10
        } while (encoded.length > MAX_BASE64_LENGTH && quality >= 36)

        cropped.recycle()
        encoded.takeIf { it.length <= MAX_BASE64_LENGTH }
    }.getOrNull()

    fun getCachedBase64Bitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return bitmapCache.get(base64.hashCode())
    }

    fun decodeBase64Bitmap(base64: String): ImageBitmap? {
        if (base64.isBlank() || base64.length > 130_000) return null
        val key = base64.hashCode()
        bitmapCache.get(key)?.let { return it }
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
            bmp.prepareToDraw()
            bmp.asImageBitmap().also { bitmapCache.put(key, it) }
        }.getOrNull()
    }

    private fun readExifRotation(context: Context, uri: Uri): Float = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)
}

@Composable
fun BrandLogoAvatar(
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cached = remember { RecipePhotoHelper.getCachedBrandLogo() }
    val logo by produceState(initialValue = cached) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                RecipePhotoHelper.decodeBrandLogoSync(context)
            }
        }
    }
    val ready = logo
    if (ready != null) {
        Image(
            bitmap = ready,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh))
    }
}

@Composable
fun RecipeCoverImage(
    recipe: Recipe,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (recipe.photoBase64.isNotBlank()) {
        val cached = remember(recipe.photoBase64) {
            RecipePhotoHelper.getCachedBase64Bitmap(recipe.photoBase64)
        }
        val customBitmap by produceState(initialValue = cached, key1 = recipe.photoBase64) {
            if (value == null) {
                value = withContext(Dispatchers.IO) {
                    RecipePhotoHelper.decodeBase64Bitmap(recipe.photoBase64)
                }
            }
        }
        val ready = customBitmap
        if (ready != null) {
            Image(
                bitmap = ready,
                contentDescription = recipe.title,
                contentScale = contentScale,
                modifier = modifier
            )
            return
        }
    }

    if (recipe.source == RecipeSource.COMMUNITY) {
        val emoji = when (recipe.category) {
            RecipeCategory.YEMEK -> "🍲"
            RecipeCategory.KAHVALTI -> "🥐"
            RecipeCategory.KEK_TATLI -> "🍰"
            RecipeCategory.ATISTIRMALIK -> "🥪"
        }
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                    )
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Text(text = emoji, fontSize = 30.sp)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)
                ) {
                    Text(
                        text = "Topluluk Tarifi • ${recipe.category.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    } else {
        val context = LocalContext.current
        val photoRes = remember(recipe.id) {
            RecipePhotoMapper.drawableFor(recipe)
        }
        val cachedDrawable = remember(photoRes) {
            RecipePhotoHelper.getCachedDrawable(photoRes)
        }
        val loadedBitmap by produceState(initialValue = cachedDrawable, key1 = photoRes) {
            if (value == null) {
                value = withContext(Dispatchers.IO) {
                    RecipePhotoHelper.decodeDrawableSync(context, photoRes)
                }
            }
        }
        val readyBitmap = loadedBitmap
        if (readyBitmap != null) {
            Image(
                bitmap = readyBitmap,
                contentDescription = recipe.title,
                contentScale = contentScale,
                modifier = modifier
            )
        } else {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        }
    }
}

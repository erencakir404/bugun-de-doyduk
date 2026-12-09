package com.erencakir.bugundedoyduk.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.core.content.FileProvider
import com.erencakir.bugundedoyduk.data.model.Recipe
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Kullanıcının galeriden seçtiği veya kamerayla çektiği yemek fotoğrafını:
 * - EXIF yönüne göre düzeltir,
 * - 640x420 (3:2) boyutuna ölçekleyip sıkıştırır (~25-60 KB),
 * - Firestore ücretsiz planda (Spark) doğrudan saklanabilecek Base64 metnine çevirir,
 * - Kartlarda 60 FPS akıcılık için bellekte LRU önbelleğiyle çözer.
 */
object RecipePhotoHelper {

    private const val TARGET_WIDTH = 640
    private const val TARGET_HEIGHT = 420
    private const val MAX_BASE64_LENGTH = 96_000

    private val bitmapCache = LruCache<Int, ImageBitmap>(24)

    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        // Eski tek kullanımlık önbellek fotoğraflarını temiz tut
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(4)?.forEach {
            runCatching { it.delete() }
        }
        val file = File(dir, "dish_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun encodeUriToBase64(context: Context, uri: Uri): String? = runCatching {
        val resolver = context.contentResolver

        // 1. Önce boyutları oku (yüksek megapiksel fotoğraflarda OOM önleme)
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

        // 2. EXIF döndürme açısını uygula
        val rotationDegrees = readExifRotation(context, uri)
        val oriented = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        // 3. 3:2 (640x420) merkez kırpma ve ölçekleme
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

        // 4. Sıkıştır ve Base64 sınırını garanti et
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

    fun decodeBase64Bitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        val key = base64.hashCode()
        bitmapCache.get(key)?.let { return it }
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
fun RecipeCoverImage(
    recipe: Recipe,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val customBitmap = remember(recipe.photoBase64) {
        RecipePhotoHelper.decodeBase64Bitmap(recipe.photoBase64)
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = recipe.title,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        val photoRes = remember(recipe.id, recipe.title, recipe.ingredients) {
            RecipePhotoMapper.drawableFor(recipe)
        }
        Image(
            painter = painterResource(id = photoRes),
            contentDescription = recipe.title,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

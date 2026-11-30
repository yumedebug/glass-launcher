package jp.amulab.glasslauncher.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

class WallpaperRepository(private val context: Context) {

    suspend fun load(blurRadius: Int): Bitmap = withContext(Dispatchers.IO) {
        val metrics = context.resources.displayMetrics
        val targetWidth = 270
        val targetHeight = max(
            480,
            (targetWidth * metrics.heightPixels.toFloat() / metrics.widthPixels).roundToInt()
        )

        val source = runCatching {
            WallpaperManager.getInstance(context).drawable?.toBitmap()
        }.getOrNull() ?: return@withContext fallbackBitmap(targetWidth, targetHeight)

        runCatching {
            val cropped = cropCenter(source, targetWidth, targetHeight)
            val small = Bitmap.createScaledBitmap(cropped, targetWidth, targetHeight, true)
            if (cropped !== small && cropped !== source) cropped.recycle()

            val pixels = IntArray(targetWidth * targetHeight)
            small.getPixels(pixels, 0, targetWidth, 0, 0, targetWidth, targetHeight)
            val radius = (blurRadius / 2).coerceIn(0, 18)
            val blurred = if (radius > 0) boxBlur(pixels, targetWidth, targetHeight, radius) else pixels
            val result = Bitmap.createBitmap(blurred, targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
            if (small !== source) small.recycle()
            result
        }.getOrElse {
            fallbackBitmap(targetWidth, targetHeight)
        }.also {
            source.recycle()
        }
    }

    private fun cropCenter(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val sourceRatio = source.width.toFloat() / source.height.toFloat()
        val targetRatio = targetWidth.toFloat() / targetHeight.toFloat()
        return if (sourceRatio > targetRatio) {
            val width = (source.height * targetRatio).roundToInt().coerceAtLeast(1)
            val x = (source.width - width) / 2
            Bitmap.createBitmap(source, x, 0, width, source.height)
        } else {
            val height = (source.width / targetRatio).roundToInt().coerceAtLeast(1)
            val y = (source.height - height) / 2
            Bitmap.createBitmap(source, 0, y, source.width, height)
        }
    }

    private fun boxBlur(source: IntArray, width: Int, height: Int, radius: Int): IntArray {
        var current = source
        repeat(2) {
            val horizontal = IntArray(width * height)
            val vertical = IntArray(width * height)
            horizontalBlur(current, horizontal, width, height, radius)
            verticalBlur(horizontal, vertical, width, height, radius)
            current = vertical
        }
        return current
    }

    private fun horizontalBlur(input: IntArray, output: IntArray, width: Int, height: Int, radius: Int) {
        val window = radius * 2 + 1
        for (y in 0 until height) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (offset in -radius..radius) {
                val p = input[y * width + offset.coerceIn(0, width - 1)]
                a += p ushr 24 and 0xFF
                r += p ushr 16 and 0xFF
                g += p ushr 8 and 0xFF
                b += p and 0xFF
            }
            for (x in 0 until width) {
                output[y * width + x] =
                    (a / window shl 24) or (r / window shl 16) or (g / window shl 8) or (b / window)
                val add = input[y * width + (x + radius + 1).coerceAtMost(width - 1)]
                val remove = input[y * width + (x - radius).coerceAtLeast(0)]
                a += (add ushr 24 and 0xFF) - (remove ushr 24 and 0xFF)
                r += (add ushr 16 and 0xFF) - (remove ushr 16 and 0xFF)
                g += (add ushr 8 and 0xFF) - (remove ushr 8 and 0xFF)
                b += (add and 0xFF) - (remove and 0xFF)
            }
        }
    }

    private fun verticalBlur(input: IntArray, output: IntArray, width: Int, height: Int, radius: Int) {
        val window = radius * 2 + 1
        for (x in 0 until width) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (offset in -radius..radius) {
                val p = input[offset.coerceIn(0, height - 1) * width + x]
                a += p ushr 24 and 0xFF
                r += p ushr 16 and 0xFF
                g += p ushr 8 and 0xFF
                b += p and 0xFF
            }
            for (y in 0 until height) {
                output[y * width + x] =
                    (a / window shl 24) or (r / window shl 16) or (g / window shl 8) or (b / window)
                val add = input[(y + radius + 1).coerceAtMost(height - 1) * width + x]
                val remove = input[(y - radius).coerceAtLeast(0) * width + x]
                a += (add ushr 24 and 0xFF) - (remove ushr 24 and 0xFF)
                r += (add ushr 16 and 0xFF) - (remove ushr 16 and 0xFF)
                g += (add ushr 8 and 0xFF) - (remove ushr 8 and 0xFF)
                b += (add and 0xFF) - (remove and 0xFF)
            }
        }
    }

    private fun fallbackBitmap(width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(0xFF2A2114.toInt(), 0xFF0C0A08.toInt(), 0xFF030303.toInt()),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        paint.shader = RadialGradient(
            width * 0.72f, height * 0.22f, width * 0.9f,
            intArrayOf(0x66C9A557, 0x22A77B2A, 0x00000000),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        paint.shader = RadialGradient(
            width * 0.12f, height * 0.78f, width * 0.8f,
            intArrayOf(0x333D2910, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        return bitmap
    }
}

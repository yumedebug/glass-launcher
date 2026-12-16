package jp.amulab.glasslauncher.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import jp.amulab.glasslauncher.model.AppRef

/**
 * アプリのアイコンを Bitmap 化してキャッシュする。
 * AdaptiveIcon は前景だけを描く (背景の色板を落としてガラス円に載せるため)。
 */
object IconCache {
    private const val SIZE = 192
    private val cache = LruCache<String, Bitmap>(256)

    fun icon(context: Context, ref: AppRef): Bitmap? {
        cache.get(ref.key)?.let { return it }
        val drawable = try {
            val pm = context.packageManager
            val component = android.content.ComponentName(ref.pkg, ref.cls)
            pm.getActivityIcon(component)
        } catch (e: Exception) {
            try {
                context.packageManager.getApplicationIcon(ref.pkg)
            } catch (e2: Exception) {
                null
            }
        } ?: return null
        val bitmap = drawableToBitmap(drawable)
        cache.put(ref.key, bitmap)
        return bitmap
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (drawable is AdaptiveIconDrawable) {
            val fg = drawable.foreground
            if (fg != null) {
                // 前景は本来 108dp 中の安全領域に収まる想定なので、少し拡大して描く
                val inset = -(SIZE * 0.18f).toInt()
                fg.setBounds(inset, inset, SIZE - inset, SIZE - inset)
                fg.draw(canvas)
                return bitmap
            }
        }
        drawable.setBounds(0, 0, SIZE, SIZE)
        drawable.draw(canvas)
        return bitmap
    }

    fun clear() {
        cache.evictAll()
    }
}

package jp.amulab.glasslauncher.util

import android.content.Context
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object IconCache {
    private val cache = object : LruCache<String, ImageBitmap>(160) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = 1
    }

    fun peek(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun load(context: Context, packageName: String, sizePx: Int = 144): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val manager = context.packageManager
                val drawable = manager.getApplicationIcon(packageName)
                drawable.toBitmap(sizePx, sizePx).asImageBitmap()
            }.getOrNull()?.also { cache.put(packageName, it) }
        }
    }

    fun clear() {
        cache.evictAll()
    }
}

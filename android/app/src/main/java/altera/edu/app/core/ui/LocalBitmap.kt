package altera.edu.app.core.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private val downsampledBitmapCache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

/**
 * Decodes a local image off the main thread with downsampling so profile and
 * attachment previews never block the UI or allocate a full-resolution bitmap.
 */
@Composable
fun rememberDownsampledBitmap(path: String, maxSizePx: Int = 512): Bitmap? {
    val state = remember(path, maxSizePx) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path, maxSizePx) {
        val file = if (path.isBlank()) null else File(path)
        val key = "$path|$maxSizePx|${file?.lastModified() ?: 0L}"
        val cached = downsampledBitmapCache.get(key)
        if (cached != null && !cached.isRecycled) {
            state.value = cached
            return@LaunchedEffect
        }
        state.value = withContext(Dispatchers.IO) {
            if (file == null || !file.exists()) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / sample > maxSizePx || bounds.outHeight / sample > maxSizePx) {
                    sample *= 2
                }
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            }.getOrNull()?.also { downsampledBitmapCache.put(key, it) }
        }
    }
    return state.value
}

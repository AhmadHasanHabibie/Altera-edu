package altera.edu.app.data.attachments

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class PreparedImage(
    val localPath: String,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val base64: String,
)

@Singleton
class ImageAttachmentStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val allowed = setOf("image/jpeg", "image/png", "image/webp", "image/jpg")

    fun prepare(uri: Uri, maxDim: Int = 1600, maxBytes: Int = 1_500_000): Result<PreparedImage> = runCatching {
        val resolver = context.contentResolver
        val mime = (resolver.getType(uri) ?: "image/jpeg").lowercase().let { if (it == "image/jpg") "image/jpeg" else it }
        if (mime !in allowed) error("Format gambar tidak didukung. Pakai JPG, PNG, atau WebP.")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: error("Gambar tidak bisa dibaca.")
        val srcW = bounds.outWidth.coerceAtLeast(1)
        val srcH = bounds.outHeight.coerceAtLeast(1)
        val sample = computeSample(srcW, srcH, maxDim)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bmp0 = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: error("Gambar tidak bisa dibaca.")
        val bmp = scaleToMax(bmp0, maxDim)

        var quality = 88
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            val fmt = if (mime == "image/png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            bmp.compress(fmt, if (fmt == Bitmap.CompressFormat.PNG) 100 else quality, out)
            bytes = out.toByteArray()
            quality -= 8
        } while (bytes.size > maxBytes && quality >= 50 && mime != "image/png")

        if (bytes.size > maxBytes && mime == "image/png") {
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bytes = out.toByteArray()
        }
        if (bytes.size > maxBytes) error("Ukuran gambar terlalu besar. Coba pilih gambar yang lebih kecil.")

        val dir = File(context.filesDir, "chat_attachments").apply { mkdirs() }
        val ext = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
        val file = File(dir, "img_${UUID.randomUUID()}.$ext")
        file.outputStream().use { it.write(bytes) }
        if (bmp !== bmp0) bmp0.recycle()
        bmp.recycle()

        PreparedImage(
            localPath = file.absolutePath,
            mimeType = if (ext == "png") "image/png" else if (ext == "webp") "image/webp" else "image/jpeg",
            width = bounds.outWidth,
            height = bounds.outHeight,
            sizeBytes = bytes.size.toLong(),
            base64 = Base64.encodeToString(bytes, Base64.NO_WRAP),
        )
    }

    fun deleteByPaths(paths: Collection<String>) {
        paths.forEach { p -> runCatching { File(p).takeIf { it.exists() }?.delete() } }
    }

    private fun computeSample(w: Int, h: Int, maxDim: Int): Int {
        var s = 1
        var ww = w
        var hh = h
        while (ww / 2 >= maxDim || hh / 2 >= maxDim) { s *= 2; ww /= 2; hh /= 2 }
        return s.coerceAtLeast(1)
    }

    private fun scaleToMax(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val maxSide = maxOf(w, h)
        if (maxSide <= maxDim) return src
        val scale = maxDim.toFloat() / maxSide.toFloat()
        val nw = (w * scale).toInt().coerceAtLeast(1)
        val nh = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }
}

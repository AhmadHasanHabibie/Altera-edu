package altera.edu.app.data.importer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ExtractionResult(
    val title: String,
    val sourceType: String,
    val mimeType: String?,
    val internalPath: String?,
    val contentText: String,
    val chunks: List<String>,
    val pageCount: Int?,
)

@Singleton
class DocumentImportManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    suspend fun importFromUri(uri: Uri): ExtractionResult = withContext(Dispatchers.IO) {
        val name = queryDisplayName(uri) ?: "dokumen-${System.currentTimeMillis()}"
        val mime = context.contentResolver.getType(uri)
        val ext = name.substringAfterLast('.', "").lowercase()
        val type = when {
            mime == "application/pdf" || ext == "pdf" -> "PDF"
            mime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" || ext == "docx" -> "DOCX"
            mime?.startsWith("image/") == true || ext in setOf("jpg", "jpeg", "png", "webp", "heic") -> "IMAGE"
            else -> error("Format file tidak didukung. Gunakan PDF, DOCX, atau gambar.")
        }

        val internalFile = copyToInternal(uri, name, type)
        val (text, pages) = when (type) {
            "PDF" -> extractPdf(internalFile)
            "DOCX" -> extractDocx(internalFile) to null
            "IMAGE" -> extractImageFile(internalFile) to 1
            else -> "" to null
        }
        val finalText = text.trim().ifBlank { "(Tidak ada teks yang bisa diekstrak. Coba gambar lebih jelas atau file lain.)" }
        ExtractionResult(
            title = name.substringBeforeLast('.').ifBlank { name },
            sourceType = type,
            mimeType = mime,
            internalPath = internalFile.absolutePath,
            contentText = finalText,
            chunks = chunkText(finalText),
            pageCount = pages,
        )
    }

    suspend fun importFromBitmap(bitmap: Bitmap): ExtractionResult = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "imports/images").apply { mkdirs() }
        val file = File(dir, "camera-${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
        val text = ocrBitmap(bitmap).trim().ifBlank { "(Tidak ada teks terdeteksi dari kamera.)" }
        ExtractionResult(
            title = "Foto ${SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())}",
            sourceType = "IMAGE",
            mimeType = "image/jpeg",
            internalPath = file.absolutePath,
            contentText = text,
            chunks = chunkText(text),
            pageCount = 1,
        )
    }

    private fun copyToInternal(uri: Uri, name: String, type: String): File {
        val sub = when (type) { "PDF" -> "pdf"; "DOCX" -> "docx"; else -> "images" }
        val dir = File(context.filesDir, "imports/$sub").apply { mkdirs() }
        val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "file" }
        val target = File(dir, "${UUID.randomUUID()}-$safeName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        } ?: error("Gagal membuka file.")
        return target
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            }
        }.getOrNull()
    }

    private suspend fun extractPdf(file: File): Pair<String, Int> {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                val sb = StringBuilder()
                val pageCount = renderer.pageCount
                for (i in 0 until pageCount) {
                    renderer.openPage(i).use { page ->
                        val scale = 2
                        val width = (page.width * scale).coerceAtMost(1400)
                        val height = (page.height * scale).coerceAtMost(2000)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val text = ocrBitmap(bmp)
                        if (text.isNotBlank()) {
                            sb.appendLine("[Halaman ${i + 1}]")
                            sb.appendLine(text.trim())
                            sb.appendLine()
                        }
                        bmp.recycle()
                    }
                }
                return sb.toString() to pageCount
            }
        }
    }

    private fun extractDocx(file: File): String {
        ZipInputStream(file.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xml = zis.readBytes().toString(Charsets.UTF_8)
                    val paraSplit = xml.replace("</w:p>", "\n").replace("<w:tab/>", "\t").replace("<w:br/>", "\n")
                    val rough = paraSplit.replace(Regex("<[^>]+>"), "")
                        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                        .replace("&quot;", "\"").replace("&apos;", "'")
                    return rough.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return ""
    }

    private suspend fun extractImageFile(file: File): String {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return ""
        return ocrBitmap(bitmap)
    }

    private suspend fun ocrBitmap(bitmap: Bitmap): String {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = recognizer.process(image).await()
        return result.text
    }

    fun chunkText(text: String, maxChars: Int = 1800): List<String> {
        val clean = text.replace("\r\n", "\n").trim()
        if (clean.isEmpty()) return listOf("")
        if (clean.length <= maxChars) return listOf(clean)
        val paras = clean.split(Regex("\n\n+"))
        val chunks = mutableListOf<String>()
        var current = StringBuilder()
        fun flush() { if (current.isNotEmpty()) { chunks.add(current.toString().trim()); current = StringBuilder() } }
        for (p in paras) {
            val para = p.trim()
            if (para.isEmpty()) continue
            if (para.length > maxChars) {
                flush()
                var i = 0
                while (i < para.length) { val end = (i + maxChars).coerceAtMost(para.length); chunks.add(para.substring(i, end).trim()); i = end }
                continue
            }
            if (current.length + para.length + 2 > maxChars) flush()
            if (current.isNotEmpty()) current.append("\n\n")
            current.append(para)
        }
        flush()
        return chunks.filter { it.isNotBlank() }.ifEmpty { listOf(clean.take(maxChars)) }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result -> if (cont.isActive) cont.resume(result) }
    addOnFailureListener { e -> if (cont.isActive) cont.resumeWithException(e) }
    addOnCanceledListener { if (cont.isActive) cont.cancel() }
}

package altera.edu.app.data.files

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

data class ImportedFileMeta(
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val localPath: String,
    val extractedText: String?,
    val pageCount: Int? = null,
    val isImage: Boolean = false,
    val imageBase64: String? = null,
    val warning: String? = null,
)

@Singleton
class FileImportProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val supported = setOf(
        "application/pdf",
        "text/plain",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "image/jpeg", "image/png", "image/jpg", "image/webp"
    )

    fun process(uri: Uri, maxTextChars: Int = 60_000): Result<ImportedFileMeta> = runCatching {
        val resolver = context.contentResolver
        val rawMime = (resolver.getType(uri) ?: guessMime(uri)).lowercase().let { if (it == "image/jpg") "image/jpeg" else it }
        if (rawMime !in supported) error("Format file belum didukung. Pakai PDF, TXT, DOCX, JPG, PNG, atau WebP.")

        val (name, size) = queryMeta(uri)
        val safeName = name.ifBlank { "file_${UUID.randomUUID()}" }
        val dir = File(context.filesDir, "imports").apply { mkdirs() }
        val ext = safeName.substringAfterLast('.', "")
        val stored = File(dir, "imp_${UUID.randomUUID()}${if (ext.isNotBlank()) ".$ext" else ""}")
        resolver.openInputStream(uri)?.use { input -> stored.outputStream().use { input.copyTo(it) } } ?: error("File tidak bisa dibaca.")

        when {
            rawMime.startsWith("image/") -> processImage(stored, rawMime, safeName, size)
            rawMime == "text/plain" -> processTxt(stored, rawMime, safeName, size, maxTextChars)
            rawMime == "application/pdf" -> processPdf(stored, rawMime, safeName, size, maxTextChars)
            rawMime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> processDocx(stored, rawMime, safeName, size, maxTextChars)
            else -> error("Format file belum didukung.")
        }
    }

    fun delete(localPath: String) { runCatching { File(localPath).takeIf { it.exists() }?.delete() } }

    private fun processTxt(file: File, mime: String, name: String, size: Long, maxChars: Int): ImportedFileMeta {
        val text = file.readText(Charsets.UTF_8).replace("\u0000", "").trim()
        val clipped = text.take(maxChars)
        val warn = if (text.length > maxChars) "Teks sangat panjang, hanya ${clipped.length} karakter awal yang dipakai." else null
        return ImportedFileMeta(name, mime, size, file.absolutePath, clipped, null, false, null, warn)
    }

    private fun processDocx(file: File, mime: String, name: String, size: Long, maxChars: Int): ImportedFileMeta {
        val sb = StringBuilder()
        ZipInputStream(BufferedInputStream(file.inputStream())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    sb.append(parseDocxXml(zis))
                    break
                }
                entry = zis.nextEntry
            }
        }
        val text = sb.toString().replace(Regex("[ \\t]+"), " ").replace(Regex("\\n{3,}"), "\n\n").trim()
        if (text.isBlank()) error("DOCX tidak berisi teks yang bisa dibaca.")
        val clipped = text.take(maxChars)
        val warn = if (text.length > maxChars) "Dokumen panjang, hanya bagian awal yang dipakai." else null
        return ImportedFileMeta(name, mime, size, file.absolutePath, clipped, null, false, null, warn)
    }

    private fun parseDocxXml(input: InputStream): String {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newPullParser()
        parser.setInput(input, "UTF-8")
        val out = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> if (parser.name == "t") out.append(parser.nextText())
                XmlPullParser.END_TAG -> if (parser.name == "p" || parser.name == "br") out.append('\n')
            }
            event = parser.next()
        }
        return out.toString()
    }

    private fun processPdf(file: File, mime: String, name: String, size: Long, maxChars: Int): ImportedFileMeta {
        val doc = android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY))
        val sb = StringBuilder()
        val maxPages = minOf(doc.pageCount, 20)
        // PdfRenderer has no text extraction API; we render pages for image-based handling fallback.
        // For digital PDFs, many will have no selectable text here; we store as page-image context marker.
        doc.close()
        // Best-effort: try extracting visible ASCII text by naive scan (lightweight, no external dep)
        val raw = runCatching { extractPdfStrings(file) }.getOrDefault("")
        val text = raw.replace(Regex("\\s+"), " ").trim()
        if (text.length >= 60) {
            val clipped = text.take(maxChars)
            val warn = buildString {
                if (text.length > maxChars) append("Dokumen panjang, hanya bagian awal yang dipakai. ")
                append("Ekstraksi PDF bersifat sederhana; kalau hasilnya kurang akurat, coba kirim halaman sebagai gambar.")
            }.trim()
            return ImportedFileMeta(name, mime, size, file.absolutePath, clipped, maxPages, false, null, warn)
        }
        // scanned/complex PDF: keep file and signal image/page handling needed
        return ImportedFileMeta(
            displayName = name, mimeType = mime, sizeBytes = size, localPath = file.absolutePath,
            extractedText = null, pageCount = maxPages, isImage = false, imageBase64 = null,
            warning = "PDF ini tampaknya scan/gambar atau teksnya sulit diekstrak otomatis. Coba kirim halaman sebagai gambar (JPG/PNG) untuk dibaca AI."
        )
    }

    private fun extractPdfStrings(file: File): String {
        val bytes = file.readBytes()
        val text = StringBuilder()
        var i = 0
        val max = bytes.size
        fun isText(b: Int) = b in 32..126 || b == 10 || b == 13 || b == 9
        while (i < max) {
            val b = bytes[i].toInt() and 0xFF
            if (b == '('.code) {
                val sb = StringBuilder(); i++; var depth = 1
                while (i < max && depth > 0) {
                    val c = bytes[i].toInt() and 0xFF
                    if (c == '\\'.code) { if (i + 1 < max) { sb.append((bytes[i+1].toInt() and 0xFF).toChar()); i += 2; continue } }
                    if (c == '('.code) depth++
                    if (c == ')'.code) { depth--; if (depth == 0) { i++; break } }
                    if (isText(c)) sb.append(c.toChar())
                    i++
                }
                val s = sb.toString().trim()
                if (s.length >= 4 && s.any { it.isLetter() }) text.append(s).append(' ')
            } else i++
            if (text.length > 120_000) break
        }
        return text.toString()
    }

    private fun processImage(file: File, mime: String, name: String, size: Long): ImportedFileMeta {
        val bytes = file.readBytes()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return ImportedFileMeta(name, mime, bytes.size.toLong(), file.absolutePath, null, null, true, base64, null)
    }

    private fun queryMeta(uri: Uri): Pair<String, Long> {
        var name = ""; var size = 0L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val si = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst()) {
                if (ni >= 0) name = c.getString(ni) ?: ""
                if (si >= 0) size = c.getLong(si)
            }
        }
        return name to size
    }

    private fun guessMime(uri: Uri): String {
        val last = (uri.lastPathSegment ?: "").lowercase()
        return when {
            last.endsWith(".pdf") -> "application/pdf"
            last.endsWith(".txt") -> "text/plain"
            last.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            last.endsWith(".png") -> "image/png"
            last.endsWith(".webp") -> "image/webp"
            last.endsWith(".jpg") || last.endsWith(".jpeg") -> "image/jpeg"
            else -> "application/octet-stream"
        }
    }
}

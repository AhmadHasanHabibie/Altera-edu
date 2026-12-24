package altera.edu.app.core.ui.richtext

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.ui.TactileSurface

private const val MAX_MARKDOWN_CHARS = 200_000
private const val MAX_CODE_CHARS = 50_000

sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
    data class BulletList(val items: List<String>) : MdBlock()
    data class NumberedList(val items: List<String>, val start: Int = 1) : MdBlock()
    data class Quote(val text: String, val callout: String? = null) : MdBlock()
    data class Code(val lang: String?, val code: String) : MdBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock()
    data object Divider : MdBlock()
    data class Math(val expr: String) : MdBlock()
}

fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val normalized = input.take(MAX_MARKDOWN_CHARS).replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.lines()
    val out = mutableListOf<MdBlock>()
    var i = 0
    fun flushPara(buf: MutableList<String>) {
        val t = buf.joinToString("\n").trimEnd()
        if (t.isNotBlank()) {
            // split standalone $$ block that ended up inside paragraph
            val parts = splitParagraphMath(t)
            out.addAll(parts)
        }
        buf.clear()
    }
    val para = mutableListOf<String>()
    while (i < lines.size) {
        val raw = lines[i]
        val t = raw.trimEnd()
        val trimmed = t.trim()
        if (trimmed.isEmpty()) { flushPara(para); i++; continue }

        // fenced code
        if (trimmed.startsWith("```")) {
            flushPara(para)
            val lang = trimmed.removePrefix("```").trim().ifBlank { null }
            i++
            val code = StringBuilder()
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                code.append(lines[i])
                code.append('\n')
                i++
            }
            if (i < lines.size) i++
            out += MdBlock.Code(lang, code.toString().trimEnd())
            continue
        }

        // display math block $$ ... $$
        if (trimmed == "$$") {
            flushPara(para); i++
            val m = StringBuilder()
            while (i < lines.size && lines[i].trim() != "$$") { m.append(lines[i]).append('\n'); i++ }
            if (i < lines.size && lines[i].trim() == "$$") i++
            val expr = m.toString().trim()
            if (expr.isNotBlank()) out += MdBlock.Math(expr)
            continue
        }
        if (trimmed.startsWith("$$")) {
            val closeIdx = trimmed.indexOf("$$", startIndex = 2)
            if (closeIdx >= 2) {
                val expr = trimmed.substring(2, closeIdx).trim()
                if (expr.isNotBlank()) { flushPara(para); out += MdBlock.Math(expr); i++; continue }
            } else {
                // multiline $$ ... $$ starting on same line
                flushPara(para)
                val m = StringBuilder()
                val first = trimmed.removePrefix("$$")
                if (first.isNotBlank()) m.append(first).append('\n')
                i++
                while (i < lines.size && !lines[i].trim().contains("$$")) { m.append(lines[i]).append('\n'); i++ }
                if (i < lines.size) {
                    val last = lines[i]
                    val before = last.substringBefore("$$")
                    if (before.isNotBlank()) m.append(before).append('\n')
                    i++
                }
                val expr = m.toString().trim()
                if (expr.isNotBlank()) out += MdBlock.Math(expr)
                continue
            }
        }

        // heading
        val h = Regex("^(#{1,6})\\s+(.*)$").find(trimmed)
        if (h != null) { flushPara(para); out += MdBlock.Heading(h.groupValues[1].length, h.groupValues[2].trim()); i++; continue }

        // divider
        if (Regex("^(-{3,}|\\*{3,}|_{3,})$").matches(trimmed)) { flushPara(para); out += MdBlock.Divider; i++; continue }

        // table
        if (trimmed.contains('|') && i + 1 < lines.size && Regex("^\\s*\\|?\\s*:?[-]{2,}").containsMatchIn(lines[i + 1])) {
            flushPara(para)
            val tableLines = mutableListOf<String>()
            while (i < lines.size && lines[i].contains('|')) { tableLines += lines[i]; i++ }
            val parsed = parseTable(tableLines)
            if (parsed != null) out += parsed
            continue
        }

        // quote / callout
        if (trimmed.startsWith(">")) {
            flushPara(para)
            val q = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                q += lines[i].trim().removePrefix(">").trimStart()
                i++
            }
            val first = q.firstOrNull().orEmpty()
            val callout = Regex("^\\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION|SUMMARY|DEFINITION|EXAMPLE|KEY)\\]\\s*(.*)$", RegexOption.IGNORE_CASE).find(first)
            if (callout != null) {
                val label = callout.groupValues[1].uppercase()
                val rest = (listOf(callout.groupValues[2]) + q.drop(1)).joinToString("\n").trim()
                out += MdBlock.Quote(rest, label)
            } else {
                out += MdBlock.Quote(q.joinToString("\n").trim(), null)
            }
            continue
        }

        // bullet list
        if (Regex("^[-*+]\\s+").containsMatchIn(trimmed)) {
            flushPara(para)
            val items = mutableListOf<String>()
            while (i < lines.size && Regex("^[-*+]\\s+").containsMatchIn(lines[i].trim())) {
                items += lines[i].trim().replaceFirst(Regex("^[-*+]\\s+"), "")
                i++
            }
            out += MdBlock.BulletList(items); continue
        }

        // numbered list (preserve source start, but render sequentially)
        val numMatch = Regex("^(\\d+)\\.\\s+(.*)$").find(trimmed)
        if (numMatch != null) {
            flushPara(para)
            val startNum = numMatch.groupValues[1].toIntOrNull() ?: 1
            val items = mutableListOf<String>()
            while (i < lines.size) {
                val m2 = Regex("^(\\d+)\\.\\s+(.*)$").find(lines[i].trim()) ?: break
                items += m2.groupValues[2]
                i++
            }
            val last = out.lastOrNull()
            if (last is MdBlock.NumberedList) {
                // continue numbering across model-emitted "1." resets / split blocks
                out[out.lastIndex] = MdBlock.NumberedList(last.items + items, last.start)
            } else {
                out += MdBlock.NumberedList(items, startNum)
            }
            continue
        }

        para += t; i++
    }
    flushPara(para)
    return mergeAdjacentLists(out)
}

private fun mergeAdjacentLists(blocks: List<MdBlock>): List<MdBlock> {
    if (blocks.isEmpty()) return blocks
    val out = mutableListOf<MdBlock>()
    for (b in blocks) {
        val last = out.lastOrNull()
        when {
            b is MdBlock.BulletList && last is MdBlock.BulletList -> out[out.lastIndex] = MdBlock.BulletList(last.items + b.items)
            b is MdBlock.NumberedList && last is MdBlock.NumberedList && b.start == last.start + last.items.size -> out[out.lastIndex] = MdBlock.NumberedList(last.items + b.items, last.start)
            else -> out += b
        }
    }
    return out
}

private fun splitParagraphMath(text: String): List<MdBlock> {
    // Extract standalone $$...$$ blocks that occupy their own line inside a paragraph
    val lines = text.lines()
    val out = mutableListOf<MdBlock>()
    val buf = mutableListOf<String>()
    var i = 0
    while (i < lines.size) {
        val tr = lines[i].trim()
        if (tr == "$$") {
            val para = buf.joinToString("\n").trim(); if (para.isNotBlank()) out += MdBlock.Paragraph(para); buf.clear()
            i++; val m = StringBuilder()
            while (i < lines.size && lines[i].trim() != "$$") { m.append(lines[i]).append('\n'); i++ }
            if (i < lines.size && lines[i].trim() == "$$") i++
            val expr = m.toString().trim(); if (expr.isNotBlank()) out += MdBlock.Math(expr)
            continue
        }
        if (tr.startsWith("$$") && tr.endsWith("$$") && tr.length > 4) {
            val para = buf.joinToString("\n").trim(); if (para.isNotBlank()) out += MdBlock.Paragraph(para); buf.clear()
            out += MdBlock.Math(tr.removePrefix("$$").removeSuffix("$$").trim()); i++; continue
        }
        buf += lines[i]; i++
    }
    val para = buf.joinToString("\n").trim(); if (para.isNotBlank()) out += MdBlock.Paragraph(para)
    return out.ifEmpty { listOf(MdBlock.Paragraph(text)) }
}

private fun parseTable(lines: List<String>): MdBlock.Table? {
    if (lines.size < 2) return null
    fun cells(s: String) = s.trim().trim('|').split('|').map { it.trim() }
    val headers = cells(lines[0])
    val rows = lines.drop(2).map { row -> cells(row).let { c -> if (c.size < headers.size) c + List(headers.size - c.size) { "" } else c.take(headers.size) } }
    return MdBlock.Table(headers, rows)
}

@Composable
fun RichMarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val limited = remember(markdown) { markdown.take(MAX_MARKDOWN_CHARS) }
    val blocks = remember(limited) {
        runCatching { parseMarkdownBlocks(limited) }
            .getOrElse { listOf(MdBlock.Paragraph(limited)) }
    }
    SelectionContainer {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (blocks.isEmpty()) {
                InlineMarkdownText(limited)
            } else {
                blocks.forEach { block -> RenderBlock(block) }
            }
        }
    }
}

@Composable
private fun RenderBlock(block: MdBlock) {
    when (block) {
        is MdBlock.Heading -> Text(
            text = inlineMarkdown(block.text),
            style = when (block.level) { 1 -> MaterialTheme.typography.titleLarge; 2 -> MaterialTheme.typography.titleMedium; else -> MaterialTheme.typography.titleSmall },
            color = AlteraPalette.TextPrimary,
            fontWeight = FontWeight.SemiBold,
        )
        is MdBlock.Paragraph -> InlineMarkdownText(block.text)
        is MdBlock.BulletList -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            block.items.forEach { item ->
                Row {
                    Text("•", color = AlteraPalette.Primary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) { InlineMarkdownText(item) }
                }
            }
        }
        is MdBlock.NumberedList -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            block.items.forEachIndexed { idx, item ->
                Row {
                    Text("${block.start + idx}.", color = AlteraPalette.Primary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) { InlineMarkdownText(item) }
                }
            }
        }
        is MdBlock.Quote -> CalloutBlock(block.text, block.callout)
        is MdBlock.Code -> CodeBlock(block.lang, block.code)
        is MdBlock.Table -> TableBlock(block.headers, block.rows)
        is MdBlock.Divider -> Box(Modifier.fillMaxWidth().height(1.dp).background(AlteraPalette.Border))
        is MdBlock.Math -> MathBlock(block.expr)
    }
}

@Composable
fun InlineMarkdownText(text: String) {
    val safe = remember(text) { text.take(MAX_MARKDOWN_CHARS) }
    val segments = remember(safe) {
        runCatching { splitInlineMath(safe) }.getOrElse { listOf(InlineSeg.Text(safe)) }
    }
    if (segments.none { it is InlineSeg.Math }) {
        val annotated = remember(safe) { inlineMarkdown(safe) }
        Text(text = annotated, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary)
    } else {
        // Render mixed text+inline-math as a flow row
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            segments.forEach { seg ->
                when (seg) {
                    is InlineSeg.Text -> if (seg.value.isNotEmpty()) {
                        val annotated = remember(seg.value) { inlineMarkdown(seg.value) }
                        Text(text = annotated, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary)
                    }
                    is InlineSeg.Math -> {
                        MathExpression(expr = seg.expr, display = false, color = AlteraPalette.TextPrimary)
                    }
                }
            }
        }
    }
}

private sealed class InlineSeg {
    data class Text(val value: String) : InlineSeg()
    data class Math(val expr: String) : InlineSeg()
}

private fun splitInlineMath(text: String): List<InlineSeg> {
    val out = mutableListOf<InlineSeg>()
    val buf = StringBuilder()
    var i = 0
    fun flushText() { if (buf.isNotEmpty()) { out += InlineSeg.Text(buf.toString()); buf.clear() } }
    while (i < text.length) {
        // inline code: do not parse math inside
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i) {
                buf.append(text.substring(i, end + 1)); i = end + 1; continue
            }
        }
        // skip escaped dollar
        if (text[i] == '\\' && i + 1 < text.length && text[i + 1] == '$') {
            buf.append('$'); i += 2; continue
        }
        // display $$ inside inline context -> treat as inline math segment
        if (text.startsWith("$$", i)) {
            val end = text.indexOf("$$", i + 2)
            if (end > i + 2) {
                flushText(); out += InlineSeg.Math(text.substring(i + 2, end).trim()); i = end + 2; continue
            }
        }
        if (text[i] == '$') {
            val end = findInlineMathEnd(text, i + 1)
            if (end > i + 1) {
                val expr = text.substring(i + 1, end)
                if (looksLikeMath(expr)) {
                    flushText(); out += InlineSeg.Math(expr.trim()); i = end + 1; continue
                }
            }
        }
        buf.append(text[i]); i++
    }
    flushText()
    return out.ifEmpty { listOf(InlineSeg.Text(text)) }
}

private fun findInlineMathEnd(s: String, start: Int): Int {
    var i = start
    while (i < s.length) {
        val c = s[i]
        if (c == '\\') { i += 2; continue }
        if (c == '$') return i
        if (c == '\n') return -1 // don't span lines for single-$
        i++
    }
    return -1
}

private fun looksLikeMath(s: String): Boolean {
    val t = s.trim()
    if (t.isEmpty()) return false
    if (t.any { it in "^_{}\\" }) return true
    if (Regex("[=+*/<>≤≥×÷]").containsMatchIn(t)) return true
    if (Regex("^[A-Za-z]$").matches(t)) return true
    if (Regex("^[A-Za-z0-9]{1,4}$").matches(t) && t.any { it.isLetter() }) return true // $x1$, $n$
    // pure number: treat as math only when short (likely math) - currency like $100 is usually written without closing $
    if (Regex("^-?\\d+(?:[.,]\\d+)?$").matches(t)) return t.length <= 6
    if (t.length <= 30 && Regex("^[A-Za-z0-9\\s+\\-*/=().,^_]+$").matches(t) && t.any { it.isDigit() || it == '=' || it == '+' || it == '-' || it == '/' || it == '*' }) return true
    return false
}

fun inlineMarkdown(text: String): AnnotatedString {
    // lightweight inline parser: code, bold, italic, links. math is handled by splitInlineMath.
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("`", i) -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i + 1) { withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = AlteraPalette.SurfaceAlt, color = AlteraPalette.PrimaryDark)) { append(text.substring(i + 1, end)) }; i = end + 1 } else { append('`'); i++ }
                }
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end > i + 2) { withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(text.substring(i + 2, end)) }; i = end + 2 } else { append("**"); i += 2 }
                }
                text.startsWith("__", i) -> {
                    val end = text.indexOf("__", i + 2)
                    if (end > i + 2) { withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(text.substring(i + 2, end)) }; i = end + 2 } else { append("__"); i += 2 }
                }
                text.startsWith("*", i) && (i + 1 < text.length && text[i + 1] != ' ') -> {
                    val end = text.indexOf('*', i + 1)
                    if (end > i + 1) { withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }; i = end + 1 } else { append('*'); i++ }
                }
                text.startsWith("_", i) && (i + 1 < text.length && text[i + 1] != ' ') -> {
                    val end = text.indexOf('_', i + 1)
                    if (end > i + 1) { withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }; i = end + 1 } else { append('_'); i++ }
                }
                text.startsWith("[", i) -> {
                    val close = text.indexOf(']', i + 1)
                    val openParen = if (close >= 0 && close + 1 < text.length && text[close + 1] == '(') close + 1 else -1
                    val closeParen = if (openParen >= 0) text.indexOf(')', openParen + 1) else -1
                    if (close > i + 1 && closeParen > openParen) {
                        withStyle(SpanStyle(color = AlteraPalette.Primary, fontWeight = FontWeight.Medium)) { append(text.substring(i + 1, close)) }
                        i = closeParen + 1
                    } else { append('['); i++ }
                }
                else -> { append(text[i]); i++ }
            }
        }
    }
}

@Composable
private fun CodeBlock(lang: String?, code: String) {
    val clipboard = LocalClipboardManager.current
    val safeCode = remember(code) { code.take(MAX_CODE_CHARS) }
    val highlighted = remember(safeCode, lang) {
        runCatching { highlightCode(safeCode, lang) }.getOrElse { AnnotatedString(safeCode) }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, AlteraPalette.BorderStrong, RoundedCornerShape(12.dp)).background(AlteraPalette.SurfaceAlt)) {
        Row(Modifier.fillMaxWidth().background(AlteraPalette.IceBlue).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text((lang ?: "code").lowercase(), style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary, modifier = Modifier.weight(1f))
            TactileSurface(onClick = { clipboard.setText(AnnotatedString(safeCode)) }, shape = RoundedCornerShape(8.dp), color = AlteraPalette.Surface, border = androidx.compose.foundation.BorderStroke(1.dp, AlteraPalette.Border), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Text("Salin", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextPrimary)
            }
        }
        Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp)) {
            Text(text = highlighted, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = AlteraPalette.TextPrimary)
        }
    }
}

fun highlightCode(code: String, lang: String?): AnnotatedString {
    val keywords = when ((lang ?: "").lowercase()) {
        "kotlin", "kt" -> listOf("fun","val","var","class","object","interface","if","else","when","for","while","return","import","package","data","sealed","suspend","private","public","override","null","true","false")
        "java" -> listOf("class","interface","public","private","protected","static","void","new","return","if","else","for","while","import","package","null","true","false")
        "python", "py" -> listOf("def","class","import","from","return","if","elif","else","for","while","try","except","with","as","None","True","False","lambda")
        "javascript", "js", "typescript", "ts" -> listOf("function","const","let","var","return","if","else","for","while","import","from","export","class","new","null","true","false","async","await")
        "sql" -> listOf("SELECT","FROM","WHERE","INSERT","UPDATE","DELETE","JOIN","LEFT","RIGHT","ON","GROUP","BY","ORDER","LIMIT","AND","OR","NULL")
        "json" -> listOf("true","false","null")
        "bash", "sh" -> listOf("if","then","else","fi","for","do","done","echo","export")
        else -> listOf("fun","class","return","if","else","for","while","import","const","let","var","true","false","null")
    }
    return buildAnnotatedString {
        val tokenRegex = Regex("\"(\\\\.|[^\"])*\"|'(\\\\.|[^'])*'|\\b\\d+(?:\\.\\d+)?\\b|\\b[A-Za-z_][A-Za-z0-9_]*\\b|[^A-Za-z0-9_]+")
        for (m in tokenRegex.findAll(code)) {
            val t = m.value
            val isKeyword = when ((lang ?: "").lowercase()) {
                "sql" -> keywords.any { it.equals(t, ignoreCase = true) }
                else -> keywords.any { it == t }
            }
            when {
                t.startsWith("\"") || t.startsWith("'") -> withStyle(SpanStyle(color = Color(0xFF0F766E))) { append(t) }
                t.firstOrNull()?.isDigit() == true -> withStyle(SpanStyle(color = Color(0xFFB45309))) { append(t) }
                isKeyword -> withStyle(SpanStyle(color = AlteraPalette.Primary, fontWeight = FontWeight.SemiBold)) { append(t) }
                else -> append(t)
            }
        }
    }
}

@Composable
private fun TableBlock(headers: List<String>, rows: List<List<String>>) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.dp, AlteraPalette.Border, RoundedCornerShape(10.dp)).horizontalScroll(rememberScrollState())) {
        Row(Modifier.background(AlteraPalette.IceBlue)) { headers.forEach { h -> Box(Modifier.width(140.dp).padding(10.dp)) { Text(h, style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary, fontWeight = FontWeight.SemiBold) } } }
        rows.forEach { row -> Row(Modifier.background(AlteraPalette.Surface).border(1.dp, AlteraPalette.Border)) { row.forEach { cell -> Box(Modifier.width(140.dp).padding(10.dp)) { InlineMarkdownText(cell) } } } }
    }
}

@Composable
private fun CalloutBlock(text: String, type: String?) {
    val (label, accent, bg) = when ((type ?: "").uppercase()) {
        "WARNING", "CAUTION" -> Triple("Perhatian", AlteraPalette.Warning, AlteraPalette.WarningBg)
        "IMPORTANT" -> Triple("Penting", AlteraPalette.Primary, AlteraPalette.IceBlue)
        "TIP" -> Triple("Tips", AlteraPalette.Success, AlteraPalette.SuccessBg)
        "DEFINITION" -> Triple("Definisi", AlteraPalette.Primary, AlteraPalette.IceBlue)
        "EXAMPLE" -> Triple("Contoh", AlteraPalette.PrimaryDark, AlteraPalette.SurfaceAlt)
        "SUMMARY", "KEY" -> Triple("Ringkasan", AlteraPalette.Primary, AlteraPalette.IceBlue)
        "NOTE" -> Triple("Catatan", AlteraPalette.Primary, AlteraPalette.IceBlue)
        else -> Triple("Catatan", AlteraPalette.Primary, AlteraPalette.IceBlue)
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg).border(1.dp, AlteraPalette.Border, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = accent)
        InlineMarkdownText(text)
    }
}

@Composable
fun MathBlock(expr: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, AlteraPalette.IceBlueBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Rumus", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary)
        Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
            MathExpression(expr = expr, display = true, color = AlteraPalette.TextPrimary)
        }
    }
}

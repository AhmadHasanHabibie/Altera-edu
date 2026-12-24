package altera.edu.app.core.ui.richtext

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import altera.edu.app.core.designsystem.AlteraPalette

private const val MAX_MATH_CHARS = 4000
private const val MAX_MATH_DEPTH = 32

// Lightweight Compose math renderer for common educational LaTeX.
// Supported: \frac, \sqrt[n]{}, ^, _, \times, \div, \cdot, \pm, \leq, \geq, \neq, \approx,
// \sum, \int, \infty, greek letters, \left..\right, \text, \sin/\cos/log/ln, basic operators.
@Composable
fun MathExpression(
    expr: String,
    modifier: Modifier = Modifier,
    display: Boolean = false,
    color: Color = AlteraPalette.TextPrimary,
) {
    val clean = remember(expr) { sanitizeMath(expr).take(MAX_MATH_CHARS) }
    val nodes = remember(clean) {
        runCatching { parseMath(clean) }.getOrElse { listOf(MNode.TextNode(clean)) }
    }
    val style = (if (display) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge).copy(
        fontFamily = FontFamily.Serif,
        color = color,
        fontWeight = FontWeight.Normal,
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (display) Arrangement.Center else Arrangement.Start,
    ) {
        RenderMathNodes(nodes, style = style, color = color)
    }
}

private fun sanitizeMath(expr: String): String {
    var s = expr.trim()
    if (s.startsWith("$$") && s.endsWith("$$") && s.length >= 4) s = s.removePrefix("$$").removeSuffix("$$").trim()
    if (s.startsWith("$") && s.endsWith("$") && s.length >= 2) s = s.removePrefix("$").removeSuffix("$").trim()
    return s
}

private sealed class MNode {
    data class TextNode(val text: String) : MNode()
    data class Symbol(val text: String) : MNode()
    data class Group(val children: List<MNode>) : MNode()
    data class Sup(val base: MNode, val exp: MNode) : MNode()
    data class Sub(val base: MNode, val sub: MNode) : MNode()
    data class SupSub(val base: MNode, val exp: MNode, val sub: MNode) : MNode()
    data class Frac(val num: List<MNode>, val den: List<MNode>) : MNode()
    data class Sqrt(val body: List<MNode>, val degree: List<MNode>? = null) : MNode()
    data class BigOp(val symbol: String, val sub: MNode?, val sup: MNode?) : MNode()
    data class Paren(val left: String, val right: String, val body: List<MNode>) : MNode()
    data class Space(val width: Dp) : MNode()
}

private class MathParser(val s: String) {
    var i = 0
    private var depth = 0
    fun peek(): Char? = s.getOrNull(i)
    fun hasMore(): Boolean = i < s.length
    fun consume(): Char = s[i++]

    fun parseNodes(stopAtRight: Boolean = false): List<MNode> {
        if (depth >= MAX_MATH_DEPTH) {
            i = s.length
            return listOf(MNode.TextNode("…"))
        }
        depth++
        try {
            val out = mutableListOf<MNode>()
            while (hasMore()) {
                if (stopAtRight && s.startsWith("\\right", i)) break
                val c = peek() ?: break
                if (c == '}') break
                val before = i
                val atom = parseAtom() ?: continue
                out += foldScripts(atom)
                if (i <= before) i++ // safety: guarantee forward progress
            }
            return out
        } finally {
            depth--
        }
    }

    private fun foldScripts(baseIn: MNode): MNode {
        var base = baseIn
        var sup: MNode? = null
        var sub: MNode? = null
        while (hasMore()) {
            when (peek()) {
                '^' -> { consume(); sup = parseArg() }
                '_' -> { consume(); sub = parseArg() }
                else -> break
            }
        }
        val combined = when {
            sup != null && sub != null -> MNode.SupSub(base, sup!!, sub!!)
            sup != null -> MNode.Sup(base, sup!!)
            sub != null -> MNode.Sub(base, sub!!)
            else -> base
        }
        return when (combined) {
            is MNode.Sup -> { val b = combined.base; if (b is MNode.BigOp) b.copy(sup = combined.exp) else combined }
            is MNode.Sub -> { val b = combined.base; if (b is MNode.BigOp) b.copy(sub = combined.sub) else combined }
            is MNode.SupSub -> { val b = combined.base; if (b is MNode.BigOp) b.copy(sup = combined.exp, sub = combined.sub) else combined }
            else -> combined
        }
    }

    fun parseAtom(): MNode? {
        val c = peek() ?: return null
        return when {
            c == ' ' || c == '\n' || c == '\t' || c == '\r' -> { consume(); MNode.Space(3.dp) }
            c == '{' -> { consume(); val inner = parseNodes(); if (peek() == '}') consume(); MNode.Group(inner) }
            c == '}' -> { consume(); null }
            c == '\\' -> parseCommand()
            c == '^' || c == '_' -> { consume(); parseAtom() } // stray script
            c.isDigit() || c == '.' || c == ',' -> parseNumber()
            c.isLetter() -> { consume(); MNode.TextNode(c.toString()) }
            c == '+' || c == '=' || c == ':' || c == '!' || c == '<' || c == '>' -> { consume(); MNode.Symbol(" $c ") }
            c == '-' -> { consume(); MNode.Symbol(" − ") }
            c == '/' -> { consume(); MNode.Symbol(" / ") }
            c == '(' || c == '[' || c == ')' || c == ']' || c == '|' -> { consume(); MNode.Symbol(c.toString()) }
            else -> { consume(); MNode.Symbol(c.toString()) }
        }
    }

    private fun parseNumber(): MNode {
        val start = i
        while (hasMore() && (peek()!!.isDigit() || peek() == '.' || peek() == ',')) consume()
        return MNode.TextNode(s.substring(start, i))
    }

    fun parseArg(): MNode {
        while (hasMore() && (peek() == ' ' || peek() == '\n' || peek() == '\t')) consume()
        if (!hasMore()) return MNode.Group(emptyList())
        return if (peek() == '{') {
            consume(); val inner = parseNodes(); if (peek() == '}') consume(); MNode.Group(inner)
        } else {
            val atom = parseAtom() ?: MNode.Group(emptyList())
            // single atom; do not consume scripts here
            atom
        }
    }

    private fun parseCommand(): MNode {
        consume() // \
        if (!hasMore()) return MNode.Symbol("\\")
        val c = peek()!!
        if (!c.isLetter()) {
            consume()
            return when (c) {
                ',', ' ' -> MNode.Space(4.dp)
                ';' -> MNode.Space(6.dp)
                '!' -> MNode.Space(0.dp)
                '(', ')', '[', ']', '{', '}' -> MNode.Symbol(c.toString())
                '|' -> MNode.Symbol("‖")
                '\\' -> MNode.Space(0.dp)
                '*' -> MNode.Symbol("×")
                else -> MNode.Symbol(c.toString())
            }
        }
        val start = i
        while (hasMore() && peek()!!.isLetter()) consume()
        val cmd = s.substring(start, i)
        return when (cmd) {
            "frac", "dfrac", "tfrac" -> MNode.Frac(asNodes(parseArg()), asNodes(parseArg()))
            "sqrt" -> {
                var degree: List<MNode>? = null
                while (hasMore() && peek() == ' ') consume()
                if (hasMore() && peek() == '[') { consume(); degree = parseNodes(); if (peek() == ']') consume() }
                MNode.Sqrt(asNodes(parseArg()), degree)
            }
            "left" -> parseLeftRight()
            "right" -> MNode.Symbol("") // stray
            "text", "mathrm", "operatorname", "textrm", "mathbf", "mathit" -> MNode.TextNode(flatten(asNodes(parseArg())))
            "times" -> MNode.Symbol(" × ")
            "cdot" -> MNode.Symbol(" · ")
            "div" -> MNode.Symbol(" ÷ ")
            "pm" -> MNode.Symbol(" ± ")
            "mp" -> MNode.Symbol(" ∓ ")
            "leq", "le" -> MNode.Symbol(" ≤ ")
            "geq", "ge" -> MNode.Symbol(" ≥ ")
            "neq", "ne" -> MNode.Symbol(" ≠ ")
            "approx" -> MNode.Symbol(" ≈ ")
            "equiv" -> MNode.Symbol(" ≡ ")
            "sim" -> MNode.Symbol(" ∼ ")
            "propto" -> MNode.Symbol(" ∝ ")
            "infty" -> MNode.Symbol("∞")
            "partial" -> MNode.Symbol("∂")
            "nabla" -> MNode.Symbol("∇")
            "sum" -> MNode.BigOp("∑", null, null)
            "prod" -> MNode.BigOp("∏", null, null)
            "int" -> MNode.BigOp("∫", null, null)
            "lim" -> MNode.TextNode("lim")
            "to", "rightarrow" -> MNode.Symbol(" → ")
            "leftarrow" -> MNode.Symbol(" ← ")
            "Rightarrow" -> MNode.Symbol(" ⇒ ")
            "Leftarrow" -> MNode.Symbol(" ⇐ ")
            "leftrightarrow" -> MNode.Symbol(" ↔ ")
            "in" -> MNode.Symbol(" ∈ ")
            "notin" -> MNode.Symbol(" ∉ ")
            "subset" -> MNode.Symbol(" ⊂ ")
            "subseteq" -> MNode.Symbol(" ⊆ ")
            "forall" -> MNode.Symbol("∀")
            "exists" -> MNode.Symbol("∃")
            "ldots", "dots" -> MNode.Symbol("…")
            "cdots" -> MNode.Symbol("⋯")
            "quad" -> MNode.Space(12.dp)
            "qquad" -> MNode.Space(24.dp)
            "alpha" -> MNode.Symbol("α")
            "beta" -> MNode.Symbol("β")
            "gamma" -> MNode.Symbol("γ")
            "delta" -> MNode.Symbol("δ")
            "Delta" -> MNode.Symbol("Δ")
            "epsilon", "varepsilon" -> MNode.Symbol("ε")
            "zeta" -> MNode.Symbol("ζ")
            "eta" -> MNode.Symbol("η")
            "theta" -> MNode.Symbol("θ")
            "Theta" -> MNode.Symbol("Θ")
            "iota" -> MNode.Symbol("ι")
            "kappa" -> MNode.Symbol("κ")
            "lambda" -> MNode.Symbol("λ")
            "Lambda" -> MNode.Symbol("Λ")
            "mu" -> MNode.Symbol("μ")
            "nu" -> MNode.Symbol("ν")
            "xi" -> MNode.Symbol("ξ")
            "pi" -> MNode.Symbol("π")
            "Pi" -> MNode.Symbol("Π")
            "rho" -> MNode.Symbol("ρ")
            "sigma" -> MNode.Symbol("σ")
            "Sigma" -> MNode.Symbol("Σ")
            "tau" -> MNode.Symbol("τ")
            "phi", "varphi" -> MNode.Symbol("φ")
            "Phi" -> MNode.Symbol("Φ")
            "chi" -> MNode.Symbol("χ")
            "psi" -> MNode.Symbol("ψ")
            "omega" -> MNode.Symbol("ω")
            "Omega" -> MNode.Symbol("Ω")
            "sin", "cos", "tan", "cot", "sec", "csc", "log", "ln", "exp", "min", "max", "lim", "gcd", "det", "mod" -> MNode.TextNode(cmd)
            "degree" -> MNode.Symbol("°")
            "%" -> MNode.Symbol("%")
            "langle" -> MNode.Symbol("⟨")
            "rangle" -> MNode.Symbol("⟩")
            else -> MNode.Symbol(cmd)
        }
    }

    private fun parseLeftRight(): MNode {
        val left = readDelim()
        val body = parseNodes(stopAtRight = true)
        val right = if (s.startsWith("\\right", i)) { i += 6; readDelim() } else ")"
        return MNode.Paren(left, right, body)
    }

    private fun readDelim(): String {
        while (hasMore() && peek() == ' ') consume()
        if (!hasMore()) return ""
        val c = peek()!!
        return if (c == '\\') {
            consume()
            val st = i; while (hasMore() && peek()!!.isLetter()) consume()
            when (val name = s.substring(st, i)) {
                "{" -> "{"; "}" -> "}"; "|" -> "‖"; "langle" -> "⟨"; "rangle" -> "⟩"; else -> name
            }
        } else { consume(); if (c == '.') "" else c.toString() }
    }

    private fun asNodes(node: MNode): List<MNode> = when (node) {
        is MNode.Group -> node.children
        else -> listOf(node)
    }

    private fun flatten(nodes: List<MNode>): String = buildString {
        for (n in nodes) when (n) {
            is MNode.TextNode -> append(n.text)
            is MNode.Symbol -> append(n.text.trim())
            is MNode.Group -> append(flatten(n.children))
            is MNode.Space -> append(' ')
            else -> {}
        }
    }
}

private fun parseMath(expr: String): List<MNode> {
    val p = MathParser(expr)
    val nodes = p.parseNodes()
    return nodes.ifEmpty { listOf(MNode.TextNode(expr)) }
}

@Composable
private fun RenderMathNodes(nodes: List<MNode>, style: TextStyle, color: Color) {
    nodes.forEach { RenderMathNode(it, style, color) }
}

@Composable
private fun RenderMathNode(node: MNode, style: TextStyle, color: Color) {
    when (node) {
        is MNode.TextNode -> Text(node.text, style = style, color = color)
        is MNode.Symbol -> Text(node.text, style = style, color = color)
        is MNode.Space -> Spacer(Modifier.width(node.width))
        is MNode.Group -> Row(verticalAlignment = Alignment.CenterVertically) { RenderMathNodes(node.children, style, color) }
        is MNode.Sup -> Row(verticalAlignment = Alignment.Top) {
            RenderMathNode(node.base, style, color)
            RenderMathNode(node.exp, style.copy(fontSize = (style.fontSize.value * 0.7f).sp, lineHeight = (style.lineHeight.value * 0.7f).sp), color)
        }
        is MNode.Sub -> Row(verticalAlignment = Alignment.Bottom) {
            RenderMathNode(node.base, style, color)
            RenderMathNode(node.sub, style.copy(fontSize = (style.fontSize.value * 0.7f).sp, lineHeight = (style.lineHeight.value * 0.7f).sp), color)
        }
        is MNode.SupSub -> Row(verticalAlignment = Alignment.CenterVertically) {
            RenderMathNode(node.base, style, color)
            Column(verticalArrangement = Arrangement.Center) {
                RenderMathNode(node.exp, style.copy(fontSize = (style.fontSize.value * 0.65f).sp, lineHeight = (style.lineHeight.value * 0.65f).sp), color)
                Spacer(Modifier.height(1.dp))
                RenderMathNode(node.sub, style.copy(fontSize = (style.fontSize.value * 0.65f).sp, lineHeight = (style.lineHeight.value * 0.65f).sp), color)
            }
        }
        is MNode.Frac -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)) { RenderMathNodes(node.num, style, color) }
            FractionBar(color)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)) { RenderMathNodes(node.den, style, color) }
        }
        is MNode.Sqrt -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 2.dp)) {
            val deg = node.degree
            if (deg != null) {
                Column { RenderMathNodes(deg, style.copy(fontSize = (style.fontSize.value * 0.6f).sp), color); Spacer(Modifier.height(6.dp)) }
            }
            Text("√", style = style.copy(fontSize = (style.fontSize.value * 1.2f).sp), color = color)
            Column {
                FractionBar(color)
                Row(Modifier.padding(start = 2.dp, end = 2.dp, top = 1.dp)) { RenderMathNodes(node.body, style, color) }
            }
        }
        is MNode.BigOp -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 2.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (node.sup != null) RenderMathNode(node.sup, style.copy(fontSize = (style.fontSize.value * 0.65f).sp), color)
                Text(node.symbol, style = style.copy(fontSize = (style.fontSize.value * 1.35f).sp), color = color)
                if (node.sub != null) RenderMathNode(node.sub, style.copy(fontSize = (style.fontSize.value * 0.65f).sp), color)
            }
            Spacer(Modifier.width(2.dp))
        }
        is MNode.Paren -> Row(verticalAlignment = Alignment.CenterVertically) {
            if (node.left.isNotEmpty()) Text(node.left, style = style.copy(fontSize = (style.fontSize.value * 1.15f).sp), color = color)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 2.dp)) { RenderMathNodes(node.body, style, color) }
            if (node.right.isNotEmpty()) Text(node.right, style = style.copy(fontSize = (style.fontSize.value * 1.15f).sp), color = color)
        }
    }
}

@Composable
private fun FractionBar(color: Color) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .padding(vertical = 1.dp)
            .height(1.dp)
            .widthIn(min = 14.dp)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawLine(color, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 2f)
        }
    }
}

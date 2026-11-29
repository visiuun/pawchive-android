package pw.pawchive.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import pw.pawchive.app.data.BASE_URL

/**
 * Renders post HTML content as native Compose text with clickable links and inline images.
 * Block-level images become AsyncImage composables; everything else becomes annotated text.
 */
@Composable
fun HtmlContent(
    html: String,
    modifier: Modifier = Modifier,
    onLink: (String) -> Unit,
    onImage: ((String) -> Unit)? = null,
) {
    val blocks = remember(html) { splitBlocks(html) }
    val linkColor = MaterialTheme.colorScheme.primary
    Column(modifier) {
        blocks.forEach { b ->
            when (b) {
                is HBlock.Image -> AsyncImage(
                    model = b.src,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).then(
                        if (onImage != null) Modifier.clickableRipple { onImage(b.src) } else Modifier,
                    ),
                )
                is HBlock.Para -> {
                    val annotated = remember(b.element, linkColor) {
                        buildAnnotatedString {
                            appendNode(b.element, linkColor, onLink)
                        }
                    }
                    if (annotated.isNotBlank()) {
                        Text(annotated, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        }
    }
}

private sealed class HBlock {
    data class Image(val src: String) : HBlock()
    data class Para(val element: Element) : HBlock()
}

private fun absolutize(src: String): String = when {
    src.startsWith("//") -> "https:$src"
    src.startsWith("/") -> BASE_URL + src
    else -> src
}

/**
 * Splits HTML into text paragraphs and images, preserving document order. Text that shares a
 * container with an image (e.g. `<p>Hi <img> there</p>`) is kept; images wrapped in a link with no
 * text of its own (`<a href=full><img src=thumb></a>`) are shown instead of being dropped.
 */
private fun splitBlocks(html: String): List<HBlock> {
    val body = Jsoup.parseBodyFragment(html).body()
    val out = mutableListOf<HBlock>()
    var buf = Element("div")
    fun flush() {
        if (buf.childNodeSize() > 0) { out += HBlock.Para(buf); buf = Element("div") }
    }
    fun walk(el: Element) {
        for (node in el.childNodes().toList()) {
            val e = node as? Element
            when {
                e != null && e.tagName() == "img" -> {
                    flush()
                    val src = e.attr("src").ifBlank { e.attr("data-src") }
                    if (src.isNotBlank()) out += HBlock.Image(absolutize(src))
                }
                e != null && e.select("img").isNotEmpty() && (e.tagName() != "a" || e.text().isBlank()) -> {
                    flush(); walk(e); flush()
                }
                else -> buf.appendChild(node.clone())
            }
        }
    }
    walk(body)
    flush()
    return out
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.appendNode(
    node: Node,
    linkColor: androidx.compose.ui.graphics.Color,
    onLink: (String) -> Unit,
) {
    when (node) {
        is TextNode -> append(node.text().replace(Regex("\\s+"), " "))
        is Element -> when (node.tagName()) {
            "br" -> append("\n")
            "p", "div", "li", "h1", "h2", "h3", "h4", "h5", "h6", "blockquote", "ul", "ol", "pre" -> {
                val heading = node.tagName().startsWith("h")
                if (node.tagName() == "li") append("• ")
                if (heading) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { node.childNodes().forEach { appendNode(it, linkColor, onLink) } }
                else node.childNodes().forEach { appendNode(it, linkColor, onLink) }
                if (length > 0 && !endsWith("\n")) append("\n")
            }
            "b", "strong" -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { node.childNodes().forEach { appendNode(it, linkColor, onLink) } }
            "i", "em" -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { node.childNodes().forEach { appendNode(it, linkColor, onLink) } }
            "u" -> withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { node.childNodes().forEach { appendNode(it, linkColor, onLink) } }
            "s", "del", "strike" -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { node.childNodes().forEach { appendNode(it, linkColor, onLink) } }
            "code" -> withStyle(SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)) { node.childNodes().forEach { appendNode(it, linkColor, onLink) } }
            "a" -> {
                val href = absolutize(node.attr("href"))
                if (href.isBlank()) node.childNodes().forEach { appendNode(it, linkColor, onLink) }
                else withLink(
                    LinkAnnotation.Clickable(
                        href,
                        TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                    ) { onLink(href) },
                ) {
                    if (node.childNodes().isEmpty()) append(href) else node.childNodes().forEach { appendNode(it, linkColor, onLink) }
                }
            }
            "img" -> {}
            "script", "style" -> {}
            else -> node.childNodes().forEach { appendNode(it, linkColor, onLink) }
        }
    }
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.endsWith(s: String): Boolean =
    toAnnotatedString().text.endsWith(s)

fun htmlToPlain(html: String?): String = if (html.isNullOrBlank()) "" else Jsoup.parse(html).text()

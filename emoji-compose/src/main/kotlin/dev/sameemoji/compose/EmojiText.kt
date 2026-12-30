package dev.sameemoji.compose

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.sp
import dev.sameemoji.core.EmojiParser
import dev.sameemoji.core.EmojiSegment

/**
 * Source of emoji images. Implementations resolve an asset [key]
 * (e.g. "1f44d_1f3fd") to a composable, or return null to fall back
 * to the system font rendering of the raw emoji text.
 */
fun interface EmojiImageProvider {
    @Composable
    fun EmojiImage(key: String, contentDescription: String?)
}

/** Provider that always falls back to the system font. Useful for previews/tests. */
val SystemFontEmojiProvider = EmojiImageProvider { _, _ -> }

/**
 * Text with consistent, pack-rendered emoji inline.
 *
 * Behaves like Material3 [Text]; emoji sequences are replaced by images from
 * [provider] sized to the font, aligned to the text baseline. Emoji the pack
 * cannot render fall back to the system font, never to tofu.
 */
@Composable
fun EmojiText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    provider: EmojiImageProvider = SystemFontEmojiProvider,
) {
    val segments = remember(text) { EmojiParser.parse(text) }
    val fontSize = if (style.fontSize.isSp) style.fontSize else 16.sp

    val annotated = remember(segments) {
        buildAnnotatedString {
            for (segment in segments) {
                when (segment) {
                    is EmojiSegment.Text -> append(segment.text)
                    is EmojiSegment.Emoji -> appendInlineContent(segment.key, segment.text)
                }
            }
        }
    }
    val inlineContent = remember(segments, provider, fontSize) {
        segments.filterIsInstance<EmojiSegment.Emoji>()
            .distinctBy { it.key }
            .associate { emoji ->
                emoji.key to InlineTextContent(
                    Placeholder(
                        width = fontSize,
                        height = fontSize,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                    )
                ) {
                    provider.EmojiImage(emoji.key, emoji.text)
                }
            }
    }

    Text(text = annotated, modifier = modifier, style = style, inlineContent = inlineContent)
}

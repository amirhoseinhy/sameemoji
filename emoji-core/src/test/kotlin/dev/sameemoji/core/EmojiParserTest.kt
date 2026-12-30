package dev.sameemoji.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmojiParserTest {

    private fun emojis(input: String): List<String> =
        EmojiParser.parse(input).filterIsInstance<EmojiSegment.Emoji>().map { it.text }

    @Test fun plainTextStaysText() {
        val segments = EmojiParser.parse("سلام دنیا hello")
        assertEquals(1, segments.size)
        assertTrue(segments.single() is EmojiSegment.Text)
    }

    @Test fun simpleEmojiInsidePersianText() {
        assertEquals(listOf("😀"), emojis("سلام 😀 خوبی؟"))
    }

    @Test fun zwjFamilyIsOneEmoji() {
        assertEquals(listOf("👨‍👩‍👧"), emojis("خانواده 👨‍👩‍👧 ما"))
    }

    @Test fun skinToneStaysAttached() {
        assertEquals(listOf("👍🏽"), emojis("آفرین 👍🏽"))
    }

    @Test fun flagIsPairOfRegionalIndicators() {
        assertEquals(listOf("🇮🇷"), emojis("ایران 🇮🇷"))
    }

    @Test fun loneRegionalIndicatorIsText() {
        assertEquals(emptyList(), emojis("🇮"))
    }

    @Test fun heartWithVariationSelector() {
        assertEquals(listOf("❤️"), emojis("دوستت دارم ❤️"))
    }

    @Test fun keycapSequence() {
        assertEquals(listOf("1️⃣"), emojis("شماره 1️⃣"))
    }

    @Test fun plainDigitIsNotEmoji() {
        assertEquals(emptyList(), emojis("سال 1405"))
    }

    @Test fun copyrightNeedsVs16() {
        assertEquals(emptyList(), emojis("© 2026"))
        assertEquals(listOf("©️"), emojis("©️"))
    }

    @Test fun subdivisionFlagTagSequence() {
        assertEquals(listOf("🏴󠁧󠁢󠁥󠁮󠁧󠁿"), emojis("🏴󠁧󠁢󠁥󠁮󠁧󠁿"))
    }

    @Test fun multipleEmojisKeepOrderAndIndices() {
        val input = "a😀b👍🏽c"
        val segments = EmojiParser.parse(input)
        assertEquals(input, segments.joinToString("") { it.text })
        assertEquals(listOf("😀", "👍🏽"), emojis(input))
    }

    @Test fun assetKeyIsStable() {
        val emoji = EmojiParser.parse("👍🏽").single() as EmojiSegment.Emoji
        assertEquals("1f44d_1f3fd", emoji.key)
    }

    @Test fun emptyAndBrokenInput() {
        assertEquals(emptyList(), EmojiParser.parse(""))
        // Lone ZWJ and lone modifier must not crash or swallow text.
        assertEquals("a‍b", EmojiParser.parse("a‍b").joinToString("") { it.text })
    }
}

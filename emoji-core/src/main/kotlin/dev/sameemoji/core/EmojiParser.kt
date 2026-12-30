package dev.sameemoji.core

/**
 * A piece of parsed text: either plain [Text] or a single [Emoji] sequence.
 *
 * [start] and [end] are UTF-16 indices into the original string (end exclusive),
 * so callers can map segments back to the source text.
 */
sealed interface EmojiSegment {
    val start: Int
    val end: Int
    val text: String

    data class Text(
        override val start: Int,
        override val end: Int,
        override val text: String,
    ) : EmojiSegment

    data class Emoji(
        override val start: Int,
        override val end: Int,
        override val text: String,
        /** Code points of the sequence, e.g. [0x1F468, 0x200D, 0x1F469] for a ZWJ family. */
        val codePoints: List<Int>,
    ) : EmojiSegment {
        /** Stable asset key, e.g. "1f468_200d_1f469". Used to look up the image in a pack. */
        val key: String = codePoints.joinToString("_") { it.toString(16) }
    }
}

/**
 * Splits a string into plain-text and emoji segments.
 *
 * Handles the sequences that break naive parsers:
 * - ZWJ sequences: 👨‍👩‍👧 (person + ZWJ + person + ...)
 * - Skin-tone modifiers: 👍🏽
 * - Regional-indicator flags: 🇮🇷 (pairs only; a lone indicator stays text)
 * - Variation selector: ❤️ (U+2764 U+FE0F) and text-presentation default ❤
 * - Keycaps: 1️⃣ (#, *, 0-9 + U+FE0F + U+20E3)
 * - Tag sequences (subdivision flags): 🏴󠁧󠁢󠁥󠁮󠁧󠁿
 *
 * Pure Kotlin, no Android dependency: fully unit-testable on the JVM.
 */
object EmojiParser {

    private const val ZWJ = 0x200D
    private const val VS16 = 0xFE0F
    private const val VS15 = 0xFE0E
    private const val KEYCAP = 0x20E3
    private const val CANCEL_TAG = 0xE007F

    fun parse(input: String): List<EmojiSegment> {
        if (input.isEmpty()) return emptyList()
        val segments = mutableListOf<EmojiSegment>()
        var textStart = 0
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val emojiEnd = matchEmoji(input, i, cp)
            if (emojiEnd > i) {
                if (textStart < i) {
                    segments += EmojiSegment.Text(textStart, i, input.substring(textStart, i))
                }
                val text = input.substring(i, emojiEnd)
                segments += EmojiSegment.Emoji(i, emojiEnd, text, text.codePointsList())
                i = emojiEnd
                textStart = i
            } else {
                i += Character.charCount(cp)
            }
        }
        if (textStart < input.length) {
            segments += EmojiSegment.Text(textStart, input.length, input.substring(textStart))
        }
        return segments
    }

    /** Returns the end index (exclusive) of the emoji starting at [start], or [start] if none. */
    private fun matchEmoji(input: String, start: Int, firstCp: Int): Int {
        // Keycap: [#*0-9] FE0F? 20E3
        if (firstCp == '#'.code || firstCp == '*'.code || firstCp in '0'.code..'9'.code) {
            var j = start + 1
            if (j < input.length && input.codePointAt(j) == VS16) j++
            return if (j < input.length && input.codePointAt(j) == KEYCAP) j + 1 else start
        }
        // Flag: exactly two regional indicators.
        if (firstCp in 0x1F1E6..0x1F1FF) {
            val next = start + Character.charCount(firstCp)
            if (next < input.length && input.codePointAt(next) in 0x1F1E6..0x1F1FF) {
                return next + Character.charCount(input.codePointAt(next))
            }
            return start
        }
        if (!isEmojiBase(firstCp)) return start

        // Text-presentation symbols (© ® ™) are only emoji when VS16 follows.
        if (firstCp in TEXT_PRESENTATION_ONLY) {
            val next = start + Character.charCount(firstCp)
            if (next >= input.length || input.codePointAt(next) != VS16) return start
        }

        var end = start + Character.charCount(firstCp)
        end = consumeModifiers(input, end)

        // ZWJ chain: (ZWJ + base + modifiers)*
        while (end < input.length && input.codePointAt(end) == ZWJ) {
            val afterZwj = end + 1
            if (afterZwj >= input.length) break
            val nextCp = input.codePointAt(afterZwj)
            if (!isEmojiBase(nextCp) && nextCp !in 0x1F1E6..0x1F1FF) break
            end = consumeModifiers(input, afterZwj + Character.charCount(nextCp))
        }
        return end
    }

    /** Consumes VS16/VS15, skin tones and tag sequences after a base. */
    private fun consumeModifiers(input: String, from: Int): Int {
        var end = from
        while (end < input.length) {
            val cp = input.codePointAt(end)
            when {
                cp == VS16 || cp == VS15 -> end++
                cp in 0x1F3FB..0x1F3FF -> end += Character.charCount(cp) // skin tone
                cp in 0xE0020..0xE007E -> end += Character.charCount(cp) // tag chars
                cp == CANCEL_TAG -> {
                    end += Character.charCount(cp)
                    return end
                }
                else -> return end
            }
        }
        return end
    }

    /**
     * Whether [cp] can start an emoji sequence. Covers the main pictographic
     * blocks plus the common dingbats/symbols that have emoji presentation.
     * Deliberately conservative: plain text symbols (©, ™, arrows) only count
     * when followed by VS16, handled by [matchEmoji] via this check + modifier.
     */
    internal fun isEmojiBase(cp: Int): Boolean = when (cp) {
        in 0x1F000..0x1FAFF -> true          // pictographs, emoticons, transport, supplemental
        in 0x2600..0x27BF -> true            // misc symbols + dingbats (☀ ❤ ✈ ...)
        in 0x2300..0x23FF -> cp in WATCH_AND_TIME // ⌚ ⏰ ⏳ ...
        0x203C, 0x2049, 0x2122, 0x2139 -> true
        in 0x2194..0x2199, 0x21A9, 0x21AA -> true
        0x2934, 0x2935 -> true
        in 0x25AA..0x25FE -> cp in SQUARES
        0x00A9, 0x00AE -> true               // © ® (emoji only with VS16 in practice)
        0x3030, 0x303D, 0x3297, 0x3299 -> true
        else -> false
    }

    private val WATCH_AND_TIME = setOf(
        0x231A, 0x231B, 0x2328, 0x23CF, 0x23E9, 0x23EA, 0x23EB, 0x23EC,
        0x23ED, 0x23EE, 0x23F0, 0x23F1, 0x23F2, 0x23F3, 0x23F8, 0x23F9,
        0x23FA, 0x23FB, 0x23FC, 0x23FD, 0x23FE,
    )

    private val TEXT_PRESENTATION_ONLY = setOf(0x00A9, 0x00AE, 0x2122)

    private val SQUARES = setOf(0x25AA, 0x25AB, 0x25B6, 0x25C0, 0x25FB, 0x25FC, 0x25FD, 0x25FE)

    private fun String.codePointsList(): List<Int> {
        val result = ArrayList<Int>(length)
        var i = 0
        while (i < length) {
            val cp = codePointAt(i)
            result += cp
            i += Character.charCount(cp)
        }
        return result
    }
}

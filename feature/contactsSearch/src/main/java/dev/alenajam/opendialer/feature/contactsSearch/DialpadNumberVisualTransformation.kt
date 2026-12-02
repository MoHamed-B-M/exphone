package dev.alenajam.opendialer.feature.contactsSearch

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Shows a dialpad query with region-aware spacing while keeping the raw digits as the text field
 * value. Formatting is only applied when it merely inserts separators, so typing, backspace,
 * selection and cursor movement keep operating on the original input.
 */
internal class DialpadNumberVisualTransformation(
    original: String,
    formatted: String,
) : VisualTransformation {
    private val display: String
    private val offsetMapping: OffsetMapping

    init {
        if (formatted != original && isInsertionOnlyFormatting(original, formatted)) {
            display = formatted
            offsetMapping = DialpadOffsetMapping(original, formatted)
        } else {
            display = original
            offsetMapping = OffsetMapping.Identity
        }
    }

    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(AnnotatedString(display), offsetMapping)

    private fun isInsertionOnlyFormatting(original: String, formatted: String): Boolean {
        var originalIndex = 0
        for (character in formatted) {
            if (originalIndex < original.length && character == original[originalIndex]) {
                originalIndex++
            } else if (character.isDigit() || character == '+') {
                // The formatted value added a character that has no raw counterpart.
                return false
            }
        }
        return originalIndex == original.length
    }

    private class DialpadOffsetMapping(
        original: String,
        formatted: String,
    ) : OffsetMapping {
        private val displayLength = formatted.length
        private val rawPositions = IntArray(original.length)

        init {
            var rawIndex = 0
            for (displayIndex in formatted.indices) {
                if (rawIndex < original.length && formatted[displayIndex] == original[rawIndex]) {
                    rawPositions[rawIndex] = displayIndex
                    rawIndex++
                }
            }
        }

        override fun originalToTransformed(offset: Int): Int = when {
            offset <= 0 -> 0
            offset >= rawPositions.size -> displayLength
            else -> rawPositions[offset]
        }

        override fun transformedToOriginal(offset: Int): Int {
            if (offset <= 0) return 0
            var rawIndex = 0
            while (rawIndex < rawPositions.size && rawPositions[rawIndex] < offset) {
                rawIndex++
            }
            return rawIndex
        }
    }
}

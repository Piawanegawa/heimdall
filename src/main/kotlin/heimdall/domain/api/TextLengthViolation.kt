package heimdall.domain.api

/**
 * A text submission whose Unicode codepoint count exceeds its configured maximum.
 *
 * @property maximumCodePoints the largest accepted codepoint count
 * @property actualCodePoints the submitted text's codepoint count
 */
data class TextLengthViolation(
    val maximumCodePoints: Int,
    val actualCodePoints: Int,
) : Violation

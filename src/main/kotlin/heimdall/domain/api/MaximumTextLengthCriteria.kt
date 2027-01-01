package heimdall.domain.api

/**
 * The inclusive maximum number of Unicode code points accepted in a text submission.
 *
 * @property maximumCodePoints the largest accepted codepoint count
 */
data class MaximumTextLengthCriteria(
    val maximumCodePoints: Int,
) : AcceptanceCriteria {
    init {
        require(maximumCodePoints >= 0) { "Maximum codepoint length must not be negative." }
    }
}

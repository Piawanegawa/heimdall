package heimdall.domain.rules

import heimdall.domain.api.MaximumTextLengthCriteria
import heimdall.domain.api.Rule
import heimdall.domain.api.Submission
import heimdall.domain.api.TextLengthViolation
import heimdall.domain.api.ValidationResult

/**
 * Accepts text submissions whose Unicode codepoint count is at most the configured maximum.
 *
 * @param maximumCodePoints the largest accepted codepoint count
 */
class MaximumTextLengthRule(
    maximumCodePoints: Int,
) : Rule<String> {
    override val acceptanceCriteria = MaximumTextLengthCriteria(maximumCodePoints)

    /**
     * Validates the submission's Unicode codepoint count against the configured maximum.
     *
     * @param submission the text work result to validate
     * @return accepted when the count is within the maximum, or a violation otherwise
     */
    override fun validate(submission: Submission<String>): ValidationResult {
        val actualCodePoints = submission.content.codePointCount(0, submission.content.length)
        return if (actualCodePoints <= acceptanceCriteria.maximumCodePoints) {
            ValidationResult.Accepted
        } else {
            ValidationResult.Rejected(
                TextLengthViolation(
                    maximumCodePoints = acceptanceCriteria.maximumCodePoints,
                    actualCodePoints = actualCodePoints,
                ),
            )
        }
    }
}

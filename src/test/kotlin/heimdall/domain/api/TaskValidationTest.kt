package heimdall.domain.api

import heimdall.domain.rules.MaximumTextLengthRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Verifies task validation through the public domain contract.
 */
class TaskValidationTest {
    /**
     * Checks that a text at the codepoint limit passes and reports the same acceptance criterion.
     */
    @Test
    fun `task accepts text at maximum codepoint length and exposes that criterion`() {
        val task = Task("Write a short response", MaximumTextLengthRule(3))

        assertEquals(MaximumTextLengthCriteria(3), task.acceptanceCriteria)
        assertEquals(ValidationResult.Accepted, task.validate(Submission("A😀B")))
    }

    /**
     * Checks that an over-limit submission reports the configured and actual codepoint counts.
     */
    @Test
    fun `task rejects text above maximum codepoint length with structured counts`() {
        val task = Task("Write a short response", MaximumTextLengthRule(3))

        assertEquals(
            ValidationResult.Rejected(TextLengthViolation(maximumCodePoints = 3, actualCodePoints = 4)),
            task.validate(Submission("A😀BC")),
        )
    }

    /**
     * Checks that zero accepts an empty submission and rejects a non-empty submission.
     */
    @Test
    fun `zero maximum codepoint length accepts only empty text`() {
        val task = Task("Return no text", MaximumTextLengthRule(0))

        assertEquals(ValidationResult.Accepted, task.validate(Submission("")))
        assertEquals(
            ValidationResult.Rejected(TextLengthViolation(maximumCodePoints = 0, actualCodePoints = 1)),
            task.validate(Submission("x")),
        )
    }

    /**
     * Checks that an invalid negative maximum cannot produce a rule.
     */
    @Test
    fun `negative maximum codepoint length is rejected during rule construction`() {
        assertFailsWith<IllegalArgumentException> { MaximumTextLengthRule(-1) }
    }

    /**
     * Checks that repeated validation produces the same result without changing the task.
     */
    @Test
    fun `repeated validation returns the same result`() {
        val task = Task("Write a short response", MaximumTextLengthRule(3))
        val submission = Submission("long")
        val expected = ValidationResult.Rejected(TextLengthViolation(maximumCodePoints = 3, actualCodePoints = 4))

        assertEquals(expected, task.validate(submission))
        assertEquals(expected, task.validate(submission))
    }

    /**
     * Checks that composed and decomposed text is counted as supplied without normalization.
     */
    @Test
    fun `text is counted as supplied without unicode normalization`() {
        val task = Task("Write a short response", MaximumTextLengthRule(1))

        assertEquals(ValidationResult.Accepted, task.validate(Submission("é")))
        assertEquals(
            ValidationResult.Rejected(TextLengthViolation(maximumCodePoints = 1, actualCodePoints = 2)),
            task.validate(Submission("e\u0301")),
        )
    }
}

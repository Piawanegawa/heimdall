package heimdall.application

import heimdall.domain.api.MaximumTextLengthCriteria
import heimdall.domain.api.Submission
import heimdall.domain.api.Task
import heimdall.domain.api.TextLengthViolation
import heimdall.domain.api.ValidationResult
import heimdall.domain.rules.MaximumTextLengthRule
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Verifies the assigned task through the public application interaction contract.
 */
class TaskInteractionTest {
    /**
     * Checks that an agent can retrieve the assigned instruction and criteria and submit work.
     */
    @Test
    fun `task interaction exposes assigned task and validates submitted text`() {
        val interaction: TaskInteraction<String> =
            AssignedTaskInteraction(
                Task("Write a short response", MaximumTextLengthRule(5)),
            )

        val task = interaction.getTask()

        assertEquals("Write a short response", task.instruction)
        assertEquals(MaximumTextLengthCriteria(5), task.acceptanceCriteria)
        assertEquals(ValidationResult.Accepted, interaction.submit(Submission("hello")))
    }

    /**
     * Checks that a rejection does not change the task or prevent a corrected submission.
     */
    @Test
    fun `corrected submission is independently validated against the same task`() {
        val interaction: TaskInteraction<String> =
            AssignedTaskInteraction(
                Task("Write a short response", MaximumTextLengthRule(2)),
            )

        assertEquals(
            ValidationResult.Rejected(TextLengthViolation(maximumCodePoints = 2, actualCodePoints = 4)),
            interaction.submit(Submission("long")),
        )
        assertEquals(ValidationResult.Accepted, interaction.submit(Submission("ok")))
        assertEquals("Write a short response", interaction.getTask().instruction)
    }
}

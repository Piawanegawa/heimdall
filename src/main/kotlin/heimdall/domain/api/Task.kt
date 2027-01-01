package heimdall.domain.api

/**
 * An immutable assignment that binds an instruction to one validation rule.
 *
 * @param T the work-result type accepted by the task
 * @property instruction the work requested from an agent
 * @param rule the rule Heimdall applies to each submission
 */
class Task<T>(
    val instruction: String,
    private val rule: Rule<T>,
) {
    /**
     * The typed criteria captured from the bound rule when this task is created.
     */
    val acceptanceCriteria: AcceptanceCriteria = rule.acceptanceCriteria

    /**
     * Validates one submission using the rule bound to this task.
     *
     * @param submission the work result to validate
     * @return the rule's validation result
     */
    fun validate(submission: Submission<T>): ValidationResult = rule.validate(submission)
}

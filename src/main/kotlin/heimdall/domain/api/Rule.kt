package heimdall.domain.api

/**
 * A typed validation rule bound to a [Task]. Implementations provide immutable criteria from the same
 * authoritative data used for validation, and validate deterministically without side effects.
 *
 * @param T the work-result type accepted by this rule
 */
interface Rule<T> {
    /**
     * The criteria communicated for this rule.
     */
    val acceptanceCriteria: AcceptanceCriteria

    /**
     * Validates a submission without changing rule or task state.
     *
     * @param submission the typed work result to validate
     * @return the result of applying this rule
     */
    fun validate(submission: Submission<T>): ValidationResult
}

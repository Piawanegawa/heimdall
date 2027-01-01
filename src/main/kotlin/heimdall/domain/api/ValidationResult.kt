package heimdall.domain.api

/**
 * The outcome of applying a rule to a submission.
 */
sealed interface ValidationResult {
    /**
     * A submission that satisfies its rule.
     */
    data object Accepted : ValidationResult

    /**
     * A submission that failed its rule.
     *
     * @property violation the structured reason for rejection
     */
    data class Rejected(
        val violation: Violation,
    ) : ValidationResult
}

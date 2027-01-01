package heimdall.domain.api

/**
 * A typed work result offered for validation by a [Task].
 *
 * @param T the work-result type
 * @property content the submitted work result
 */
data class Submission<T>(
    val content: T,
)

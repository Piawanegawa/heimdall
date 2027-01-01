package heimdall.application

import heimdall.domain.api.Submission
import heimdall.domain.api.Task
import heimdall.domain.api.ValidationResult

/**
 * Protocol-independent interaction with one task assigned to a Heimdall runtime.
 *
 * @param T the work-result type accepted by the assigned task
 */
interface TaskInteraction<T> {
    /**
     * Retrieves the task assigned to this interaction.
     *
     * @return the host-provided task
     */
    fun getTask(): Task<T>

    /**
     * Validates one submission against the assigned task.
     *
     * @param submission the typed work result
     * @return the task's validation result
     */
    fun submit(submission: Submission<T>): ValidationResult
}

package heimdall.application

import heimdall.domain.api.Submission
import heimdall.domain.api.Task
import heimdall.domain.api.ValidationResult

/**
 * Applies every submission to one immutable task for the lifetime of this interaction.
 *
 * @param T the work-result type accepted by the task
 * @param task the host-provided task bound to this interaction
 */
class AssignedTaskInteraction<T>(
    private val task: Task<T>,
) : TaskInteraction<T> {
    /**
     * Returns the task assigned to this interaction.
     *
     * @return the host-assigned task
     */
    override fun getTask(): Task<T> = task

    /**
     * Validates the submission against the assigned task.
     *
     * @param submission the work result to validate
     * @return the validation result produced by the task rule
     */
    override fun submit(submission: Submission<T>): ValidationResult = task.validate(submission)
}

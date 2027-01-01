package heimdall.adapter

import heimdall.application.TaskInteraction
import heimdall.domain.api.AcceptanceCriteria
import heimdall.domain.api.MaximumTextLengthCriteria
import heimdall.domain.api.Submission
import heimdall.domain.api.TextLengthViolation
import heimdall.domain.api.ValidationResult
import heimdall.domain.api.Violation
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.StdioServerTransport
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.coroutines.runBlocking
import kotlinx.io.asSink
import kotlinx.io.asSource
import kotlinx.io.buffered
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.concurrent.CountDownLatch

/**
 * Adapts task interaction to MCP tools over the process STDIO transport.
 */
object HeimdallMcpServer {
    /**
     * Starts the MCP server and keeps it alive until STDIO closes.
     *
     * @param taskInteraction the protocol-independent task interaction to expose
     */
    @JvmStatic
    fun serve(taskInteraction: TaskInteraction<String>) {
        val server = createServer(taskInteraction)
        val transport = createStdioTransport()
        val closed = CountDownLatch(1)
        transport.onClose {
            closed.countDown()
        }
        runBlocking { server.createSession(transport) }
        closed.await()
    }

    /**
     * Creates the MCP server and registers the task interaction tools and ping.
     *
     * @param taskInteraction the protocol-independent task interaction to expose
     * @return the configured MCP server
     */
    fun createServer(taskInteraction: TaskInteraction<String>): Server {
        val server =
            Server(
                serverInfo =
                    Implementation(
                        name = "heimdall",
                        version = System.getProperty("heimdall.version"),
                    ),
                options =
                    ServerOptions(
                        capabilities =
                            ServerCapabilities(
                                tools = ServerCapabilities.Tools(),
                            ),
                    ),
            )
        server.addTool(McpToolDefinitions.getTask()) { request -> getTask(taskInteraction, request) }
        server.addTool(McpToolDefinitions.submit()) { request -> submit(taskInteraction, request) }
        server.addTool(McpToolDefinitions.ping()) { pingResult() }
        return server
    }

    /**
     * Creates the standard input and standard output transport for the process.
     *
     * @return the STDIO transport connected to the process streams
     */
    fun createStdioTransport(): StdioServerTransport =
        StdioServerTransport(
            input = System.`in`.asSource().buffered(),
            output = System.out.asSink().buffered(),
        )

    /**
     * Retrieves the assigned task without accepting administrative arguments.
     *
     * @param taskInteraction the bound task interaction
     * @param request the MCP tool request
     * @return structured task details, or an MCP tool input error
     */
    private fun getTask(
        taskInteraction: TaskInteraction<String>,
        request: CallToolRequest,
    ): CallToolResult =
        if (!request.arguments.isNullOrEmpty()) {
            toolError("get_task does not accept arguments.")
        } else {
            val task = taskInteraction.getTask()
            val criteria = task.acceptanceCriteria.toMcpValuePresentation()
            if (criteria == null) {
                unsupportedCriteriaError()
            } else {
                CallToolResult(
                    content =
                        listOf(
                            TextContent("Task: ${task.instruction}\nAcceptance criteria: ${criteria.readable}"),
                        ),
                    structuredContent =
                        buildJsonObject {
                            put("instruction", task.instruction)
                            put("acceptanceCriteria", criteria.structured)
                        },
                )
            }
        }

    /**
     * Validates exactly one text argument against the bound task.
     *
     * @param taskInteraction the bound task interaction
     * @param request the MCP tool request
     * @return the structured validation result, or an MCP tool input error
     */
    private fun submit(
        taskInteraction: TaskInteraction<String>,
        request: CallToolRequest,
    ): CallToolResult {
        val arguments = request.arguments
        val text = arguments?.get("text") as? JsonPrimitive
        return if (arguments?.keys == setOf("text") && text?.isString == true) {
            taskInteraction.submit(Submission(text.content)).toToolResult()
        } else {
            toolError("submit requires exactly one string argument named text.")
        }
    }

    /**
     * Returns the connectivity response.
     *
     * @return a text response containing pong
     */
    private fun pingResult(): CallToolResult = CallToolResult(content = listOf(TextContent("pong")))
}

/**
 * Carries structured and readable protocol representations of one domain value.
 *
 * @property structured the structured MCP representation
 * @property readable the user-facing text representation
 */
internal data class McpValuePresentation(
    val structured: JsonObject,
    val readable: String,
)

/**
 * Converts a domain validation result to its MCP response representation.
 *
 * @return the MCP response for the validation result
 */
internal fun ValidationResult.toToolResult(): CallToolResult =
    when (this) {
        ValidationResult.Accepted -> {
            CallToolResult(
                content = listOf(TextContent("Submission accepted.")),
                structuredContent = buildJsonObject { put("status", "accepted") },
            )
        }

        is ValidationResult.Rejected -> {
            val mappedViolation = violation.toMcpValuePresentation()
            if (mappedViolation == null) {
                unsupportedViolationError()
            } else {
                CallToolResult(
                    content = listOf(TextContent("Submission rejected: ${mappedViolation.readable}")),
                    structuredContent =
                        buildJsonObject {
                            put("status", "rejected")
                            put("violation", mappedViolation.structured)
                        },
                )
            }
        }
    }

/**
 * Converts supported acceptance criteria into structured and readable MCP values.
 *
 * @return the MCP presentation, or `null` when the criteria are unsupported
 */
internal fun AcceptanceCriteria.toMcpValuePresentation(): McpValuePresentation? =
    when (this) {
        is MaximumTextLengthCriteria -> {
            McpValuePresentation(
                structured =
                    buildJsonObject {
                        put("type", "maximum_text_length")
                        put("maximumCodePoints", maximumCodePoints)
                    },
                readable = "at most $maximumCodePoints Unicode code points",
            )
        }

        else -> {
            null
        }
    }

/**
 * Converts supported violations into structured and readable MCP values.
 *
 * @return the MCP presentation, or `null` when the violation is unsupported
 */
internal fun Violation.toMcpValuePresentation(): McpValuePresentation? =
    when (this) {
        is TextLengthViolation -> {
            McpValuePresentation(
                structured =
                    buildJsonObject {
                        put("type", "text_length")
                        put("maximumCodePoints", maximumCodePoints)
                        put("actualCodePoints", actualCodePoints)
                    },
                readable = "$actualCodePoints code points exceeds maximum $maximumCodePoints",
            )
        }

        else -> {
            null
        }
    }

/**
 * Builds an MCP tool error response.
 *
 * @param message the text to include in the error response
 * @return the error response containing the supplied message
 */
private fun toolError(message: String): CallToolResult =
    CallToolResult(content = listOf(TextContent(message)), isError = true)

/**
 * Builds an error response for acceptance criteria this adapter cannot present.
 *
 * @return an MCP error response explaining that the criteria are unsupported
 */
private fun unsupportedCriteriaError(): CallToolResult =
    toolError("The assigned task has unsupported acceptance criteria.")

/**
 * Builds an error response for a violation this adapter cannot present.
 *
 * @return an MCP error response explaining that the violation is unsupported
 */
private fun unsupportedViolationError(): CallToolResult =
    toolError("The validation result has an unsupported violation type.")

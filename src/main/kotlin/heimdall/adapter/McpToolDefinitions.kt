package heimdall.adapter

import io.modelcontextprotocol.kotlin.sdk.types.Tool
import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * MCP tool declarations exposed by the adapter.
 */
internal object McpToolDefinitions {
    /**
     * Defines the MCP tool that retrieves the assigned task.
     *
     * @return the task retrieval tool description
     */
    fun getTask(): Tool =
        Tool(
            name = "get_task",
            inputSchema = ToolSchema(),
            outputSchema =
                objectSchema(
                    properties =
                        buildJsonObject {
                            put("instruction", stringSchema())
                            put("acceptanceCriteria", criteriaSchema())
                        },
                    required = listOf("instruction", "acceptanceCriteria"),
                ),
            description = "Retrieve the task instruction and acceptance criteria.",
        )

    /**
     * Defines the MCP tool that submits text for validation.
     *
     * @return the submission tool description
     */
    fun submit(): Tool =
        Tool(
            name = "submit",
            inputSchema =
                ToolSchema(
                    properties = buildJsonObject { put("text", stringSchema()) },
                    required = listOf("text"),
                ),
            outputSchema =
                objectSchema(
                    properties =
                        buildJsonObject {
                            put("status", stringSchema())
                            put("violation", violationSchema())
                        },
                    required = listOf("status"),
                ),
            description = "Submit text for automatic validation against the assigned task.",
        )

    /**
     * Defines the MCP connectivity check tool.
     *
     * @return the connectivity check tool description
     */
    fun ping(): Tool =
        Tool(
            name = "ping",
            inputSchema = ToolSchema(),
            description = "Check whether Heimdall is responsive.",
        )

    /**
     * Builds an MCP object schema from its properties and required property names.
     *
     * @param properties the schema properties
     * @param required the property names clients must provide
     * @return the configured object schema
     */
    private fun objectSchema(
        properties: JsonObject,
        required: List<String>,
    ): ToolSchema = ToolSchema(properties = properties, required = required)

    /**
     * Builds a JSON schema for a string value.
     *
     * @return the JSON schema for a string value
     */
    private fun stringSchema(): JsonObject = buildJsonObject { put("type", "string") }

    /**
     * Builds a JSON schema for maximum text length acceptance criteria.
     *
     * @return the JSON schema for maximum text length acceptance criteria
     */
    private fun criteriaSchema(): JsonObject =
        buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("type", stringSchema())
                    put("maximumCodePoints", buildJsonObject { put("type", "integer") })
                },
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("type"))
                    add(JsonPrimitive("maximumCodePoints"))
                },
            )
        }

    /**
     * Builds a JSON schema for text length violations.
     *
     * @return the JSON schema for text length violations
     */
    private fun violationSchema(): JsonObject =
        buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("type", stringSchema())
                    put("maximumCodePoints", buildJsonObject { put("type", "integer") })
                    put("actualCodePoints", buildJsonObject { put("type", "integer") })
                },
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("type"))
                    add(JsonPrimitive("maximumCodePoints"))
                    add(JsonPrimitive("actualCodePoints"))
                },
            )
        }
}

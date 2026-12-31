package heimdall

import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.StdioServerTransport
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import io.modelcontextprotocol.kotlin.sdk.types.Tool
import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema
import kotlinx.io.asSink
import kotlinx.io.asSource
import kotlinx.io.buffered

/**
 * Defines the MCP capabilities and standard I/O transport used by the Heimdall process.
 */
object HeimdallServer {
    /**
     * Creates the MCP server with its ping tool.
     *
     * @return the configured MCP server
     */
    @JvmStatic
    fun createServer(): Server =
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

    /**
     * Describes the ping tool without inputs.
     *
     * @return the input-free ping tool description
     */
    @JvmStatic
    fun createPingTool(): Tool =
        Tool(
            name = "ping",
            inputSchema = ToolSchema(),
            description = "Check whether Heimdall is responsive.",
        )

    /**
     * Creates the standard input and standard output transport for the process.
     *
     * @return the STDIO transport connected to the process streams
     */
    @JvmStatic
    fun createStdioTransport(): StdioServerTransport =
        StdioServerTransport(
            input = System.`in`.asSource().buffered(),
            output = System.out.asSink().buffered(),
        )
}

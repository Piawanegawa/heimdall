package heimdall

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Verifies the packaged STDIO server through its Windows launcher.
 */
class StdioServerIntegrationTest {
    /**
     * Initializes the server, discovers the ping tool, calls it, and checks clean shutdown.
     */
    @Test
    fun `client can initialize discover ping and receive pong over stdio`() {
        val process = startServer()
        val output = process.outputStream.bufferedWriter()
        val responses = process.inputStream.bufferedReader()
        val reader = Executors.newSingleThreadExecutor()
        var descendants = emptyList<ProcessHandle>()

        try {
            descendants = waitForDescendants(process)
            assertTrue(descendants.isNotEmpty(), "The launcher should start a child server process")
            assertInitialized(output, responses, reader)
            assertPingToolAvailable(output, responses, reader)
            assertPingReturnsPong(output, responses, reader)
            output.close()
            assertTrue(process.waitFor(5, TimeUnit.SECONDS), "The server should exit after stdin closes")
            assertTrue(descendants.none(ProcessHandle::isAlive), "The server child must exit with the launcher")
            assertEquals(0, process.exitValue())
            assertNull(responses.readLine(), "The server must not write non-protocol output to stdout")
        } finally {
            output.close()
            terminateProcessTree(process, descendants)
            reader.shutdownNow()
        }
    }

    /**
     * Verifies clean shutdown when the client disconnects before initialization.
     */
    @Test
    fun `server exits cleanly when client disconnects before initialization`() {
        val process = startServer()
        var descendants = emptyList<ProcessHandle>()

        try {
            descendants = waitForDescendants(process)
            assertTrue(descendants.isNotEmpty(), "The launcher should start a child server process")
            process.outputStream.close()
            assertTrue(process.waitFor(5, TimeUnit.SECONDS), "The server should exit after stdin closes")
            assertTrue(descendants.none(ProcessHandle::isAlive), "The server child must exit with the launcher")
            assertEquals(0, process.exitValue())
            assertNull(process.inputStream.bufferedReader().readLine())
        } finally {
            terminateProcessTree(process, descendants)
        }
    }

    /**
     * Starts the installed Windows distribution with process coverage enabled.
     *
     * @return the launcher process connected to the test streams
     */
    private fun startServer(): Process {
        val launcher = Path.of("build", "install", "heimdall", "bin", "heimdall.bat").toAbsolutePath()
        assertTrue(Files.isRegularFile(launcher), "The Windows application distribution must provide its launcher")

        val agentPath = assertNotNull(System.getProperty("heimdall.jacocoAgent"))
        val coveragePath = assertNotNull(System.getProperty("heimdall.jacocoDestination"))
        val processBuilder = ProcessBuilder("cmd.exe", "/d", "/c", "call", "\"$launcher\"")
        processBuilder.environment()["JDK_JAVA_OPTIONS"] = "-javaagent:$agentPath=destfile=$coveragePath,append=true"
        return processBuilder.start()
    }

    /**
     * Initializes the client session and checks the advertised server identity.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertInitialized(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        val request =
            """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{""" +
                """"protocolVersion":"2025-03-26","capabilities":{},"clientInfo":{"name":"heimdall-test","version":"1.0"}}}"""
        send(
            output,
            request,
        )
        val initialization = readResponse(responses, reader)
        assertEquals("2.0", initialization["jsonrpc"]?.jsonPrimitive?.content)
        val serverName =
            initialization["result"]
                ?.jsonObject
                ?.get("serverInfo")
                ?.jsonObject
                ?.get("name")
        assertEquals("heimdall", serverName?.jsonPrimitive?.content)
        assertNull(initialization["error"])
        send(output, """{"jsonrpc":"2.0","method":"notifications/initialized"}""")
    }

    /**
     * Checks that ping is the only available tool and accepts no inputs.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertPingToolAvailable(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        send(output, """{"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}""")
        val toolList = readResponse(responses, reader)
        val tools = toolList["result"]?.jsonObject?.get("tools")?.jsonArray
        assertNotNull(tools)
        assertEquals(1, tools.size)
        val tool = tools.single().jsonObject
        assertEquals("ping", tool["name"]?.jsonPrimitive?.content)
        val inputSchema = tool["inputSchema"]?.jsonObject
        assertNotNull(inputSchema)
        assertEquals("object", inputSchema["type"]?.jsonPrimitive?.content)
        assertTrue(inputSchema["properties"]?.jsonObject?.isEmpty() != false)
        assertTrue(inputSchema["required"]?.jsonArray?.isEmpty() != false)
        assertNull(toolList["error"])
    }

    /**
     * Calls ping and checks its text result.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertPingReturnsPong(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        send(
            output,
            """{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"ping","arguments":{}}}""",
        )
        val ping = readResponse(responses, reader)
        val content = ping["result"]?.jsonObject?.get("content")?.jsonArray
        assertNotNull(content)
        assertEquals(
            "text",
            content
                .single()
                .jsonObject["type"]
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            "pong",
            content
                .single()
                .jsonObject["text"]
                ?.jsonPrimitive
                ?.content,
        )
        assertNull(ping["error"])
    }

    /**
     * Writes one JSON-RPC message to the client stream.
     *
     * @param output the stream receiving the message
     * @param message the JSON-RPC message to send
     */
    private fun send(
        output: java.io.BufferedWriter,
        message: String,
    ) {
        output.write(message)
        output.newLine()
        output.flush()
    }

    /**
     * Waits for the launcher to start its server process.
     *
     * @param process the Windows launcher process
     * @return observed child processes, or an empty list if none start in time
     */
    private fun waitForDescendants(process: Process): List<ProcessHandle> {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        var observed = emptyList<ProcessHandle>()
        while (System.nanoTime() < deadline) {
            val descendants = process.toHandle().descendants().use { it.toList() }
            if (descendants.any(ProcessHandle::isAlive)) return descendants
            observed = descendants
            Thread.sleep(25)
        }
        return observed
    }

    /**
     * Terminates observed and current child processes before terminating the launcher.
     *
     * @param process the Windows launcher process
     * @param descendants previously observed child processes
     */
    private fun terminateProcessTree(
        process: Process,
        descendants: List<ProcessHandle>,
    ) {
        val currentDescendants = process.toHandle().descendants().use { it.toList() }
        (descendants + currentDescendants)
            .distinctBy(ProcessHandle::pid)
            .filter(ProcessHandle::isAlive)
            .forEach(ProcessHandle::destroyForcibly)
        if (process.isAlive) process.destroyForcibly()
        if (process.isAlive) process.waitFor(5, TimeUnit.SECONDS)
    }

    /**
     * Reads and parses one JSON-RPC response with a bounded wait.
     *
     * @param responses the stream containing protocol responses
     * @param reader the executor used to bound the read
     * @return the parsed response object
     */
    private fun readResponse(
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) = Json
        .parseToJsonElement(
            assertNotNull(reader.submit<String?> { responses.readLine() }.get(5, TimeUnit.SECONDS)),
        ).jsonObject
}

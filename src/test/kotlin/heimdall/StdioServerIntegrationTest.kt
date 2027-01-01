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
    fun `client can retrieve submit correct and validate a task over stdio`() {
        val process = startServer()
        val output = process.outputStream.bufferedWriter()
        val responses = process.inputStream.bufferedReader()
        val reader = Executors.newSingleThreadExecutor()
        var descendants = emptyList<ProcessHandle>()

        try {
            descendants = waitForDescendants(process)
            assertServerProcessStarted(descendants)
            assertInitialized(output, responses, reader)
            assertTaskToolsAvailable(output, responses, reader)
            assertTaskAvailable(output, responses, reader)
            assertSubmissionAccepted(output, responses, reader)
            assertSubmissionRejected(output, responses, reader)
            assertCorrectedSubmissionAccepted(output, responses, reader)
            assertInvalidSubmissionArguments(output, responses, reader)
            assertTaskIdentifierIsRejected(output, responses, reader)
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
            assertServerProcessStarted(descendants)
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
     * Checks that an interrupted test tears down the launcher and its Java server child.
     */
    @Test
    fun `test cleanup stops the server process tree after abrupt teardown`() {
        val process = startServer()
        var descendants = emptyList<ProcessHandle>()

        try {
            descendants = waitForDescendants(process)
            assertServerProcessStarted(descendants)
        } finally {
            terminateProcessTree(process, descendants)
        }

        assertTrue(!process.isAlive, "The launcher must not survive test cleanup")
        assertTrue(descendants.none(ProcessHandle::isAlive), "No server child may survive test cleanup")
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
     * Checks the task and ping tools and verifies that task submission accepts only text.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertTaskToolsAvailable(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        send(output, """{"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}""")
        val toolList = readResponse(responses, reader)
        val tools = toolList["result"]?.jsonObject?.get("tools")?.jsonArray
        assertNotNull(tools)
        assertEquals(
            setOf("get_task", "ping", "submit"),
            tools.map { it.jsonObject["name"]?.jsonPrimitive?.content }.toSet(),
        )
        val getTaskTool = tools.single { it.jsonObject["name"]?.jsonPrimitive?.content == "get_task" }.jsonObject
        assertGetTaskToolSchema(getTaskTool)
        val submitTool = tools.single { it.jsonObject["name"]?.jsonPrimitive?.content == "submit" }.jsonObject
        assertSubmitToolSchema(submitTool)
        assertNull(toolList["error"])
    }

    /**
     * Checks the MCP schemas for retrieving the task and its acceptance criteria.
     *
     * @param tool the advertised get_task tool
     */
    private fun assertGetTaskToolSchema(tool: kotlinx.serialization.json.JsonObject) {
        val getTaskSchema = assertNotNull(tool["inputSchema"]?.jsonObject)
        assertTrue(getTaskSchema["properties"]?.jsonObject?.isEmpty() != false)
        assertTrue(getTaskSchema["required"]?.jsonArray?.isEmpty() != false)
        val getTaskOutputSchema = assertNotNull(tool["outputSchema"]?.jsonObject)
        val getTaskOutputProperties = assertNotNull(getTaskOutputSchema["properties"]?.jsonObject)
        assertEquals(setOf("instruction", "acceptanceCriteria"), getTaskOutputProperties.keys)
        assertEquals(
            "string",
            getTaskOutputProperties["instruction"]
                ?.jsonObject
                ?.get("type")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            setOf("instruction", "acceptanceCriteria"),
            getTaskOutputSchema["required"]?.jsonArray?.map { it.jsonPrimitive.content }?.toSet(),
        )
        val criteriaSchema = assertNotNull(getTaskOutputProperties["acceptanceCriteria"]?.jsonObject)
        assertEquals("object", criteriaSchema["type"]?.jsonPrimitive?.content)
        val criteriaProperties = assertNotNull(criteriaSchema["properties"]?.jsonObject)
        assertEquals(setOf("type", "maximumCodePoints"), criteriaProperties.keys)
        assertEquals(
            "string",
            criteriaProperties["type"]
                ?.jsonObject
                ?.get("type")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            "integer",
            criteriaProperties["maximumCodePoints"]
                ?.jsonObject
                ?.get("type")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            setOf("type", "maximumCodePoints"),
            criteriaSchema["required"]?.jsonArray?.map { it.jsonPrimitive.content }?.toSet(),
        )
    }

    /**
     * Checks the MCP schemas for text submission and validation results.
     *
     * @param tool the advertised submit tool
     */
    private fun assertSubmitToolSchema(tool: kotlinx.serialization.json.JsonObject) {
        val inputSchema = assertNotNull(tool["inputSchema"]?.jsonObject)
        assertEquals(setOf("text"), inputSchema["properties"]?.jsonObject?.keys)
        assertEquals(listOf("text"), inputSchema["required"]?.jsonArray?.map { it.jsonPrimitive.content })
        val outputSchema = assertNotNull(tool["outputSchema"]?.jsonObject)
        val outputProperties = assertNotNull(outputSchema["properties"]?.jsonObject)
        assertEquals(setOf("status", "violation"), outputProperties.keys)
        assertEquals(
            "string",
            outputProperties["status"]
                ?.jsonObject
                ?.get("type")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(listOf("status"), outputSchema["required"]?.jsonArray?.map { it.jsonPrimitive.content })
        val violationSchema = assertNotNull(outputProperties["violation"]?.jsonObject)
        assertEquals("object", violationSchema["type"]?.jsonPrimitive?.content)
        val violationProperties = assertNotNull(violationSchema["properties"]?.jsonObject)
        assertEquals(setOf("type", "maximumCodePoints", "actualCodePoints"), violationProperties.keys)
        assertEquals(
            "string",
            violationProperties["type"]
                ?.jsonObject
                ?.get("type")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            "integer",
            violationProperties["maximumCodePoints"]
                ?.jsonObject
                ?.get("type")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            "integer",
            violationProperties["actualCodePoints"]
                ?.jsonObject
                ?.get("type")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            setOf("type", "maximumCodePoints", "actualCodePoints"),
            violationSchema["required"]?.jsonArray?.map { it.jsonPrimitive.content }?.toSet(),
        )
    }

    /**
     * Retrieves the configured task and checks its instruction and typed acceptance criteria.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertTaskAvailable(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        callToolWithoutArguments(output, "13", "get_task")
        val omittedArguments = readResponse(responses, reader)
        assertNull(omittedArguments["error"])
        assertNotNull(omittedArguments["result"]?.jsonObject?.get("structuredContent")?.jsonObject)

        callTool(output, "3", "get_task", "{}")
        val response = readResponse(responses, reader)
        assertNull(response["error"])
        val result = assertNotNull(response["result"]?.jsonObject)
        val structured = assertNotNull(result["structuredContent"]?.jsonObject)
        assertTrue(
            structured["instruction"]
                ?.jsonPrimitive
                ?.content
                .orEmpty()
                .isNotBlank(),
        )
        val criteria = assertNotNull(structured["acceptanceCriteria"]?.jsonObject)
        assertEquals("maximum_text_length", criteria["type"]?.jsonPrimitive?.content)
        assertEquals("100", criteria["maximumCodePoints"]?.jsonPrimitive?.content)
    }

    /**
     * Checks that a submission at the configured maximum is accepted.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertSubmissionAccepted(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        callTool(output, "4", "submit", """{"text":"${"x".repeat(100)}"}""")
        val response = readResponse(responses, reader)
        assertNull(response["error"])
        val result = assertNotNull(response["result"]?.jsonObject)
        assertEquals(
            "accepted",
            result["structuredContent"]
                ?.jsonObject
                ?.get("status")
                ?.jsonPrimitive
                ?.content,
        )
        assertTrue(result["isError"]?.jsonPrimitive?.content?.toBoolean() != true)
    }

    /**
     * Checks that an over-limit submission reports structured violation counts.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertSubmissionRejected(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        callTool(output, "5", "submit", """{"text":"${"x".repeat(101)}"}""")
        val response = readResponse(responses, reader)
        assertNull(response["error"])
        val result = assertNotNull(response["result"]?.jsonObject)
        val structured = assertNotNull(result["structuredContent"]?.jsonObject)
        assertEquals("rejected", structured["status"]?.jsonPrimitive?.content)
        val violation = assertNotNull(structured["violation"]?.jsonObject)
        assertEquals("text_length", violation["type"]?.jsonPrimitive?.content)
        assertEquals("100", violation["maximumCodePoints"]?.jsonPrimitive?.content)
        assertEquals("101", violation["actualCodePoints"]?.jsonPrimitive?.content)
    }

    /**
     * Checks that a corrected submission is evaluated independently after rejection.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertCorrectedSubmissionAccepted(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        callTool(output, "6", "submit", """{"text":"corrected"}""")
        val response = readResponse(responses, reader)
        assertNull(response["error"])
        assertEquals(
            "accepted",
            response["result"]
                ?.jsonObject
                ?.get("structuredContent")
                ?.jsonObject
                ?.get("status")
                ?.jsonPrimitive
                ?.content,
        )
    }

    /**
     * Checks that missing text is reported as an MCP tool input error.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertInvalidSubmissionArguments(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        send(
            output,
            """{"jsonrpc":"2.0","id":12,"method":"tools/call","params":{"name":"submit"}}""",
        )
        val omittedArguments = readResponse(responses, reader)
        assertNull(omittedArguments["error"])
        assertEquals(
            true,
            omittedArguments["result"]
                ?.jsonObject
                ?.get("isError")
                ?.jsonPrimitive
                ?.content
                ?.toBoolean(),
        )

        callTool(output, "7", "submit", "{}")
        val response = readResponse(responses, reader)
        assertNull(response["error"])
        assertEquals(
            true,
            response["result"]
                ?.jsonObject
                ?.get("isError")
                ?.jsonPrimitive
                ?.content
                ?.toBoolean(),
        )

        callTool(output, "8", "submit", """{"text":7}""")
        val wrongType = readResponse(responses, reader)
        assertNull(wrongType["error"])
        assertEquals(
            true,
            wrongType["result"]
                ?.jsonObject
                ?.get("isError")
                ?.jsonPrimitive
                ?.content
                ?.toBoolean(),
        )

        callTool(output, "9", "submit", """{"text":"valid","taskId":"another-task"}""")
        val extraArgument = readResponse(responses, reader)
        assertNull(extraArgument["error"])
        assertEquals(
            true,
            extraArgument["result"]
                ?.jsonObject
                ?.get("isError")
                ?.jsonPrimitive
                ?.content
                ?.toBoolean(),
        )
    }

    /**
     * Checks that an agent cannot supply a task identifier to select a task.
     *
     * @param output the stream used to send protocol messages
     * @param responses the stream used to read protocol responses
     * @param reader the executor used to bound response reads
     */
    private fun assertTaskIdentifierIsRejected(
        output: java.io.BufferedWriter,
        responses: java.io.BufferedReader,
        reader: java.util.concurrent.ExecutorService,
    ) {
        callTool(output, "10", "get_task", """{"taskId":"another-task"}""")
        val response = readResponse(responses, reader)
        assertNull(response["error"])
        assertEquals(
            true,
            response["result"]
                ?.jsonObject
                ?.get("isError")
                ?.jsonPrimitive
                ?.content
                ?.toBoolean(),
        )
    }

    /**
     * Writes a tool call using the supplied arguments.
     *
     * @param output the stream receiving the request
     * @param id the JSON-RPC request identifier
     * @param name the MCP tool name
     * @param arguments the tool argument object as JSON
     */
    private fun callTool(
        output: java.io.BufferedWriter,
        id: String,
        name: String,
        arguments: String,
    ) {
        send(
            output,
            """{"jsonrpc":"2.0","id":$id,"method":"tools/call","params":{"name":"$name","arguments":$arguments}}""",
        )
    }

    /**
     * Writes a tool call without an arguments field.
     *
     * @param output the stream receiving the request
     * @param id the JSON-RPC request identifier
     * @param name the MCP tool name
     */
    private fun callToolWithoutArguments(
        output: java.io.BufferedWriter,
        id: String,
        name: String,
    ) {
        send(
            output,
            """{"jsonrpc":"2.0","id":$id,"method":"tools/call","params":{"name":"$name"}}""",
        )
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
            """{"jsonrpc":"2.0","id":11,"method":"tools/call","params":{"name":"ping","arguments":{}}}""",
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
            observed = (observed + descendants).distinctBy(ProcessHandle::pid)
            if (observed.any(::isHeimdallServer)) return observed
            Thread.sleep(25)
        }
        return observed
    }

    /**
     * Checks that the Windows launcher started the actual Heimdall JVM process.
     *
     * @param descendants the observed launcher descendants
     */
    private fun assertServerProcessStarted(descendants: List<ProcessHandle>) {
        assertTrue(descendants.any(::isHeimdallServer), "The launcher should start the Heimdall server JVM")
    }

    /**
     * Identifies the server JVM among launcher descendants by executable name.
     *
     * @param process the candidate child process
     * @return whether the process executable is the Java launcher
     */
    private fun isHeimdallServer(process: ProcessHandle): Boolean =
        process
            .info()
            .command()
            .orElse("")
            .endsWith("java.exe", ignoreCase = true)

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
        val tracked = descendants.associateByTo(mutableMapOf(), ProcessHandle::pid)
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        do {
            process.toHandle().descendants().use { children ->
                children.forEach { child -> tracked[child.pid()] = child }
            }
            tracked.values.filter(ProcessHandle::isAlive).forEach(ProcessHandle::destroyForcibly)
            if (process.isAlive) process.destroyForcibly()
            if (!process.isAlive && tracked.values.none(ProcessHandle::isAlive)) return
            Thread.sleep(25)
        } while (System.nanoTime() < deadline)

        val survivingChildren = tracked.values.filter(ProcessHandle::isAlive).map(ProcessHandle::pid)
        check(!process.isAlive && survivingChildren.isEmpty()) {
            "Test cleanup timed out with launcherAlive=${process.isAlive}, survivingServerChildren=$survivingChildren"
        }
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

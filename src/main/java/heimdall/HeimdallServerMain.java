package heimdall;

import java.util.concurrent.CountDownLatch;
import java.util.List;
import io.modelcontextprotocol.kotlin.sdk.server.ClientConnection;
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest;
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult;
import io.modelcontextprotocol.kotlin.sdk.types.TextContent;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;

/**
 * Starts the Heimdall MCP server process and keeps it alive until STDIO closes.
 */
public final class HeimdallServerMain {
    /**
     * Prevents instances of the process entry point utility.
     */
    private HeimdallServerMain() {

    }

    /**
     * Runs the process entry point.
     *
     * @param args command-line arguments, currently unused
     * @throws InterruptedException if waiting for STDIO closure is interrupted
     */
    public static void main(String[] args) throws InterruptedException {
        var server = HeimdallServer.createServer();
        server.addTool(HeimdallServer.createPingTool(), HeimdallServerMain::pingTool);
        var transport = HeimdallServer.createStdioTransport();
        var closed = new CountDownLatch(1);
        transport.onClose(() -> {
            closed.countDown();
            return Unit.INSTANCE;
        });
        BuildersKt.runBlocking(
            EmptyCoroutineContext.INSTANCE,
            (scope, continuation) -> server.createSession(transport, continuation)
        );
        closed.await();
    }

    /**
     * Builds the response for an input-free ping call.
     *
     * @param connection the client connection that made the call
     * @param request the ping request, which has no arguments
     * @param continuation the coroutine continuation supplied by the MCP server
     * @return a text response containing {@code pong}
     */
    private static Object pingTool(
        ClientConnection connection,
        CallToolRequest request,
        Continuation<? super CallToolResult> continuation
    ) {
        return new CallToolResult(List.of(new TextContent("pong", null, null)), false, null, null);
    }
}

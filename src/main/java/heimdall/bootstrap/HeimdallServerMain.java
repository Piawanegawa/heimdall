package heimdall.bootstrap;

import heimdall.adapter.HeimdallMcpServer;
import heimdall.application.AssignedTaskInteraction;
import heimdall.domain.api.Task;
import heimdall.domain.rules.MaximumTextLengthRule;

/**
 * Creates the initial local task and composes the application interaction and MCP adapter.
 */
public final class HeimdallServerMain {
    /**
     * Prevents instances of the process entry point utility.
     */
    private HeimdallServerMain() {

    }

    /**
     * Starts Heimdall with one locally assigned task.
     */
    static void main() {
        var task = new Task<>("Write a concise text response.", new MaximumTextLengthRule(100));
        HeimdallMcpServer.serve(new AssignedTaskInteraction<>(task));
    }
}

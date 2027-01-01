# Connect MCP clients

Heimdall exposes its tools through the MCP standard input/output (stdio) transport. For development, stage the distribution outside the repository so a running IDE server does not lock files in `build/`.

Stage a development distribution from the repository root:

```powershell
.\scripts\stage-dev.ps1
```

The script builds directly into a new immutable version under `%LOCALAPPDATA%\Heimdall\versions` and updates `%LOCALAPPDATA%\Heimdall\start-heimdall.cmd`. IDE clients should use that stable launcher. After rebuilding, run the staging script and restart the MCP server to load the new version. The currently running server continues to use its original version until it stops. Do not point an IDE server at `build\install\heimdall` for ongoing development.

## GitHub Copilot in IntelliJ IDEA

1. Open Copilot Chat, switch to Agent mode, open the tools menu, and choose **Configure your MCP server**.
2. Choose **Add MCP Tools**. In the `mcp.json` file that opens, add the following entry under `servers`:

```json
{
  "servers": {
    "heimdall": {
      "type": "stdio",
      "command": "cmd.exe",
      "args": [
        "/d",
        "/c",
        "call",
        "\"%LOCALAPPDATA%\\Heimdall\\start-heimdall.cmd\""
      ]
    }
  }
}
```

3. Save the file and start or restart the Heimdall server from the MCP tools menu if needed. Confirm that `heimdall` exposes `ping`.
4. In Copilot Agent chat, invoke the `heimdall / ping` tool with no arguments. The tool result should contain `pong`.

## OpenCode

Add this server to `opencode.json` (or `opencode.jsonc`) in the workspace root. Keep any existing configuration keys and merge the `heimdall` entry under `mcp.servers`:

```json
{
  "$schema": "https://opencode.ai/config.json",
  "mcp": {
    "servers": {
      "heimdall": {
        "type": "local",
        "command": [
          "cmd.exe",
          "/d",
          "/c",
          "call",
          "\"%LOCALAPPDATA%\\Heimdall\\start-heimdall.cmd\""
        ]
      }
    }
  }
}
```

Restart OpenCode or reload the workspace configuration. Run `opencode mcp list` to inspect configured server status, then use the `/mcp` command in the TUI to check the available tools. Invoke `heimdall_ping` with no arguments; the result should contain `pong`.

## Client verification record

Record the exact versions used when completing the manual checks. This record describes only those tested versions and does not establish a minimum supported version.

| Client | Version tested | Tool discovery | `ping` result | Date |
| --- | --- | --- | --- | --- |
| IntelliJ IDEA | Not provided | Confirmed by user | `pong` confirmed by user | Not provided |
| GitHub Copilot plugin for IntelliJ | Not provided | Confirmed by user | `pong` confirmed by user | Not provided |
| OpenCode | Not provided | Not confirmed | Not confirmed | Not provided |

The user confirmed the manual IntelliJ IDEA and GitHub Copilot check. The OpenCode check, exact client versions, and test date were not provided. This record does not establish a minimum supported version.

## References

- [GitHub Copilot MCP setup for JetBrains IDEs](https://docs.github.com/en/copilot/how-tos/copilot-in-your-ide/customize-copilot/extend-copilot-with-tools-and-context/extend-copilot-chat-with-mcp)
- [OpenCode MCP server configuration](https://opencode.mintlify.app/mcp-servers)

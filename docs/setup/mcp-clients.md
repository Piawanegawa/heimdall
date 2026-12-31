# Connect MCP clients

Heimdall exposes its `ping` tool through the MCP standard input/output (stdio) transport. Build or unpack the Windows distribution and point the client at `bin\heimdall.bat` inside that distribution. The examples below use `cmd.exe` to launch the batch file; replace `<HEIMDALL_INSTALL_DIR>` with its absolute installation directory. Do not include the angle brackets in the path.

Build the local distribution from the repository root:

```powershell
.\gradlew.bat installDist
```

The generated launcher is `build\install\heimdall\bin\heimdall.bat`. You can instead use the launcher from an unpacked `heimdall-<version>.zip` distribution.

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
        "\"<HEIMDALL_INSTALL_DIR>\\bin\\heimdall.bat\""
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
          "\"<HEIMDALL_INSTALL_DIR>\\bin\\heimdall.bat\""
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
| IntelliJ IDEA | Not tested in this environment | Not tested | Not tested | — |
| GitHub Copilot plugin for IntelliJ | Not tested in this environment | Not tested | Not tested | — |
| OpenCode | Not installed in this environment | Not tested | Not tested | — |

The manual client checks remain outstanding: this environment has no IntelliJ IDEA or OpenCode installation available. Update this table after running the checks above; do not infer client compatibility from the automated stdio integration test.

## References

- [GitHub Copilot MCP setup for JetBrains IDEs](https://docs.github.com/en/copilot/how-tos/copilot-in-your-ide/customize-copilot/extend-copilot-with-tools-and-context/extend-copilot-chat-with-mcp)
- [OpenCode MCP server configuration](https://opencode.mintlify.app/mcp-servers)

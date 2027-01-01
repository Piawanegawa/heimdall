# Glossary

## Task validation

**Task**:
A host-provided assignment with an instruction and a fixed **Rule**, uniquely bound for the duration of a Heimdall runtime instance. Heimdall associates its **Submissions** with it for validation.

**Submission**:
A typed work result offered for a **Task** to validate.

**Rule**:
A typed criterion bound to a **Task**. Its Heimdall-controlled implementation defines how each **Submission** is evaluated.

**Acceptance criteria**:
The typed, immutable information a **Task** communicates to an agent about how its **Rule** will evaluate a **Submission**.

**Validation result**:
The outcome of applying a **Rule** to a **Submission**: accepted, or rejected with at most one **Violation**.

**Violation**:
Structured information describing why a **Submission** failed its **Rule**, including the values needed to explain the failed criterion.

## Model Context Protocol (MCP)

A protocol that lets an MCP client communicate with an MCP server and use capabilities the server exposes.

## MCP client

An application that connects to an MCP server to discover and use its capabilities.

## MCP server

An application that exposes capabilities for MCP clients to discover and use.

## Ping tool

A tool that lets an MCP client verify that an MCP server is responsive.

## STDIO transport

A local transport that carries communication between a client and a server through the processes' standard input and standard output streams.

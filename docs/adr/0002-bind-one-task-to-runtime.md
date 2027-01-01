# Bind one task to the Heimdall runtime

For the first vertical slice, the host binds one immutable task to a Heimdall runtime instance, and agents retrieve its instruction and criteria and submit work without a task identifier. Heimdall associates each submission with that task and immediately validates it using its bound rule, avoiding agent-managed routing and task history; routing among multiple tasks or task changes within a session is deferred to a later decision.

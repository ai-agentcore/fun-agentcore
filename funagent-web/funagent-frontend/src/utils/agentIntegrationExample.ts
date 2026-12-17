/** Native AG-UI example; no endpoint credentials are requested or embedded. */
export function buildAgentIntegrationExampleCurl(
  invocationUrl: string | undefined,
  threadId: string,
  runId: string,
  sessionHeaderName = "X-AgentCore-Session-ID",
): string {
  const quote = (value: string) => `'${value.replace(/'/g, "'\\''")}'`;
  const body = JSON.stringify(
    {
      threadId,
      runId,
      messages: [
        {
          id: "message-1",
          role: "user",
          content: "写一段代码,查询现在是几点?",
        },
      ],
      tools: [],
      context: [],
      state: {},
      forwardedProps: {},
    },
    null,
    2,
  );
  return [
    `curl --no-buffer ${quote(invocationUrl || "{endpoint}/ag-ui/agent")} -X POST`,
    "    -H 'Content-Type: application/json'",
    "    -H 'Accept: text/event-stream'",
    `    -H ${quote(`${sessionHeaderName}: ${threadId}`)}`,
    `    -d ${quote(body)}`,
  ].join(" \\" + "\n");
}

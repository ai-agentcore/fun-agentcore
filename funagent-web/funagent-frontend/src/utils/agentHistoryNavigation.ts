export function agentHistoryPath(
  agentId: string,
  agentName?: string,
  sessionId?: string,
): string {
  const query = new URLSearchParams({ agentId });
  if (agentName) query.set("agentName", agentName);
  if (sessionId) query.set("sessionId", sessionId);
  return `/history?${query}`;
}

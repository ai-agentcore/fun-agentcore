import { useCallback, useEffect, useState } from "react";
import type { AgentCorePageResult } from "../api/dto/funagent";
import { useScopedRequestGuard } from "./useScopedRequestGuard";

/** Cursor pages can be empty after authorization filtering and still have a next page. */
export function useKnowledgeCursor<T>(
  scope: string,
  fetchPage: (token?: string) => Promise<AgentCorePageResult<T>>,
) {
  const [state, setState] = useState<{
    scope: string;
    tokens: Array<string | undefined>;
    index: number;
  }>({ scope, tokens: [undefined], index: 0 });
  const current =
    state.scope === scope ? state : { scope, tokens: [undefined], index: 0 };
  const token = current.tokens[current.index];
  const [page, setPage] = useState<AgentCorePageResult<T>>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const guard = useScopedRequestGuard(scope);
  const load = useCallback(async () => {
    const valid = guard();
    setLoading(true);
    setError(null);
    setPage({});
    try {
      const data = await fetchPage(token);
      if (valid()) setPage(data);
    } catch (e) {
      if (valid()) setError((e as Error).message);
    } finally {
      if (valid()) setLoading(false);
    }
  }, [fetchPage, token, guard, scope]);
  useEffect(() => {
    void load();
  }, [load]);
  return {
    page,
    loading,
    error,
    load,
    index: current.index,
    previous: () => setState({ ...current, index: current.index - 1 }),
    next: () =>
      setState({
        scope,
        tokens: [...current.tokens.slice(0, current.index + 1), page.nextToken],
        index: current.index + 1,
      }),
  };
}

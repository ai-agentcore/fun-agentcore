import { useCallback, useEffect, useRef } from "react";

interface RequestState {
  epoch: number;
  scopeKey: string;
  sequences: Map<string, number>;
}

/**
 * Prevents an async response started for an old scope (for example, another
 * workspace) from overwriting the state of the current scope.
 *
 * Calls using the same channel also supersede earlier calls, so refreshes
 * cannot be overwritten by a slower previous request.
 */
export function useScopedRequestGuard(scopeKey: string) {
  const stateRef = useRef<RequestState>({
    epoch: 0,
    scopeKey,
    sequences: new Map(),
  });

  if (stateRef.current.scopeKey !== scopeKey) {
    stateRef.current.scopeKey = scopeKey;
    stateRef.current.epoch += 1;
    stateRef.current.sequences.clear();
  }

  useEffect(
    () => () => {
      stateRef.current.epoch += 1;
      stateRef.current.sequences.clear();
    },
    [],
  );

  return useCallback((channel = "default") => {
    const state = stateRef.current;
    const sequence = (state.sequences.get(channel) ?? 0) + 1;
    state.sequences.set(channel, sequence);
    const epoch = state.epoch;
    const requestScopeKey = state.scopeKey;

    return () => {
      const current = stateRef.current;
      return (
        current.scopeKey === requestScopeKey &&
        current.epoch === epoch &&
        current.sequences.get(channel) === sequence
      );
    };
  }, []);
}

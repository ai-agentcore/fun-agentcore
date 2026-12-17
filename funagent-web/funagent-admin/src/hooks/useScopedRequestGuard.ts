import { useCallback, useEffect, useRef } from "react";

interface RequestState {
  epoch: number;
  scopeKey: string;
  sequences: Map<string, number>;
}

/** Keeps stale async responses from mutating state after the scope changes. */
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

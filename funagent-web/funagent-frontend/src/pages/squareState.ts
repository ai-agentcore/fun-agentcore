export type SquareTab = "agent" | "model";
export type SquareTotals = Record<SquareTab, number | null>;

export function updateSquareTotal(
  current: SquareTotals,
  tab: SquareTab,
  total: number,
): SquareTotals {
  if (current[tab] === total) return current;
  return { ...current, [tab]: total };
}

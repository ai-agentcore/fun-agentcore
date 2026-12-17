import { describe, expect, it } from "vitest";
import { updateSquareTotal, type SquareTotals } from "./squareState";

describe("updateSquareTotal", () => {
  it("preserves state identity when a child reports the same total", () => {
    const current: SquareTotals = { agent: 2, model: 7 };

    expect(updateSquareTotal(current, "model", 7)).toBe(current);
  });

  it("updates only the requested tab when the total changes", () => {
    const current: SquareTotals = { agent: 2, model: 7 };

    expect(updateSquareTotal(current, "model", 8)).toEqual({
      agent: 2,
      model: 8,
    });
  });
});

/**
 * 用户组「创建时间」列表展示：去掉毫秒与时区后缀；日期与时间之间为空格，例如 `2026-01-24 14:52:52`。
 */
export function formatUserGroupCreatedAtDisplay(raw: string): string {
  let s = (raw ?? "").trim();
  if (!s) return s;

  s = s.replace(/\.\d+/, "");

  const spaced = /^(\d{4}-\d{2}-\d{2})\s+(\d{2}:\d{2}(?::\d{2})?)/.exec(s);
  if (spaced) {
    s = `${spaced[1]} ${spaced[2]}`;
  } else {
    s = s.replace(/T(?=\d{2}:)/, " ");
  }

  s = s.replace(/[Zz]$/, "");
  s = s.replace(/[+-]\d{2}:\d{2}(?::\d{2})?$/, "");

  return s;
}

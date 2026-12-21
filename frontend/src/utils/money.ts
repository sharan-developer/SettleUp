export const cents = (s = "0") => {
  const [whole, part = ""] = String(s || 0)
    .replace("-", "")
    .split(".");
  return (
    (String(s).startsWith("-") ? -1n : 1n) *
    BigInt(whole + part.padEnd(2, "0").slice(0, 2))
  );
};
export function money(v: string | bigint) {
  let n = typeof v === "string" ? cents(v) : v;
  let a = n < 0n ? -n : n;
  return (
    (n < 0n ? "−" : "") +
    "₹" +
    (a / 100n).toLocaleString("en-IN") +
    (a % 100n ? "." + String(a % 100n).padStart(2, "0") : "")
  );
}
export const sum = (values: string[]) =>
  values.reduce((a, b) => a + cents(b), 0n);
export const today = () => new Date().toLocaleDateString("sv-SE");
export const date = (s: string) =>
  new Date(s.slice(0, 10) + "T12:00").toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
export function preview(
  amount: string,
  mode: string,
  parts: Record<number, string>,
) {
  let total = cents(amount),
    acc = 0n,
    last = 0n;
  const d = mode === "Equal" ? BigInt(Object.keys(parts).length) : 10000n;
  return Object.fromEntries(
    Object.entries(parts).map(([id, s]) => {
      acc += mode === "Equal" ? 1n : cents(s);
      const next = (total * acc * 2n + d) / (2n * d),
        share = next - last;
      last = next;
      return [id, mode === "Exact" ? cents(s) : share];
    }),
  );
}

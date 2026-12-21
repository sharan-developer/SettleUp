import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  PieChart,
  Pie,
  Cell,
} from "recharts";
import { useId } from "react";
import type { Bill } from "../types";
import { money, cents } from "../utils/money";
export function totals(items: Bill[], key: (b: Bill) => string) {
  let m: Record<string, bigint> = Object.create(null);
  items.forEach((b) => {
    let k = key(b);
    m[k] = (m[k] || 0n) + cents(b.amount);
  });
  return Object.entries(m).map(([name, n]) => ({ name, n, value: Number(n) }));
}
const colors = [
  "#27785b",
  "#e9ad59",
  "#8499d1",
  "#ad83aa",
  "#72b7b1",
  "#cf786e",
  "#acbd72",
];
export function Charts({
  items,
  sample = false,
}: {
  items: Bill[];
  sample?: boolean;
}) {
  const Heading = sample ? "h3" : "h2";
  const id = useId(),
    cats = totals(items, (b) => b.category).sort((a, b) => b.value - a.value);
  const months = totals(items, (b) => b.expenseDate.slice(0, 7)).sort((a, b) =>
    a.name.localeCompare(b.name),
  );
  if (!items.length)
    return (
      <section>
        <p>Add an expense to see trends.</p>
      </section>
    );
  const tip = (
    <Tooltip
      content={({ payload }) =>
        payload?.length ? (
          <div className="tip">
            {payload[0].payload.name} · {money(payload[0].payload.n)}
          </div>
        ) : null
      }
    />
  );
  return (
    <div className="columns charts">
      <section>
        <Heading>Monthly spending</Heading>
        <small>Shared expenses · INR</small>
        <ResponsiveContainer width="100%" height={215}>
          <AreaChart data={months} margin={{ top: 22, left: 0, right: 18 }}>
            <defs>
              <linearGradient id={id} x1="0" y1="0" x2="0" y2="1">
                <stop offset="0" stopColor="#3b9873" stopOpacity=".26" />
                <stop offset="1" stopColor="#3b9873" stopOpacity=".01" />
              </linearGradient>
            </defs>
            <CartesianGrid
              vertical={false}
              stroke="var(--line)"
              strokeDasharray="4 4"
            />
            <XAxis
              dataKey="name"
              tickFormatter={(s) =>
                new Date(s + "-01T12:00").toLocaleString("en", {
                  month: "short",
                  year: "2-digit",
                })
              }
              axisLine={false}
              tickLine={false}
              fontSize={11}
            />
            <YAxis
              width={52}
              tickFormatter={(n) =>
                "₹" + (n / 100).toLocaleString("en-IN", { notation: "compact" })
              }
              axisLine={false}
              tickLine={false}
              fontSize={11}
            />
            {tip}
            <Area
              isAnimationActive={false}
              type="monotone"
              stroke="#328760"
              strokeWidth={2.5}
              fill={"url(#" + id + ")"}
              dataKey="value"
              dot={{ r: 3, fill: "var(--paper)" }}
            />
          </AreaChart>
        </ResponsiveContainer>
      </section>
      <section>
        <Heading>By category</Heading>
        <div className="pie">
          <PieChart width={155} height={180}>
            <Pie
              isAnimationActive={false}
              data={cats}
              dataKey="value"
              innerRadius={49}
              outerRadius={72}
              paddingAngle={2}
              stroke="none"
            >
              {cats.map((c, i) => (
                <Cell key={c.name} fill={colors[i % 7]} />
              ))}
            </Pie>
            {tip}
          </PieChart>
          <div className="grow">
            {cats.map((c, i) => (
              <small key={c.name}>
                <i style={{ background: colors[i % 7] }} />
                {c.name} <b>{money(c.n)}</b>
              </small>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
}

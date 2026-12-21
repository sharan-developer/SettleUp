import {
  ArrowDownLeft,
  ArrowUpRight,
  Wallet,
  ReceiptText,
  Plane,
  House,
  Utensils,
  Users,
  ShoppingBasket,
  Clapperboard,
  Car,
  Layers,
  Sun,
  Moon,
  X,
} from "lucide-react";
import { useEffect, useRef, type ReactNode } from "react";
import { money, cents, sum, date } from "../utils/money";
import type { Bill, Group, User } from "../types";
export function Logo() {
  return (
    <strong className="logo">
      <svg viewBox="0 0 36 36" fill="currentColor">
        <path d="M4 11Q4 3 12 3H32L25 11H13L22 16H10Q4 16 4 11Z" />
        <path d="M32 25Q32 33 24 33H4L11 25H23L14 20H26Q32 20 32 25Z" />
      </svg>
      SettleUp
    </strong>
  );
}
export function Theme({ dark, toggle }: { dark: boolean; toggle: () => void }) {
  return (
    <button aria-label="Toggle theme" className="icon" onClick={toggle}>
      {dark ? <Sun /> : <Moon />}
    </button>
  );
}
export function Avatar({ u }: { u: User }) {
  return u.avatarUrl ? (
    <img
      referrerPolicy="no-referrer"
      className="avatar"
      src={u.avatarUrl}
      alt={u.name}
    />
  ) : (
    <span className={"avatar tint" + (u.id % 5)}>
      {u.name
        .split(" ")
        .map((x) => x[0])
        .slice(0, 2)
        .join("")}
    </span>
  );
}
export function Tile({ name }: { name: string }) {
  const icons: Record<string, typeof Plane> = {
    Trip: Plane,
    Travel: Car,
    Roommates: House,
    Family: House,
    Friends: Users,
    Food: Utensils,
    Groceries: ShoppingBasket,
    Entertainment: Clapperboard,
    Stay: House,
    Rent: House,
  };
  const Icon = icons[name] || Layers;
  return (
    <span
      className={"tile tint" + ((Object.keys(icons).indexOf(name) + 5) % 5)}
    >
      <Icon />
    </span>
  );
}
export function Amount({ v }: { v: string | bigint }) {
  let n = typeof v === "string" ? cents(v) : v;
  return (
    <b className={n < 0 ? "negative" : n > 0 ? "positive" : "muted"}>
      {money(n)}
    </b>
  );
}
export function Modal({
  title,
  close,
  children,
}: {
  title: string;
  close: () => void;
  children: ReactNode;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const d = ref.current!;
    d.showModal();
    return () => d.close();
  }, []);
  return (
    <dialog ref={ref} aria-label={title} onCancel={close}>
      <div className="line">
        <h2>{title}</h2>
        <button className="icon" aria-label="Close" onClick={close}>
          <X />
        </button>
      </div>
      {children}
    </dialog>
  );
}
export function Stats({ groups, uid }: { groups: Group[]; uid: number }) {
  let values = groups.map((g) => cents(g.balances[uid])),
    owed = values.reduce((a, n) => (n > 0 ? a + n : a), 0n),
    owe = values.reduce((a, n) => (n < 0 ? a - n : a), 0n);
  return (
    <div className="stats">
      {["Total balance", "You are owed", "You owe", "Group expenses"].map(
        (title, i) => {
          const Icon = [Wallet, ArrowDownLeft, ArrowUpRight, ReceiptText][i];
          return (
            <section key={title}>
              <span>
                <Icon />
                {title}
              </span>
              <strong
                className={
                  (i === 1 && !owed) || (i === 2 && !owe) ? "zero" : ""
                }
              >
                {money(
                  [
                    owed - owe,
                    owed,
                    owe,
                    sum(groups.flatMap((g) => g.expenses.map((b) => b.amount))),
                  ][i],
                )}
              </strong>
            </section>
          );
        },
      )}
    </div>
  );
}
export const expenses = (groups: Group[]) =>
  groups
    .flatMap((g) => g.expenses)
    .sort((a, b) => b.expenseDate.localeCompare(a.expenseDate) || b.id - a.id);
export function Rows({
  items,
  groups,
  open,
}: {
  items: Bill[];
  groups: Group[];
  open: (b: Bill) => void;
}) {
  return (
    <>
      {items.map((b) => (
        <button className="row" key={b.id} onClick={() => open(b)}>
          <Tile name={b.category} />
          <span className="grow">
            {b.title}
            <small>
              {groups.find((g) => g.id === b.groupId)?.name} · {b.paidBy.name}{" "}
              paid
            </small>
          </span>
          <small className="wide">{date(b.expenseDate)}</small>
          <b>{money(b.amount)}</b>
        </button>
      ))}
      {!items.length && <p>No expenses here yet.</p>}
    </>
  );
}

import { useState, type FormEvent } from "react";
import { today, cents, preview, money, sum } from "../utils/money";
import type { Bill, Data, Group, Transfer } from "../types";
import { Modal, Avatar } from "./ui";
import { api, errorText } from "../services/api";
export type FormState = { kind: string; g?: Group; b?: Bill; t?: Transfer };
export const categories = [
  "Food",
  "Travel",
  "Stay",
  "Rent",
  "Utilities",
  "Groceries",
  "Entertainment",
  "Shopping",
  "Other",
];
const options = (items: string[]) =>
  items.map((x) => <option key={x}>{x}</option>);
const decimal = (s: string) => /^\d{0,17}(\.\d{0,2})?$/.test(s);
export function Forms({
  state,
  data,
  close,
  saved,
}: {
  state: FormState;
  data: Data;
  close: () => void;
  saved: () => Promise<void>;
}) {
  const { kind, g, b, t } = state,
    groups = data.groups.filter((x) => !x.archived);
  const [gid, choose] = useState(g?.id || b?.groupId || groups[0]?.id);
  const group = groups.find((x) => x.id === gid),
    people = group?.members || [];
  const everyone = (g?: Group) =>
    Object.fromEntries((g?.members || []).map((u) => [u.id, "0"]));
  const [parts, set] = useState<Record<number, string>>(() =>
    b
      ? b.splitType === "Percentage"
        ? b.percentages
        : b.splits
      : everyone(group),
  );
  const [mode, split] = useState(b?.splitType || "Equal"),
    [amount, change] = useState(b?.amount || t?.amount || ""),
    [busy, wait] = useState(false),
    [error, warn] = useState(""),
    [key] = useState(() => crypto.randomUUID());
  const shares = preview(amount, mode, parts);
  const valid =
    Object.keys(parts).length > 0 &&
    (mode === "Equal" ||
      sum(Object.values(parts)) ===
        (mode === "Exact" ? cents(amount) : 10000n));
  const path = "/groups/" + gid;
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    let form = Object.fromEntries(new FormData(e.currentTarget));
    wait(true);
    warn("");
    try {
      switch (kind) {
        case "Group":
          await api.request({
            method: g ? "put" : "post",
            url: g ? path : "/groups",
            data: form,
          });
          break;
        case "Member":
          await api.post(path + "/members", form);
          break;
        case "Friend":
          await api.post("/friends", form);
          break;
        case "Profile":
          await api.put("/users/me", form);
          break;
        case "Expense":
          await api.request({
            method: b ? "put" : "post",
            url: b ? "/expenses/" + b.id : path + "/expenses",
            data: {
              ...form,
              amount,
              splitType: mode,
              splits: Object.fromEntries(
                Object.entries(parts).map(([id, v]) => [id, v || "0"]),
              ),
            },
          });
          break;
        case "Settle up":
          if (
            !confirm(
              "Record " +
                money(amount) +
                " as already paid? No money will be transferred.",
            )
          )
            return;
          await api.post("/settlements", {
            ...form,
            amount,
            groupId: gid,
            requestKey: key,
          });
          break;
      }
      await saved();
    } catch (e) {
      warn(errorText(e));
    } finally {
      wait(false);
    }
  }
  const field = (
    <label>
      Amount (₹)
      <input
        required
        inputMode="decimal"
        placeholder="0.00"
        value={amount}
        onChange={(e) => decimal(e.target.value) && change(e.target.value)}
      />
    </label>
  );
  const choices = (sign = 0) =>
    people
      .filter(
        (u) =>
          !sign ||
          (sign < 0
            ? cents(group!.balances[u.id]) < 0
            : cents(group!.balances[u.id]) > 0),
      )
      .map((u) => (
        <option key={u.id} value={u.id}>
          {u.name}
          {sign ? " · " + money(group!.balances[u.id]) : ""}
        </option>
      ));
  const payment = kind === "Settle up",
    expense = kind === "Expense";
  return (
    <Modal
      title={
        payment
          ? kind
          : (b || (kind === "Group" && g) || kind === "Profile"
              ? "Edit "
              : "Add ") + kind
      }
      close={close}
    >
      <form onSubmit={submit}>
        {(expense || payment) && (
          <label>
            Group
            <select
              disabled={!!b}
              value={gid}
              onChange={(e) => {
                choose(+e.target.value);
                set(everyone(groups.find((x) => x.id === +e.target.value)));
                if (payment) change("");
              }}
            >
              {groups.map((x) => (
                <option key={x.id} value={x.id}>
                  {x.name}
                </option>
              ))}
            </select>
          </label>
        )}
        {kind === "Group" && (
          <>
            <label>
              Group name
              <input
                required
                name="name"
                maxLength={90}
                defaultValue={g?.name}
              />
            </label>
            <label>
              Category
              <select name="category" defaultValue={g?.category}>
                {options([
                  "Trip",
                  "Roommates",
                  "Friends",
                  "Family",
                  "Food",
                  "Office",
                  "Other",
                ])}
              </select>
            </label>
            <label>
              Description
              <input
                name="description"
                defaultValue={g?.description}
                maxLength={500}
              />
            </label>
          </>
        )}
        {kind === "Member" && (
          <label>
            Accepted friend
            <select name="email" required>
              <option value="">Choose a friend</option>
              {data.friends
                .filter(
                  (f) =>
                    f.status === "Accepted" &&
                    !people.some((u) => u.id === f.person.id),
                )
                .map((f) => (
                  <option key={f.id} value={f.email}>
                    {f.person.name}
                  </option>
                ))}
            </select>
            <small>Or use Invite link for new members.</small>
          </label>
        )}
        {kind === "Friend" && (
          <label>
            Registered email
            <input name="email" type="email" required />
          </label>
        )}
        {kind === "Profile" && (
          <>
            <label>
              Your name
              <input
                required
                name="name"
                maxLength={80}
                defaultValue={data.user.name}
              />
            </label>
            <label>
              Avatar URL
              <input
                type="url"
                placeholder="https://"
                name="avatarUrl"
                defaultValue={data.user.avatarUrl}
              />
            </label>
          </>
        )}
        {expense && (
          <>
            <label>
              Expense title
              <input
                name="title"
                required
                maxLength={100}
                placeholder="Dinner at the beach"
                defaultValue={b?.title}
              />
            </label>
            <div className="pair">
              {field}
              <label>
                Category
                <select name="category" defaultValue={b?.category}>
                  {options(categories)}
                </select>
              </label>
            </div>
            <div className="pair">
              <label>
                Paid by
                <select
                  name="paidBy"
                  key={gid}
                  defaultValue={b?.paidBy.id || data.user.id}
                >
                  {choices()}
                </select>
              </label>
              <label>
                Date
                <input
                  name="expenseDate"
                  type="date"
                  required
                  defaultValue={b?.expenseDate || today()}
                  max={today()}
                />
              </label>
            </div>
            <label>
              Split method
              <select
                value={mode}
                onChange={(e) => {
                  split(e.target.value);
                  set(everyone(group));
                }}
              >
                {options(["Equal", "Exact", "Percentage"])}
              </select>
            </label>
            <div>
              <small>
                Participants ·{" "}
                {mode === "Percentage" ? "enter %" : "share in ₹"}
              </small>
              {people.map((u) => (
                <div key={u.id} className="row">
                  <label className="flex items-center grow">
                    <input
                      type="checkbox"
                      checked={u.id in parts}
                      onChange={(e) => {
                        let next = { ...parts };
                        if (e.target.checked) next[u.id] = "0";
                        else delete next[u.id];
                        set(next);
                      }}
                    />
                    {u.name}
                  </label>
                  {u.id in parts && (
                    <>
                      {mode !== "Equal" && (
                        <input
                          aria-label={u.name + " share"}
                          className="share"
                          inputMode="decimal"
                          value={parts[u.id]}
                          onChange={(e) =>
                            decimal(e.target.value) &&
                            set({ ...parts, [u.id]: e.target.value })
                          }
                        />
                      )}
                      <b>{money(shares[u.id])}</b>
                    </>
                  )}
                </div>
              ))}
              {!valid && (
                <small className="negative">
                  Select participants and allocate{" "}
                  {mode === "Percentage" ? "100%" : "the full amount"}.
                </small>
              )}
            </div>
          </>
        )}
        {payment && (
          <>
            <p>
              Record a payment you sent or received. SettleUp does not transfer
              funds.
            </p>
            <div className="pair" key={gid}>
              <label>
                Sender
                <select
                  name="sender"
                  required
                  defaultValue={t?.sender || data.user.id}
                >
                  {choices(-1)}
                </select>
              </label>
              <label>
                Receiver
                <select
                  name="receiver"
                  required
                  defaultValue={t?.receiver || data.user.id}
                >
                  {choices(1)}
                </select>
              </label>
            </div>
            {field}
            <div className="pair">
              <label>
                Payment date
                <input
                  name="settlementDate"
                  type="date"
                  required
                  max={today()}
                  defaultValue={today()}
                />
              </label>
              <label>
                Method
                <select name="paymentMethod">
                  {options(["UPI", "Cash", "Bank transfer", "Other"])}
                </select>
              </label>
            </div>
          </>
        )}
        {(expense || payment) && (
          <label>
            Notes (optional)
            <input name="notes" defaultValue={b?.notes} maxLength={600} />
          </label>
        )}
        {error && <p role="alert">{error}</p>}
        <button
          disabled={
            busy ||
            (expense && !valid) ||
            ((payment || expense) && cents(amount) <= 0)
          }
          className="primary"
        >
          {payment
            ? "Record payment"
            : kind === "Friend"
              ? "Send request"
              : "Save"}
        </button>
        {b && (
          <button
            type="button"
            className="negative"
            onClick={async () => {
              if (confirm("Delete this expense?"))
                try {
                  await api.delete("/expenses/" + b.id);
                  await saved();
                } catch (e) {
                  warn(errorText(e));
                }
            }}
          >
            Delete expense
          </button>
        )}
      </form>
    </Modal>
  );
}

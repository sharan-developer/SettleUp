import { useState, type ReactNode } from "react";
import { useLocation, useNavigate, NavLink } from "react-router-dom";
import {
  LayoutDashboard,
  Users,
  ReceiptText,
  Contact,
  ArrowLeftRight,
  ChartNoAxesCombined,
  Activity,
  Settings,
  PanelLeft,
  Search,
  Bell,
  Plus,
  LogOut,
  Download,
  ArrowRight,
  Link2,
  Trash2,
} from "lucide-react";
import { motion } from "framer-motion";
import type { Bill, Data, Group, Transfer } from "../types";
import { api, errorText } from "../services/api";
import {
  Logo,
  Avatar,
  Modal,
  Theme,
  Stats,
  Rows,
  Tile,
  expenses,
  Amount,
} from "../components/ui";
import { Charts, totals } from "../components/Charts";
import { Forms, type FormState } from "../components/Forms";
import { money, sum, cents, date } from "../utils/money";
const pages = [
  "Overview",
  "My Groups",
  "All Expenses",
  "Friends",
  "Settlements",
  "Analytics",
  "Activity",
  "Settings",
];
const paths = [
  "/",
  "/groups",
  "/expenses",
  "/friends",
  "/settlements",
  "/analytics",
  "/activity",
  "/settings",
];
const icons = [
  LayoutDashboard,
  Users,
  ReceiptText,
  Contact,
  ArrowLeftRight,
  ChartNoAxesCombined,
  Activity,
  Settings,
];
export function Dashboard({
  data,
  refresh,
  logout,
  dark,
  toggle,
}: {
  data: Data;
  refresh: () => Promise<void>;
  logout: () => void;
  dark: boolean;
  toggle: () => void;
}) {
  const { user, groups, friends, notifications } = data,
    uid = user.id;
  const { pathname, hash } = useLocation(),
    go = useNavigate();
  const [drawer, slide] = useState(false),
    [compact, collapse] = useState(localStorage.compact === "true"),
    [form, open] = useState<FormState>(),
    [tab, select] = useState("Expenses"),
    [q, search] = useState(""),
    [message, toast] = useState(""),
    [link, invite] = useState(""),
    [inbox, show] = useState(false);
  const active = groups.filter((x) => !x.archived),
    g = groups.find((x) => pathname === "/groups/" + x.id),
    scope = g ? [g] : active;
  const index = g ? 1 : Math.max(0, paths.indexOf(pathname)),
    home = index === 0 && !q;
  const matches = (s: string) =>
    s.toLowerCase().includes(q.trim().toLowerCase());
  function tell(s: string) {
    toast(s);
    setTimeout(() => toast(""), 3500);
  }
  async function act(fn: () => Promise<unknown>, question?: string) {
    if (question && !confirm(question)) return;
    try {
      await fn();
      await refresh();
      tell("Changes saved");
    } catch (e) {
      tell(errorText(e));
    }
  }
  function groupPage(x: Group) {
    select("Expenses");
    search("");
    go("/groups/" + x.id);
  }
  function edit(b: Bill) {
    const x = groups.find((a) => a.id === b.groupId)!;
    if (x.archived) {
      tell("Archived group · read only");
      return;
    }
    open({ kind: "Expense", b, g: x });
  }
  function add() {
    open(active.length ? { kind: "Expense", g } : { kind: "Group" });
  }
  const canPay = (t: Transfer) => t.sender === uid || t.receiver === uid;
  function settle(x?: Group, t?: Transfer) {
    const item = x || active.find((a) => a.plan.suggestions.some(canPay));
    if (!item || !cents(item.balances[uid])) {
      tell("You have no open balance here");
      return;
    }
    open({
      kind: "Settle up",
      g: item,
      t: t || item.plan.suggestions.find(canPay),
    });
  }
  const sidebar = (
    <>
      <Logo />
      {paths.map((p, i) => {
        const Icon = icons[i];
        return (
          <NavLink
            title={pages[i]}
            key={p}
            to={p}
            onClick={() => {
              slide(false);
              search("");
              select("Expenses");
            }}
          >
            <Icon />
            <span>{pages[i]}</span>
          </NavLink>
        );
      })}
      <button
        className="profile"
        onClick={() => {
          go("/settings");
          search("");
          slide(false);
        }}
      >
        <Avatar u={user} />
        <span>
          {user.name}
          <small>{data.email}</small>
        </span>
      </button>
    </>
  );
  function groupList(list: Group[]) {
    return (
      <section>
        <h2>{list === active ? "Active groups" : "Groups"}</h2>
        {list.map((x) => (
          <button key={x.id} className="row" onClick={() => groupPage(x)}>
            <Tile name={x.category} />
            <span className="grow">
              {x.name}
              <small>
                {x.archived
                  ? "Archived"
                  : x.members.length + " members · " + x.category}
              </small>
            </span>
            <Amount v={x.balances[uid]} />
          </button>
        ))}
        {!list.length && <p>No matching groups.</p>}
        <button className="positive" onClick={() => open({ kind: "Group" })}>
          <Plus /> New group
        </button>
      </section>
    );
  }
  function transfers(x: Group, original = false) {
    const items = original ? x.plan.original : x.plan.suggestions;
    const name = (id: number) =>
      id === uid
        ? "You"
        : x.members.find((u) => u.id === id)?.name || "Former member";
    return (
      <div key={x.id}>
        {!g && <h3>{x.name}</h3>}
        {items.map((t, i) => (
          <div className="row" key={i}>
            <span className="grow">
              {name(t.sender)} → {name(t.receiver)}
            </span>
            <b>{money(t.amount)}</b>
            {!original && canPay(t) && (
              <button className="outline" onClick={() => settle(x, t)}>
                Settle up
              </button>
            )}
          </div>
        ))}
        {!items.length && <p>All settled.</p>}
      </div>
    );
  }
  function history(list: Group[]) {
    const rows = list
      .flatMap((x) => x.payments.map((p) => ({ ...p, group: x.name })))
      .sort((a, b) => b.settlementDate.localeCompare(a.settlementDate));
    return (
      <section>
        <h2>Settlement history</h2>
        {rows.map((p) => (
          <div key={p.id} className="row">
            <span className="grow">
              {p.sender.name} → {p.receiver.name}
              <small>
                {p.group} · {date(p.settlementDate)} · {p.paymentMethod}{" "}
                {p.notes}
              </small>
            </span>
            <b>{money(p.amount)}</b>
          </div>
        ))}
        {!rows.length && <p>No payments recorded.</p>}
      </section>
    );
  }
  const timeline = (
    <section>
      <h2>Activity timeline</h2>
      {(g ? [g] : groups)
        .flatMap((x) => x.activities.map((a) => ({ ...a, group: x.name })))
        .sort((a, b) => b.id - a.id)
        .map((a) => (
          <div className="row" key={a.id}>
            <Activity />
            <span>
              {a.description}
              <small>
                {a.group} · {new Date(a.createdAt).toLocaleString("en-IN")}
              </small>
            </span>
          </div>
        ))}
      {!groups.length && <p>Group updates will appear here.</p>}
    </section>
  );
  const pending = (
    <section>
      <h2>Outstanding settlements</h2>
      {scope.filter((x) => x.plan.suggestions.length).map((x) => transfers(x))}
      {!scope.some((x) => x.plan.suggestions.length) && <p>All settled.</p>}
    </section>
  );
  const contacts = (
    <section>
      <div className="line">
        <h2>Friends</h2>
        <button className="outline" onClick={() => open({ kind: "Friend" })}>
          <Plus /> Add friend
        </button>
      </div>
      {friends
        .filter((f) => matches(f.person.name + " " + f.email))
        .map((f) => (
          <div className="row" key={f.id}>
            <Avatar u={f.person} />
            <span className="grow">
              {f.person.name}
              <small>
                {f.email} · {f.status}
              </small>
            </span>
            {f.incoming && f.status === "Pending" && (
              <button onClick={() => act(() => api.put("/friends/" + f.id))}>
                Accept
              </button>
            )}
            <button
              aria-label="Remove friend"
              onClick={() =>
                act(
                  () => api.delete("/friends/" + f.id),
                  "Remove this connection?",
                )
              }
            >
              <Trash2 />
            </button>
          </div>
        ))}
      {!friends.length && <p>Invite a friend by their registered email.</p>}
    </section>
  );
  let content: ReactNode;
  if (q)
    content = (
      <>
        {groupList(groups.filter((x) => matches(x.name)))}
        <section>
          <h2>Expenses</h2>
          <Rows
            items={expenses(groups).filter((b) =>
              matches(
                b.title +
                  " " +
                  b.category +
                  " " +
                  b.paidBy.name +
                  " " +
                  b.notes,
              ),
            )}
            groups={groups}
            open={edit}
          />
        </section>
        {contacts}
      </>
    );
  else if (g) {
    const owner = g.owner === uid && !g.archived,
      path = "/groups/" + g.id;
    content = (
      <>
        <div className="line">
          <p>
            {g.category} · {g.members.length} members · INR {g.description}{" "}
            {g.archived && " · Archived"}
          </p>
          {owner && (
            <div className="actions">
              <button onClick={() => open({ kind: "Group", g })}>
                Edit group
              </button>
              <button
                onClick={() =>
                  act(() => api.delete(path), "Archive this group permanently?")
                }
              >
                Archive
              </button>
            </div>
          )}
        </div>
        <div className="tabs">
          {[
            "Expenses",
            "Members",
            "Balances",
            "Simplify debts",
            "History",
            "Analytics",
            "Activity",
          ].map((x) => (
            <button
              className={tab === x ? "active" : ""}
              key={x}
              onClick={() => select(x)}
            >
              {x}
            </button>
          ))}
        </div>
        {tab === "Expenses" && <Explore list={scope} edit={edit} />}
        {(tab === "Members" || tab === "Balances") && (
          <section>
            {owner && (
              <div className="actions">
                <button
                  className="outline"
                  onClick={() => open({ kind: "Member", g })}
                >
                  <Plus /> Add member
                </button>
                <button
                  onClick={async () => {
                    try {
                      invite(
                        location.origin +
                          "/#join/" +
                          (await api.post(path + "/invitations")).data,
                      );
                    } catch (e) {
                      tell(errorText(e));
                    }
                  }}
                >
                  <Link2 /> Invite link
                </button>
              </div>
            )}
            {g.members.map((u) => (
              <div className="row" key={u.id}>
                <Avatar u={u} />
                <span className="grow">
                  {u.name}
                  <small>{u.id === g.owner ? "Owner" : "Member"}</small>
                </span>
                <Amount v={g.balances[u.id]} />
                {owner && u.id !== uid && (
                  <button
                    aria-label="Remove member"
                    onClick={() =>
                      act(
                        () => api.delete(path + "/members/" + u.id),
                        "Remove member?",
                      )
                    }
                  >
                    <Trash2 />
                  </button>
                )}
              </div>
            ))}
          </section>
        )}
        {tab === "Simplify debts" && (
          <>
            <section>
              <h2>
                {g.plan.method} · {g.plan.reduced} fewer transactions
              </h2>
              {transfers(g)}
            </section>
            <section>
              <h2>Original obligations</h2>
              <p>Repayments appear as reverse obligations.</p>
              {transfers(g, true)}
            </section>
          </>
        )}
        {tab === "History" && history(scope)}
        {tab === "Analytics" && <Explore list={scope} analytics edit={edit} />}
        {tab === "Activity" && timeline}
      </>
    );
  } else if (home)
    content = (
      <>
        <Stats groups={active} uid={uid} />
        <Charts items={expenses(active)} />
        <div className="columns">
          <section>
            <div className="line">
              <h2>Recent expenses</h2>
              <button className="positive" onClick={() => go("/expenses")}>
                View all <ArrowRight />
              </button>
            </div>
            <Rows
              items={expenses(active).slice(0, 5)}
              groups={active}
              open={edit}
            />
          </section>
          {groupList(active)}
        </div>
        {pending}
      </>
    );
  else if (index === 1) content = groupList(groups);
  else if (index === 2 || index === 5)
    content = (
      <Explore key={index} list={groups} analytics={index === 5} edit={edit} />
    );
  else if (index === 3) content = contacts;
  else if (index === 4)
    content = (
      <>
        {pending}
        {history(groups)}
      </>
    );
  else if (index === 6) content = timeline;
  else
    content = (
      <section>
        <div className="row">
          <Avatar u={user} />
          <span className="grow">
            {user.name}
            <small>{data.email} · INR</small>
          </span>
          <button className="outline" onClick={() => open({ kind: "Profile" })}>
            Edit profile
          </button>
        </div>
        <div className="row">
          Dark mode <Theme dark={dark} toggle={toggle} />
        </div>
        <button className="negative" onClick={logout}>
          <LogOut /> Log out
        </button>
      </section>
    );
  return (
    <div className={"shell " + (compact ? "compact" : "")}>
      <aside>{sidebar}</aside>
      {drawer && (
        <Modal title="Navigation" close={() => slide(false)}>
          <aside>{sidebar}</aside>
        </Modal>
      )}
      <main>
        <header>
          <button
            className="icon"
            aria-label="Toggle navigation"
            onClick={() => {
              if (innerWidth <= 800) slide(true);
              else {
                localStorage.compact = String(!compact);
                collapse(!compact);
              }
            }}
          >
            <PanelLeft />
          </button>
          <label className="search">
            <Search />
            <input
              type="search"
              aria-label="Search"
              placeholder="Search expenses, groups, friends"
              value={q}
              onChange={(e) => search(e.target.value)}
            />
          </label>
          <Theme dark={dark} toggle={toggle} />
          <button
            aria-label="Notifications"
            className={
              "icon " + (notifications.some((n) => !n.read) ? "unread" : "")
            }
            onClick={() => show(true)}
          >
            <Bell />
          </button>
          <Avatar u={user} />
        </header>
        <motion.div
          className="workspace"
          key={pathname}
          initial={{ opacity: 0, y: 4 }}
          animate={{ opacity: 1, y: 0 }}
        >
          <div className="line heading">
            <div>
              <h1>
                {q
                  ? "Search results"
                  : g?.name ||
                    (home
                      ? "Welcome back, " + user.name.split(" ")[0]
                      : pages[index])}
              </h1>
              {home && <small>Here’s your shared spending at a glance.</small>}
            </div>
            {!g?.archived && (
              <div className="actions">
                <button className="outline" onClick={() => settle(g)}>
                  <ArrowLeftRight /> Settle up
                </button>
                <button className="primary" onClick={add}>
                  <Plus /> {active.length ? "Add expense" : "Create group"}
                </button>
              </div>
            )}
          </div>
          {content}
        </motion.div>
      </main>
      {form && (
        <Forms
          state={form}
          data={data}
          close={() => open(undefined)}
          saved={async () => {
            open(undefined);
            tell("Saved");
            await refresh();
          }}
        />
      )}
      {link && (
        <Modal title="Single-use invite · 7 days" close={() => invite("")}>
          <input readOnly value={link} onFocus={(e) => e.target.select()} />
          <button
            onClick={() =>
              navigator.clipboard.writeText(link).then(() => invite(""))
            }
          >
            Copy link
          </button>
        </Modal>
      )}
      {/^#join\/[a-f0-9-]{36}$/i.test(hash) && (
        <Modal title="Join this group?" close={() => go("/")}>
          <button
            className="primary"
            onClick={() =>
              act(async () => {
                const r = await api.post("/invitations/" + hash.slice(6));
                go("/groups/" + r.data);
              })
            }
          >
            Accept invitation
          </button>
        </Modal>
      )}
      {inbox && (
        <Modal title="Notifications" close={() => show(false)}>
          <button
            onClick={() =>
              act(async () => {
                await api.put("/notifications");
                show(false);
              })
            }
          >
            Mark all read
          </button>
          {notifications.map((n) => (
            <div key={n.id} className={"row " + (n.read ? "muted" : "")}>
              {n.message}
            </div>
          ))}
          {!notifications.length && <p>No notifications yet.</p>}
        </Modal>
      )}
      {message && (
        <div role="status" className="toast">
          {message}
        </div>
      )}
    </div>
  );
}
function Explore({
  list,
  analytics,
  edit,
}: {
  list: Group[];
  analytics?: boolean;
  edit: (b: Bill) => void;
}) {
  const [id, group] = useState(list.length === 1 ? String(list[0].id) : ""),
    [from, start] = useState(""),
    [to, end] = useState(""),
    [cat, filter] = useState(""),
    [sort, order] = useState("Newest");
  const groups = list.filter((x) => !id || +id === x.id),
    within = (s: string) => (!from || s >= from) && (!to || s <= to);
  let items = expenses(groups).filter(
    (b) => within(b.expenseDate) && (!cat || cat === b.category),
  );
  if (sort === "Largest")
    items.sort((a, b) => (cents(a.amount) > cents(b.amount) ? -1 : 1));
  if (sort === "Oldest") items.reverse();
  let payments = groups
    .flatMap((x) => x.payments)
    .filter((p) => within(p.settlementDate));
  const params = new URLSearchParams();
  if (id) params.set("groupId", id);
  if (from) params.set("from", from);
  if (to) params.set("to", to);
  return (
    <>
      <section>
        <div className="filters">
          {list.length > 1 && (
            <label>
              Group
              <select value={id} onChange={(e) => group(e.target.value)}>
                <option value="">All groups</option>
                {list.map((x) => (
                  <option key={x.id} value={x.id}>
                    {x.name}
                  </option>
                ))}
              </select>
            </label>
          )}
          <label>
            From
            <input
              type="date"
              value={from}
              onChange={(e) => start(e.target.value)}
            />
          </label>
          <label>
            To
            <input
              type="date"
              value={to}
              onChange={(e) => end(e.target.value)}
            />
          </label>
          {analytics ? (
            <a className="outline" href={"/api/analytics/export?" + params}>
              <Download /> CSV
            </a>
          ) : (
            <>
              <label>
                Category
                <select value={cat} onChange={(e) => filter(e.target.value)}>
                  <option value="">All categories</option>
                  {Array.from(
                    new Set(expenses(list).map((b) => b.category)),
                  ).map((x) => (
                    <option key={x}>{x}</option>
                  ))}
                </select>
              </label>
              <label>
                Sort
                <select onChange={(e) => order(e.target.value)}>
                  <option>Newest</option>
                  <option>Oldest</option>
                  <option>Largest</option>
                </select>
              </label>
            </>
          )}
        </div>
        <h2>
          {items.length} expenses · {money(sum(items.map((b) => b.amount)))}
        </h2>
        {analytics ? (
          <p>
            {payments.length} repayments ·{" "}
            {money(sum(payments.map((p) => p.amount)))}
          </p>
        ) : (
          <Rows items={items} groups={groups} open={edit} />
        )}
      </section>
      {analytics && (
        <>
          <Charts items={items} />
          <div className="columns">
            {["By group", "Paid by member"].map((title, i) => (
              <section key={title}>
                <h2>{title}</h2>
                {totals(items, (b) =>
                  i
                    ? b.paidBy.name
                    : list.find((x) => x.id === b.groupId)!.name,
                ).map((r) => (
                  <div className="row" key={r.name}>
                    <span className="grow">{r.name}</span>
                    {money(r.n)}
                  </div>
                ))}
              </section>
            ))}
          </div>
        </>
      )}
    </>
  );
}

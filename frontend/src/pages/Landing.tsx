import { useState, useEffect } from "react";
import {
  ArrowRight,
  Play,
  Plus,
  ArrowLeftRight,
  Users,
  ReceiptText,
  LayoutDashboard,
  ChartNoAxesCombined,
  Wallet,
  Eye,
  EyeOff,
} from "lucide-react";
import { motion } from "framer-motion";
import { api, errorText } from "../services/api";
import {
  Logo,
  Stats,
  Theme,
  Rows,
  expenses,
  Modal,
  Tile,
  Amount,
} from "../components/ui";
import { Charts } from "../components/Charts";
import type { Group } from "../types";
export function Landing({
  done,
  dark,
  toggle,
}: {
  done: () => Promise<void>;
  dark: boolean;
  toggle: () => void;
}) {
  const [auth, set] = useState(
      location.hash.startsWith("#join/") ? "login" : "",
    ),
    [show, visible] = useState(false),
    [error, warn] = useState(""),
    [busy, wait] = useState(false),
    [groups, load] = useState<Group[]>([]),
    [tab, page] = useState(0),
    [enabled, enable] = useState(false);
  useEffect(() => {
    api
      .get("/auth/preview")
      .then((r) => {
        load(r.data);
        enable(r.headers["x-demo-enabled"] === "true");
      })
      .catch(() => warn("Start the API to load the demo preview."));
  }, []);
  async function enter(mode: string, data?: FormData) {
    wait(true);
    warn("");
    try {
      await api.get("/auth/csrf");
      await api.post("/auth/" + mode, data ? Object.fromEntries(data) : {});
      await done();
    } catch (e) {
      warn(errorText(e));
    } finally {
      wait(false);
    }
  }
  const demo = () => (enabled ? enter("demo") : set("register"));
  const signup = auth === "register";
  const links = ["Overview", "My Groups", "All Expenses", "Analytics"];
  return (
    <div className="landing">
      <header>
        <Logo />
        <nav>
          <a href="#features">Features</a>
          <a href="#how">How it works</a>
        </nav>
        <div className="flex items-center gap-2">
          <Theme dark={dark} toggle={toggle} />
          <button onClick={() => set("login")}>Log in</button>
          <button className="primary wide" onClick={() => set("register")}>
            Get Started <ArrowRight />
          </button>
        </div>
      </header>
      <main className="hero">
        <motion.div
          initial={{ opacity: 0, y: 10 }}
          animate={{ opacity: 1, y: 0 }}
        >
          <h1>
            Split expenses.
            <br />
            <em>Not friendships.</em>
          </h1>
          <p>
            Track shared expenses, see who owes what, and settle up
            <br className="wide" /> with friends, flatmates, and travel groups.
          </p>
          <div className="actions">
            <button className="primary" onClick={() => set("register")}>
              Get Started <ArrowRight />
            </button>
            <button
              className="outline"
              disabled={busy}
              onClick={() =>
                enabled
                  ? demo()
                  : document.getElementById("sample")?.scrollIntoView()
              }
            >
              <Play /> Try Demo
            </button>
          </div>
          {error && !auth && <p role="alert">{error}</p>}
        </motion.div>
        <div className="frame" id="sample" aria-label="Demo snapshot">
          <div className="preview">
            <aside>
              <Logo />
              {links.map((l, i) => {
                let Icon = [
                  LayoutDashboard,
                  Users,
                  ReceiptText,
                  ChartNoAxesCombined,
                ][i];
                return (
                  <button
                    className={tab === i ? "active" : ""}
                    onClick={() => page(i)}
                    key={l}
                  >
                    <Icon />
                    {l}
                  </button>
                );
              })}
            </aside>
            <div className="sample">
              <div className="line">
                <h2>{tab ? links[tab] : "Welcome back, Arjun"}</h2>
                <button className="primary" onClick={demo}>
                  <Plus /> Add expense
                </button>
              </div>
              {groups.length ? (
                <>
                  {!tab && <Stats groups={groups} uid={1} />}
                  {tab === 1 ? (
                    <section>
                      {groups.map((g) => (
                        <button className="row" onClick={demo} key={g.id}>
                          <Tile name={g.category} />
                          {g.name}
                          <div className="grow" />
                          <Amount v={g.balances[1]} />
                        </button>
                      ))}
                    </section>
                  ) : tab === 2 ? (
                    <Rows
                      items={expenses(groups).slice(0, 4)}
                      groups={groups}
                      open={demo}
                    />
                  ) : (
                    <Charts sample items={expenses(groups)} />
                  )}
                </>
              ) : (
                <div className="skeleton" />
              )}
            </div>
          </div>
        </div>
      </main>
      <div
        id="features"
        className="features"
        role="region"
        aria-label="Features"
      >
        {["Flexible splits", "Clear balances", "Simpler repayments"].map(
          (x, i) => {
            const I = [ReceiptText, Wallet, ArrowLeftRight][i];
            return (
              <article key={x}>
                <I />
                <h3>{x}</h3>
                <p>
                  {
                    [
                      "Split equally, enter exact shares, or choose percentages.",
                      "See what you owe and what comes back to you across groups.",
                      "Combine debts and record full or partial payments.",
                    ][i]
                  }
                </p>
              </article>
            );
          },
        )}
      </div>
      <div id="how" role="region" aria-label="How it works">
        <h2>How it works</h2>
        <p>
          Create a group &nbsp; → &nbsp; Add shared costs &nbsp; → &nbsp; Record
          repayments
        </p>
        <button className="primary" onClick={() => set("register")}>
          Create your account <ArrowRight />
        </button>
      </div>
      <footer>
        <Logo />
        <small>© 2026 SettleUp</small>
      </footer>
      {auth && (
        <Modal
          title={signup ? "Create your account" : "Welcome back"}
          close={() => {
            set("");
            warn("");
          }}
        >
          <form
            onSubmit={(e) => {
              e.preventDefault();
              enter(auth, new FormData(e.currentTarget));
            }}
          >
            {signup && (
              <label>
                Name
                <input required name="name" maxLength={80} />
              </label>
            )}
            <label>
              Email
              <input name="email" type="email" required autoComplete="email" />
            </label>
            <label>
              Password
              <div className="relative">
                <input
                  name="password"
                  type={show ? "text" : "password"}
                  autoComplete={signup ? "new-password" : "current-password"}
                  minLength={8}
                  maxLength={64}
                  required
                  placeholder="At least 8 characters"
                />
                <button
                  type="button"
                  className="icon reveal"
                  aria-label="Toggle password"
                  onClick={() => visible(!show)}
                >
                  {show ? <EyeOff /> : <Eye />}
                </button>
              </div>
            </label>
            {error && <p role="alert">{error}</p>}
            <button disabled={busy} className="primary">
              {signup ? "Create account" : "Log in"}
            </button>
            <button
              type="button"
              onClick={() => {
                set(signup ? "login" : "register");
                warn("");
              }}
            >
              {signup ? "Already registered? Log in" : "Create an account"}
            </button>
          </form>
        </Modal>
      )}
    </div>
  );
}

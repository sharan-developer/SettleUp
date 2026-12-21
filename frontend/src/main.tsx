import { useCallback, useEffect, useRef, useState } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import { Client } from "@stomp/stompjs";
import { api, snapshot } from "./services/api";
import type { Data } from "./types";
import { Dashboard } from "./pages/Dashboard";
import { Landing } from "./pages/Landing";
import "@fontsource-variable/inter";
import "./style.css";
function App() {
  const [data, set] = useState<Data | null>(),
    [dark, theme] = useState(localStorage.theme === "dark");
  const version = useRef(0);
  const refresh = useCallback(async () => {
    const i = ++version.current;
    const d = await snapshot();
    if (i === version.current) set(d);
  }, []);
  useEffect(() => {
    api
      .get("/auth/csrf")
      .then(() => {
        if (document.cookie.includes("settleup_present=1")) return refresh();
        set(null);
      })
      .catch(() => set(null));
  }, [refresh]);
  const uid = data?.user.id;
  useEffect(() => {
    if (!uid) return;
    document.cookie =
      "settleup_present=1; Max-Age=1209600; SameSite=Strict; Path=/";
    const sync = () =>
      refresh().catch((e) => {
        if ([401, 403].includes(e.response?.status)) set(null);
      });
    const client = new Client({
      brokerURL:
        (location.protocol === "https:" ? "wss://" : "ws://") +
        location.host +
        "/ws",
      onConnect: () => {
        client.subscribe("/user/queue/updates", sync);
        sync();
      },
      reconnectDelay: 5000,
    });
    client.activate();
    const timer = setInterval(sync, 600000);
    window.addEventListener("focus", sync);
    return () => {
      void client.deactivate();
      clearInterval(timer);
      window.removeEventListener("focus", sync);
    };
  }, [uid, refresh]);
  useEffect(() => {
    document.documentElement.classList.toggle("dark", dark);
    localStorage.theme = dark ? "dark" : "light";
  }, [dark]);
  const props = { dark, toggle: () => theme(!dark) };
  return data === undefined ? (
    <div className="skeleton" />
  ) : data ? (
    <Dashboard
      {...props}
      data={data}
      refresh={refresh}
      logout={async () => {
        await api.post("/auth/logout");
        version.current++;
        document.cookie = "settleup_present=; Max-Age=0; Path=/";
        location.assign("/");
      }}
    />
  ) : (
    <Landing {...props} done={refresh} />
  );
}
createRoot(document.getElementById("root")!).render(
  <BrowserRouter>
    <App />
  </BrowserRouter>,
);

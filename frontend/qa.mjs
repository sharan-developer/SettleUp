import { chromium } from "playwright";
import AxeBuilder from "@axe-core/playwright";
const browser = await chromium.launch({ channel: "chrome", headless: true });
try {
  const context = await browser.newContext(),
    p = await context.newPage();
  p.setDefaultTimeout(5500);
  p.on("pageerror", (e) => console.log("error", e.message));
  p.on("response", (r) => {
    if (r.status() >= 400) console.log(r.status(), r.url());
  });
  p.on("websocket", (ws) =>
    ws.on("framereceived", (e) =>
      console.log("ws", String(e.payload).slice(0, 12)),
    ),
  );
  async function check(name, width) {
    await p.setViewportSize({ width, height: 900 });
    await p.waitForTimeout(450);
    const w = await p.evaluate(() => document.documentElement.scrollWidth);
    if (w > width) console.log("overflow", name, w, width);
    await p.screenshot({ path: "../.local/" + name + width + ".png" });
    if (width === 1440) {
      const r = await new AxeBuilder({ page: p }).analyze();
      console.log(
        name,
        r.violations.map((v) => v.id + ":" + v.nodes[0].target),
      );
    }
  }
  await p.goto("http://localhost:5173/");
  await p.getByText("Total balance").waitFor();
  for (const w of [375, 768, 1440]) await check("landing", w);
  await p.getByText("Try Demo").click();
  await p.locator(".workspace").waitFor();
  for (const [i, name] of [
    "overview",
    "groups",
    "expenses",
    "friends",
    "settlements",
    "analytics",
    "activity",
    "settings",
  ].entries()) {
    await p.setViewportSize({ width: 1440, height: 900 });
    await p.locator("aside a").nth(i).click();
    await check(name, 1440);
    await check(name, 375);
  }
  await p.setViewportSize({ width: 1440, height: 900 });
  await p.locator("aside a").nth(1).click();
  await p.getByText("Goa Trip", { exact: false }).first().click();
  for (const tab of [
    "Members",
    "Balances",
    "Simplify debts",
    "History",
    "Analytics",
    "Activity",
    "Expenses",
  ]) {
    await p.locator(".tabs").getByText(tab).click();
    await check(tab, 1440);
  }
  await p.getByText("Add expense").click();
  await check("modal", 375);
  await p.keyboard.press("Escape");
  await p.getByLabel("Toggle theme").click();
  await check("dark", 375);
  await p.getByLabel("Toggle navigation").click();
  await p.locator("dialog a").last().click();
  await p.getByText("Log out").click();
  await p.getByText("Try Demo").waitFor();
  console.log("PASS navigation and logout");
} finally {
  await browser.close();
}

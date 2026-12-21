import { chromium } from "playwright";
const browser = await chromium.launch({ channel: "chrome" });
try {
  const context = await browser.newContext(),
    p = await context.newPage();
  p.setDefaultTimeout(6000);
  p.on("pageerror", (e) => console.log(e.message));
  p.on("response", (r) => {
    if (r.status() >= 400) console.log(r.status(), r.url());
  });
  let updates = 0;
  p.on("websocket", (s) =>
    s.on("framereceived", (e) => {
      if (String(e.payload).includes("reload")) updates++;
    }),
  );
  p.on("dialog", (d) => d.accept());
  await p.goto("http://localhost:5173");
  const click = (text) => p.getByText(text, { exact: true }).first().click();
  await click("Try Demo");
  await p.locator(".workspace").waitFor();
  await click("Add expense");
  const modal = p.locator("dialog");
  const title = "QA meal " + Date.now();
  await modal.locator("[name=title]").fill(title);
  await modal.getByPlaceholder("0.00").fill("100.01");
  await click("Save");
  await p.getByText(title).first().click();
  await modal.getByLabel("Split method").selectOption("Percentage");
  for (const input of await modal.locator(".share").all())
    await input.fill("25");
  await click("Save");
  await modal.waitFor({ state: "hidden" });
  await p.getByText(title).first().click();
  await modal.getByLabel("Split method").selectOption("Exact");
  const inputs = await modal.locator(".share").all();
  for (const [i, input] of inputs.entries())
    await input.fill(i ? "25" : "25.01");
  await click("Save");
  await modal.waitFor({ state: "hidden" });
  await p.getByText(title).first().click();
  await click("Delete expense");
  await modal.waitFor({ state: "hidden" });
  await p.getByText(title).waitFor({ state: "hidden" });
  if (!updates) throw Error("No STOMP updates");
  console.log("PASS create, percentage, exact, delete, STOMP", updates);
  await p.reload();
  await p.locator(".workspace").waitFor();
  await click("Settings");
  await click("Log out");
  await p.getByText("Try Demo").waitFor();
  console.log("PASS persistent session, logout");
} finally {
  await browser.close();
}

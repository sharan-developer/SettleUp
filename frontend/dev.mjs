const url = "http://localhost:5173/";
async function alreadyRunning() {
  try {
    const response = await fetch(url, {
      redirect: "error",
      signal: AbortSignal.timeout(2000),
    });
    const html = await response.text();
    return response.ok && html.includes("<title>SettleUp") && html.includes("/@vite/client");
  } catch {
    return false;
  }
}

if (process.argv.length === 2 && await alreadyRunning()) {
  console.log("SettleUp is already running at " + url);
} else {
  await import("./node_modules/vite/bin/vite.js");
}

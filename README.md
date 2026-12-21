# SettleUp

SettleUp tracks shared costs in Indian rupees. Group members can split bills, see balances, simplify debts and record repayments. A payment entry is a record of a transfer the parties already made. The app has no bank or UPI integration.

## Open the local demo,
km k
Visit [SettleUp](http://localhost:5173) and select **Try Demo**. The seeded login is `arjun@settleup.test` with password `GoaDemo!2026`. This shared account is for synthetic data only. Its changes persist in MySQL. Demo seeding runs only with the demo profile and an empty users table. The landing dashboard is a fixed snapshot exported from the seeded MySQL API. Authenticated screens load live data.

[Swagger UI](http://localhost:8080/swagger-ui/index.html) and [OpenAPI JSON](http://localhost:8080/v3/api-docs) are served by Spring Boot.

### Restart in this workspace

Use two PowerShell windows after stopping existing copies or after a reboot. The ignored local environment file and database have already been provisioned on this computer. Java 21 is installed inside the workspace because the system default was Java 17. The local MySQL 8.0.46 process binds to 127.0.0.1 on 3307 and stores data under `.local/mysql`. The existing Windows MySQL80 service on 3306 was left alone. The launcher restarts the isolated database when needed.

```powershell
Set-Location C:\hcl\SettleUp
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 -Demo
```

```powershell
Set-Location C:\hcl\SettleUp\frontend
npm.cmd run dev
```

Use localhost for the browser URL. The configured allowed origin matches that hostname. Vite proxies /api and /ws to port 8080. Stop foreground servers with Ctrl+C. Tests can run while the app is open.

### Fresh machine

Install a JDK 21 and set JAVA_HOME. Install Node.js with npm for Vite tooling (tested with Node 26). Maven Wrapper downloads Maven 3.9.11. Use a dedicated development database. Do not copy the local data directory, generated secrets or the local JDK to source control.

1. In a fresh checkout, run `Copy-Item .env.example .env`. Keep one unquoted KEY=value per line. The launcher loads these into its process. Supply unique DB_PASSWORD and JWT_SECRET values. To generate each independently in Windows PowerShell, run the following snippet twice.

```powershell
$bytes = New-Object byte[] 48
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

2. For local HTTP only set COOKIE_SECURE=false. Set DB_URL to `jdbc:mysql://localhost:3306/settleup_db`, DB_USERNAME to `settleup`, and FRONTEND_URL to `http://localhost:5173`. Override DEMO_PASSWORD before first seeding if you want different credentials. The demo launcher supplies the public demo password by default.
3. For an installed MySQL 8 server, run database/setup.sql as an administrator. Create a dedicated local account with the password from .env and grant it access to settleup_db for migrations. In MySQL Workbench use the following after replacing the password marker.

```sql
CREATE DATABASE IF NOT EXISTS settleup_db CHARACTER SET utf8mb4;
CREATE USER 'settleup'@'localhost' IDENTIFIED BY '<replace with generated DB_PASSWORD>';
GRANT ALL PRIVILEGES ON settleup_db.* TO 'settleup'@'localhost';
```

   Alternatively, if 3306 is free, run `docker compose up -d --wait mysql` from the project root with the above .env values. This starts only MySQL. The named volume retains data between restarts. Use `docker compose stop` to stop the container.
4. Run `npm.cmd ci --prefix frontend` from the root, then use the two restart commands above. Flyway creates and versions all tables. Hibernate validates the schema. With no demo flag the API uses the normal profile without seeding. Use separate databases for demo and real accounts. Disabling seeding leaves previously created users in place.

## Workflows

- In My Groups, create a group. Under Members add an accepted friend or generate a single-use invitation that expires in seven days. Share it yourself. The recipient opens it, signs in or registers, then accepts. Friends require a registered email and recipient approval.
- Add an expense and select the payer and participants. Amounts have up to two decimal places. Equal, exact and percentage modes show individual shares before saving. Open a row to edit or delete it. A group owner can edit details, remove settled members and archive a fully settled group. Archives are read-only.
- Balances show the net position per group. Green is owed to the member and red is owed by the member. Simplify debts compares the original share obligations, including payments as reverse obligations, with settlement instructions. Only a sender or receiver can record a payment. Review the amount and method before confirming. Both partial and full payments appear in History.
- Search by group, friend, expense title, payer, category or note. Analytics filters by group and inclusive dates. CSV downloads the matching expenses. Settings edits the profile. Theme and sidebar preferences persist per browser.

## Project structure

```text
SettleUp/
  .env.example  .gitignore  docker-compose.yml  run.ps1
  database/setup.sql
  backend/
    pom.xml  mvnw  mvnw.cmd  .mvn/wrapper/
    src/main/java/com/settleup/
      Application.java
      config/       Demo seed and monetary JSON configuration
      controller/   REST endpoints and public demo preview
      dto/ mapper/  Validated records and response mapping
      entity/       JPA tables and relationships
      repository/   Spring Data users and EntityManager queries
      service/      Ledger, debt simplification, groups, users, auth,
                    analytics, invitations, activity and notifications
      security/     JWT filter, CSRF, rate limit and CORS
      websocket/    Private STOMP update signals
      exception/ util/
    src/main/resources/
      application.properties  preview.json
      db/migration/V1__ledger.sql
    src/test/java/com/settleup/
      FinanceTest.java  MySqlTest.java
  frontend/
    package.json  package-lock.json  vite.config.ts  tsconfig.json
    index.html  qa.mjs  ledger-qa.mjs
    src/
      main.tsx  style.css
      components/   Shared UI, Recharts and transaction forms
      pages/        Landing, authenticated layout and routed screens
      services/     Axios, token renewal and API reads
      types/ utils/ Typed responses and integer-paise arithmetic
```

## Ledger and API

Each group uses INR. The schema stores DECIMAL(19,2) and Java uses BigDecimal. Responses encode decimal amounts as strings. The client uses bigint paise and converts values to numbers only for chart coordinates. To split equally or by percentage, round the cumulative allocation in ascending user ID order, then subtract the previous cumulative allocation. This distributes the remainder deterministically and leaves the exact original total.

Net balance equals paid expenses minus shares plus payments sent minus payments received. Every obligation debits and credits the same amount. The simplifier starts with a priority-queue solution. For up to nine nonzero positions it searches for a smaller settlement forest by eliminating debtor or creditor leaves and pruning equivalent amounts and branches with no possible improvement. Larger groups use the greedy result. The original ledger stays intact.

Group writes acquire a pessimistic lock. Settlement requestKey is a unique UUID reused on a retry. Balances are derived from shares and payments. STOMP clients connect at /ws and subscribe to /user/queue/updates. Committed changes send a reload signal to affected accounts. Data reads recheck membership.

All APIs use /api. See Swagger for request shapes. First GET /api/auth/csrf and send the returned token as X-XSRF-TOKEN with the matching cookie on writes. Fetch another token if the cookie changes or disappears. Login and registration issue HttpOnly cookies. The access lifetime is 15 minutes and the rotating refresh lifetime is 14 days. Logout revokes the session. Authentication POST requests are limited to 30 per IP per minute in one process.

## Verification

Use an isolated development database. The MySQL integration tests use real migrations and roll back their test transactions. Without DB_URL the integration suite is skipped. The browser checks require Chrome, the live local demo, and the seeded Goa Trip group. They create, edit and remove a temporary bill. Activity entries and notifications remain visible.

```powershell
Set-Location C:\hcl\SettleUp
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 -Test
Set-Location frontend
npm.cmd run build
npm.cmd test
```

The build runs TypeScript and Vite. The Chrome scripts report navigation, accessibility findings, overflow and live update results and write local screenshots under .local. There is no approved visual regression baseline.

## Deployment considerations

Serve frontend/dist through an HTTPS server with SPA fallback. Proxy /api and the /ws WebSocket upgrade to Spring. Set FRONTEND_URL to the exact HTTPS origin, COOKIE_SECURE=true and a new random JWT_SECRET. Disable the demo profile and use a clean production schema with managed credentials, TLS and backups. Do not publish .env or .local. The demo uses a single JVM, in-memory messaging and per-process throttling. Group reads currently load the full ledger and activity history. Introduce pagination and shared infrastructure before scaling to large histories or multiple instances. Verify proxy IP handling, accessibility with assistive technology and deployment-specific security before public release.

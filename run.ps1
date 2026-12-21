param([switch]$Demo,[switch]$Test)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if (!$Test) {
  $api = $null
  try {
    $api = Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1:8080/api/auth/preview' -TimeoutSec 3 -MaximumRedirection 0 -ErrorAction Stop
  } catch {
    # If the API is offline, continue with normal startup.
  }
  if ($api -and $api.Headers['X-Demo-Enabled'] -in @('true','false')) {
    $runningDemo = $api.Headers['X-Demo-Enabled'] -eq 'true'
    if ($runningDemo -ne [bool]$Demo) {
      throw 'SettleUp is running on port 8080 with a different profile. Stop that instance before switching profiles.'
    }
    Write-Host 'SettleUp API is already running at http://localhost:8080/ - open http://localhost:5173/ for the app.'
    exit 0
  }
}
if (!(Test-Path .env)) { throw 'Create .env following README.md first.' }
foreach ($line in Get-Content .env) {
  if ($line -match '^([A-Z_]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($Matches[1],$Matches[2],'Process')
  }
}
if (!$env:DB_PASSWORD -or $env:JWT_SECRET.Length -lt 32) { throw 'Set DB_PASSWORD and a random JWT_SECRET of at least 32 bytes.' }
if (Test-Path jdk21.0.13_1/bin/java.exe) { $env:JAVA_HOME=(Resolve-Path jdk21.0.13_1).Path }
if ($env:DB_URL -eq 'jdbc:mysql://127.0.0.1:3307/settleup_db' -and (Test-Path .local/mysql)) {
  $dbPath=(Resolve-Path .local/mysql).Path
  if (!(Get-NetTCPConnection -State Listen -LocalPort 3307 -ErrorAction SilentlyContinue)) {
    Start-Process -WindowStyle Hidden -FilePath 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe' -ArgumentList "--no-defaults --datadir=`"$dbPath`" --mysqlx=OFF --bind-address=127.0.0.1 --port=3307"
    Start-Sleep -Seconds 4
  }
}
Set-Location backend
if ($Test) { .\mvnw.cmd test }
elseif ($Demo) {
  if (!$env:DEMO_PASSWORD) { $env:DEMO_PASSWORD='GoaDemo!2026' }
  .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=demo' '-Dspring-boot.run.arguments=--server.address=127.0.0.1'
}
else { .\mvnw.cmd spring-boot:run }
exit $LASTEXITCODE

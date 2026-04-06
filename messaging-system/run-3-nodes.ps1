param(
    [string]$ZkServers = "localhost:2181"
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendPath = Join-Path $repoRoot "backend"
$runtimeDir = Join-Path $repoRoot ".runtime"
$pidFile = Join-Path $runtimeDir "nodes.pid"

if (-not (Test-Path $backendPath)) {
    throw "Backend directory not found: $backendPath"
}

if (-not (Test-Path $runtimeDir)) {
    New-Item -ItemType Directory -Path $runtimeDir | Out-Null
}

$zkUp = Test-NetConnection -ComputerName "localhost" -Port 2181 -WarningAction SilentlyContinue
if (-not $zkUp.TcpTestSucceeded) {
    Write-Host "ZooKeeper is not reachable at localhost:2181" -ForegroundColor Yellow
    Write-Host "Start ZooKeeper first, then rerun this script." -ForegroundColor Yellow
    exit 1
}

$ports = @(8081, 8082, 8083)
$pids = @()

foreach ($port in $ports) {
    $log = Join-Path $runtimeDir ("node{0}.log" -f ($port - 8080))
    $cmd = "set SERVER_PORT=$port && set ZK_SERVERS=$ZkServers && mvn spring-boot:run > `"$log`" 2>&1"

    $proc = Start-Process -FilePath "cmd.exe" `
        -ArgumentList "/c", $cmd `
        -WorkingDirectory $backendPath `
        -PassThru

    $pids += $proc.Id
    Write-Host "Started node on port $port (PID $($proc.Id)) -> $log"
}

$pids -join "," | Set-Content -Path $pidFile -Encoding ASCII
Write-Host "All nodes started. PID file: $pidFile"
Write-Host "To stop: (Get-Content $pidFile -Raw).Split(',') | ForEach-Object { Stop-Process -Id [int]`$_ -Force }"

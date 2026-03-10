param(
    [string]$ProjectRoot = "",
    [string]$DbPassword = "NinZHiYi1599",
    [switch]$Rebuild,
    [switch]$InitDb,
    [switch]$SeedPerf
)

$ErrorActionPreference = "Stop"

function Stop-ByPort([int]$Port) {
    $listeners = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue
    if ($null -eq $listeners) {
        return
    }
    $procIds = $listeners | Select-Object -ExpandProperty OwningProcess -Unique
    foreach ($procId in $procIds) {
        try {
            Stop-Process -Id $procId -Force -ErrorAction Stop
            Write-Output "Stopped process on port $Port (PID=$procId)"
        } catch {
            Write-Warning "Failed to stop PID=$procId on port ${Port}: $($_.Exception.Message)"
        }
    }
}

function Stop-BackendJavaByJar([string]$JarPath) {
    $normalizedJar = $JarPath.Replace('\', '\\')
    $javaProcs = Get-CimInstance Win32_Process -Filter "name='java.exe'" -ErrorAction SilentlyContinue
    foreach ($proc in $javaProcs) {
        $cmd = [string]$proc.CommandLine
        if ([string]::IsNullOrWhiteSpace($cmd)) {
            continue
        }
        if ($cmd -like "*$normalizedJar*") {
            try {
                Stop-Process -Id $proc.ProcessId -Force -ErrorAction Stop
                Write-Output "Stopped backend java process (PID=$($proc.ProcessId))"
            } catch {
                Write-Warning "Failed to stop backend java process PID=$($proc.ProcessId): $($_.Exception.Message)"
            }
        }
    }
}

function Ensure-Tool([string]$ToolName) {
    if (-not (Get-Command $ToolName -ErrorAction SilentlyContinue)) {
        throw "Tool not found: $ToolName"
    }
}

function Test-BootFatJar([string]$JarPath) {
    if (!(Test-Path $JarPath)) {
        return $false
    }
    try {
        $entries = & jar tf $JarPath
        if ($LASTEXITCODE -ne 0) {
            return $false
        }
        return [bool]($entries | Select-String -Pattern '^BOOT-INF/lib/' -SimpleMatch:$false)
    } catch {
        return $false
    }
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$resolvedProjectRoot = $ProjectRoot
if ([string]::IsNullOrWhiteSpace($resolvedProjectRoot)) {
    $resolvedProjectRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $scriptDir))
}

$backendDir = Join-Path $resolvedProjectRoot "backend"
$frontendDir = Join-Path $resolvedProjectRoot "frontend"
$logsDir = Join-Path $resolvedProjectRoot "deploy\windows\logs"
$mysqlExe = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"

if (!(Test-Path $backendDir)) { throw "Backend directory not found: $backendDir" }
if (!(Test-Path $frontendDir)) { throw "Frontend directory not found: $frontendDir" }

New-Item -ItemType Directory -Force -Path $logsDir | Out-Null

Ensure-Tool "java"
Ensure-Tool "jar"
Ensure-Tool "npm.cmd"

Stop-ByPort 8080
Stop-ByPort 5173

if ($InitDb) {
    Write-Output "Initializing database..."
    & (Join-Path $scriptDir "init-db.ps1") -MySqlExe $mysqlExe -Password $DbPassword
}

if ($SeedPerf) {
    Write-Output "Seeding performance data..."
    & (Join-Path $scriptDir "seed-perf.ps1") -MySqlExe $mysqlExe -Password $DbPassword
}

$jarPath = Join-Path $backendDir "target\backend-0.0.1-SNAPSHOT.jar"
$needBuild = $Rebuild -or !(Test-Path $jarPath) -or -not (Test-BootFatJar $jarPath)
if ($needBuild) {
    Stop-BackendJavaByJar $jarPath
    Write-Output "Building backend..."
    Push-Location $backendDir
    try {
        & .\mvnw.cmd -q -DskipTests package
    } finally {
        Pop-Location
    }
}
if (!(Test-Path $jarPath)) {
    throw "Backend jar not found after build: $jarPath"
}
if (-not (Test-BootFatJar $jarPath)) {
    throw "Backend jar is not a Spring Boot fat jar: $jarPath. Please close java processes and rerun with -Rebuild."
}

if ($Rebuild) {
    Write-Output "Building frontend..."
    Push-Location $frontendDir
    try {
        & npm.cmd run build
    } finally {
        Pop-Location
    }
}

$ts = Get-Date -Format "yyyyMMdd_HHmmss"
$backendOut = Join-Path $logsDir ("backend_" + $ts + ".out.log")
$backendErr = Join-Path $logsDir ("backend_" + $ts + ".err.log")
$frontendOut = Join-Path $logsDir ("frontend_" + $ts + ".out.log")
$frontendErr = Join-Path $logsDir ("frontend_" + $ts + ".err.log")

$backendArgs = @(
    "-jar"
    "`"$jarPath`""
    "--spring.profiles.active=dev"
    "--spring.datasource.password=$DbPassword"
    "--spring.sql.init.mode=never"
)
$backendProc = Start-Process -FilePath "java" -ArgumentList $backendArgs -WorkingDirectory $backendDir `
    -RedirectStandardOutput $backendOut -RedirectStandardError $backendErr -PassThru

$frontendArgs = @(
    "/c"
    "npm run dev -- --host 127.0.0.1 --port 5173"
)
$frontendProc = Start-Process -FilePath "cmd.exe" -ArgumentList $frontendArgs -WorkingDirectory $frontendDir `
    -RedirectStandardOutput $frontendOut -RedirectStandardError $frontendErr -PassThru

Start-Sleep -Seconds 6

$backendListen = Get-NetTCPConnection -State Listen -LocalPort 8080 -ErrorAction SilentlyContinue
$frontendListen = Get-NetTCPConnection -State Listen -LocalPort 5173 -ErrorAction SilentlyContinue

Write-Output ""
Write-Output "=== Startup Result ==="
Write-Output ("Backend PID: " + $backendProc.Id)
Write-Output ("Frontend PID: " + $frontendProc.Id)
Write-Output ("Backend log: " + $backendOut)
Write-Output ("Backend err: " + $backendErr)
Write-Output ("Frontend log: " + $frontendOut)
Write-Output ("Frontend err: " + $frontendErr)

if ($backendListen) {
    Write-Output "Backend is listening on 8080"
} else {
    Write-Warning "Backend is not listening on 8080. Check log."
}

if ($frontendListen) {
    Write-Output "Frontend is listening on 5173"
} else {
    Write-Warning "Frontend is not listening on 5173. Check log."
}

Write-Output ("Project Root: " + $resolvedProjectRoot)
Write-Output "Frontend URL: http://127.0.0.1:5173"

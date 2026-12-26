[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [switch]$StopApp,
    [string]$MySqlService = 'MySQL-Restored',
    [string]$MySqlExe = (Join-Path $env:LOCALAPPDATA 'Programs\MySQL-8.0.46\bin\mysqld.exe'),
    [string]$MySqlConfig = (Join-Path $env:LOCALAPPDATA 'RestoredDatabases\MySQL\my.ini'),
    [string]$KeycloakHome = 'D:\FA\keycloak-26.4.7\keycloak-26.4.7'
)
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$run = Join-Path $root '.releaseguard-run'
$stateFile = Join-Path $run 'processes.json'
New-Item -ItemType Directory -Path $run -Force | Out-Null
$managed = @()
if (Test-Path -LiteralPath $stateFile) {
    $managed = @(Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json)
}
function Save-ProcessState {
    ConvertTo-Json -InputObject @($managed) -Depth 4 | Set-Content -LiteralPath $stateFile -Encoding UTF8
}
function Test-ManagedProcess($entry) {
    if (!$entry -or !$entry.pid -or !$entry.started) { return $false }
    $process = Get-Process -Id $entry.pid -ErrorAction SilentlyContinue
    return $null -ne $process -and $process.StartTime.ToUniversalTime().Ticks.ToString() -eq $entry.started
}
if ($StopApp) {
    # Infrastructure is left running, including services reused from another session.
    foreach ($entry in @($managed | Where-Object { $_.kind -eq 'app' })) {
        if (Test-ManagedProcess $entry) {
            & taskkill.exe /PID $entry.pid /T /F | Out-Null
        }
    }
    $managed = @($managed | Where-Object { $_.kind -ne 'app' -and (Test-ManagedProcess $_) })
    Save-ProcessState
    Write-Host 'ReleaseGuard application processes stopped. Infrastructure remains running.'
    return
}
$envFile = Join-Path $root '.env'
if (!(Test-Path -LiteralPath $envFile)) { throw 'Missing .env. Copy .env.example and configure local connections first.' }
foreach ($line in Get-Content -LiteralPath $envFile -Encoding UTF8) {
    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') {
        $key = $Matches[1]; $value = $Matches[2].Trim()
        if ($value.Length -ge 2 -and (($value[0] -eq '"' -and $value[-1] -eq '"') -or ($value[0] -eq "'" -and $value[-1] -eq "'"))) {
            $value = $value.Substring(1, $value.Length - 2)
        }
        [Environment]::SetEnvironmentVariable($key, $value, 'Process')
    }
}
foreach ($key in @('DB_USERNAME','DB_PASSWORD','RABBIT_USERNAME','RABBIT_PASSWORD')) {
    if (![Environment]::GetEnvironmentVariable($key, 'Process')) { throw "Missing $key in .env." }
}
if (!$env:KEYCLOAK_ISSUER_URI) { $env:KEYCLOAK_ISSUER_URI = 'http://localhost:8080/realms/releaseguard' }
if (!$env:EUREKA_INSTANCE_PREFER_IP_ADDRESS) { $env:EUREKA_INSTANCE_PREFER_IP_ADDRESS = 'true' }
if (!$env:EUREKA_INSTANCE_IP_ADDRESS) { $env:EUREKA_INSTANCE_IP_ADDRESS = '127.0.0.1' }
if (!$env:EVALUATION_DB_URL) { $env:EVALUATION_DB_URL = 'jdbc:mysql://localhost:3306/releaseguard_evaluation?serverTimezone=UTC' }
if (!$env:RABBIT_HOST) { $env:RABBIT_HOST = '127.0.0.1' }
if (!$env:RABBIT_PORT) { $env:RABBIT_PORT = '5672' }
if (!$env:RABBIT_VHOST) { $env:RABBIT_VHOST = '/' }

function Test-LocalPort([int]$Port) {
    foreach ($address in @([System.Net.IPAddress]::Loopback, [System.Net.IPAddress]::IPv6Loopback)) {
        $client = [System.Net.Sockets.TcpClient]::new($address.AddressFamily)
        try {
            $task = $client.ConnectAsync($address, $Port)
            if ($task.Wait(1000) -and $client.Connected) { return $true }
        } catch { } finally { $client.Dispose() }
    }
    return $false
}
function Wait-LocalPort([int]$Port, [int]$Seconds = 180) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-LocalPort $Port) { return }
        Start-Sleep -Seconds 2
    }
    throw "Port $Port did not become available. Check $run logs."
}
function Start-ManagedProcess([string]$Name, [string]$Exe, [string]$Arguments, [string]$Kind) {
    $process = Start-Process -FilePath $Exe -ArgumentList $Arguments -WorkingDirectory $root -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $run "$Name.out.log") -RedirectStandardError (Join-Path $run "$Name.err.log")
    $script:managed = @($managed | Where-Object { Test-ManagedProcess $_ }) + @(@{
        name = $Name; pid = $process.Id; started = $process.StartTime.ToUniversalTime().Ticks.ToString(); kind = $Kind
    })
    Save-ProcessState
    Write-Host "Started $Name."
}
function Wait-Http([string]$Url, [int]$Seconds = 180) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 5
            if ($response.StatusCode -eq 200) { return }
        } catch { }
        Start-Sleep -Seconds 2
    }
    throw "Service did not become ready at $Url. Check $run logs."
}
if (!$SkipBuild) {
    Push-Location $root
    try {
        & mvn -f backend/pom.xml -DskipTests package -B -ntp
        if ($LASTEXITCODE -ne 0) { throw 'Maven build failed.' }
    } finally { Pop-Location }
}
if (!(Test-Path -LiteralPath (Join-Path $root 'frontend\node_modules'))) {
    Push-Location (Join-Path $root 'frontend')
    try {
        & npm.cmd ci
        if ($LASTEXITCODE -ne 0) { throw 'npm ci failed.' }
    } finally { Pop-Location }
}
if (!(Test-LocalPort 3306)) {
    if (!(Test-Path -LiteralPath $MySqlExe) -or !(Test-Path -LiteralPath $MySqlConfig)) {
        throw 'Existing MySQL installation or configuration not found. Supply -MySqlExe and -MySqlConfig.'
    }
    $service = Get-Service -Name $MySqlService -ErrorAction SilentlyContinue
    $startConsole = !$service
    if ($service) {
        # Never start a second server against a data directory owned by a running service.
        if ($service.Status -eq 'Stopped') {
            try {
                Start-Service -Name $MySqlService -ErrorAction Stop
                Write-Host "Started Windows service $MySqlService."
            } catch {
                $cause = $_.Exception.GetBaseException()
                if (!($cause -is [System.ComponentModel.Win32Exception]) -or $cause.NativeErrorCode -ne 5) { throw }
                # A non-administrator may not have SERVICE_START permission. Use the same
                # executable and configuration only after checking the service registration.
                $registered = Get-CimInstance Win32_Service -Filter ("Name='" + $MySqlService.Replace("'", "''") + "'")
                $path = $registered.PathName
                $exeMatch = [regex]::Match($path, '^\s*(?:"([^"]+)"|(\S+))')
                $iniMatch = [regex]::Match($path, '--defaults-file=(?:"([^"]+)"|(\S+))', 'IgnoreCase')
                $registeredExe = if ($exeMatch.Groups[1].Success) { $exeMatch.Groups[1].Value } else { $exeMatch.Groups[2].Value }
                $registeredIni = if ($iniMatch.Groups[1].Success) { $iniMatch.Groups[1].Value } else { $iniMatch.Groups[2].Value }
                if (!$exeMatch.Success -or !$iniMatch.Success -or
                    [IO.Path]::GetFullPath($registeredExe) -ne [IO.Path]::GetFullPath($MySqlExe) -or
                    [IO.Path]::GetFullPath($registeredIni) -ne [IO.Path]::GetFullPath($MySqlConfig) -or
                    (Get-Service -Name $MySqlService).Status -ne 'Stopped') {
                    throw "Cannot start $MySqlService without permission. Start the service as administrator."
                }
                Write-Host "No permission to start $MySqlService; using its existing MySQL configuration in console mode."
                $startConsole = $true
            }
        } else {
            Write-Host "Waiting for Windows service $MySqlService."
        }
    }
    if ($startConsole) {
        Start-ManagedProcess 'mysql' $MySqlExe ('--defaults-file="' + $MySqlConfig + '" --console') 'infrastructure'
    }
    Wait-LocalPort 3306
} else { Write-Host 'Reusing MySQL on port 3306.' }
if (!(Test-LocalPort ([int]$env:RABBIT_PORT))) {
    $rabbitScript = Join-Path $root 'backend\scripts\start-rabbitmq-windows.ps1'
    Start-ManagedProcess 'rabbitmq' 'powershell.exe' ('-NoProfile -ExecutionPolicy Bypass -File "' + $rabbitScript + '"') 'infrastructure'
    Wait-LocalPort ([int]$env:RABBIT_PORT)
} else { Write-Host 'Reusing RabbitMQ.' }
if (!(Test-LocalPort 8080)) {
    $kc = Join-Path $KeycloakHome 'bin\kc.bat'
    if (!(Test-Path -LiteralPath $kc)) { throw 'Existing Keycloak installation not found. Supply -KeycloakHome.' }
    Start-ManagedProcess 'keycloak' 'cmd.exe' ('/d /c call "' + $kc + '" start-dev --import-realm') 'infrastructure'
}
Wait-Http 'http://localhost:8080/realms/releaseguard/.well-known/openid-configuration' 240
# Verify the public client without changing an existing realm or its users.
$challenge = 'AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA'
$clientProbe = 'http://localhost:8080/realms/releaseguard/protocol/openid-connect/auth?client_id=releaseguard-web&redirect_uri=http%3A%2F%2Flocalhost%3A4200%2Foverview&response_type=code&scope=openid&code_challenge=' + $challenge + '&code_challenge_method=S256'
try { Invoke-WebRequest -Uri $clientProbe -UseBasicParsing -TimeoutSec 15 | Out-Null }
catch {
    if (!$env:KC_ADMIN_USERNAME) { $env:KC_ADMIN_USERNAME = $env:KC_BOOTSTRAP_ADMIN_USERNAME }
    if (!$env:KC_ADMIN_PASSWORD) { $env:KC_ADMIN_PASSWORD = $env:KC_BOOTSTRAP_ADMIN_PASSWORD }
    if ($env:KC_ADMIN_USERNAME -and $env:KC_ADMIN_PASSWORD) {
        & python (Join-Path $root 'frontend\scripts\configure-keycloak.py')
        if ($LASTEXITCODE -ne 0) { throw 'Keycloak web client configuration failed.' }
    } else {
        throw 'The releaseguard-web client is unavailable. Set KC_ADMIN_USERNAME and KC_ADMIN_PASSWORD in .env, then run frontend/scripts/configure-keycloak.py.'
    }
}
$services = @(
    @{ Name = 'config-service'; Port = 9999 },
    @{ Name = 'discovery-service'; Port = 8761 },
    @{ Name = 'application-service'; Port = 8081 },
    @{ Name = 'release-service'; Port = 8082 },
    @{ Name = 'evaluation-service'; Port = 8083 },
    @{ Name = 'gateway-service'; Port = 8888 }
)
$java = (Get-Command java.exe -ErrorAction Stop).Source
foreach ($service in $services) {
    if (!(Test-LocalPort $service.Port)) {
        $jar = Join-Path $root ("backend\{0}\target\{0}-0.1.0-SNAPSHOT.jar" -f $service.Name)
        if (!(Test-Path -LiteralPath $jar)) { throw "Missing $($service.Name) jar. Run without -SkipBuild." }
        Start-ManagedProcess $service.Name $java ('-jar "' + $jar + '"') 'app'
    } else { Write-Host "Reusing $($service.Name) on port $($service.Port)." }
    Wait-Http ("http://localhost:{0}/actuator/health/liveness" -f $service.Port)
}
if (!(Test-LocalPort 4200)) {
    $frontend = Join-Path $root 'frontend'
    Start-ManagedProcess 'frontend' 'cmd.exe' ('/d /c cd /d "' + $frontend + '" && npm.cmd start') 'app'
}
Wait-Http 'http://localhost:4200' 180
Write-Host 'ReleaseGuard is available at http://localhost:4200'
Write-Host 'Use .\start-releaseguard.ps1 -StopApp to stop application processes started by this script.'

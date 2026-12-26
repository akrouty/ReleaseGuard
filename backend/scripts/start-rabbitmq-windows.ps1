# Start the local Windows broker in this terminal.
param(
    [string]$Installation = (Join-Path $env:LOCALAPPDATA 'Programs\ReleaseGuard-RabbitMQ')
)
$ErrorActionPreference = 'Stop'
$erlang = Join-Path $Installation 'erlang'
$server = Join-Path $Installation 'rabbit\rabbitmq_server-4.4.2\sbin\rabbitmq-server.bat'
$data = Join-Path $Installation 'node-data'
if (!(Test-Path (Join-Path $erlang 'bin\erl.exe')) -or !(Test-Path $server)) {
    throw 'Erlang or RabbitMQ was not found in the installation directory.'
}
if (!(Test-Path $data)) { New-Item -ItemType Directory -Path $data | Out-Null }
$config = Join-Path $data 'rabbitmq.conf'
if (!(Test-Path $config)) {
    Set-Content -LiteralPath $config -Encoding ascii -Value 'listeners.tcp.1 = 127.0.0.1:5672'
}
$env:ERLANG_HOME = $erlang
$env:PATH = (Join-Path $erlang 'bin') + ';' + $env:PATH
$env:RABBITMQ_BASE = $data
$env:RABBITMQ_CONFIG_FILE = Join-Path $data 'rabbitmq'
$env:RABBITMQ_SERVER_ADDITIONAL_ERL_ARGS = '+S 4:4 +A 4'
$env:RABBITMQ_CTL_ERL_ARGS = '+S 2:2'
& $server
exit $LASTEXITCODE
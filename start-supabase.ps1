param([switch]$Tunnel, [switch]$Background)
$ErrorActionPreference = 'Stop'
$backend = Join-Path $PSScriptRoot 'backend'
$jar = Join-Path $backend 'target/smart-parking-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path -LiteralPath $jar)) {
    throw 'Build the backend JAR with Maven before starting PARKOVA.'
}

$start = New-Object System.Diagnostics.ProcessStartInfo
$start.FileName = (Get-Command java.exe -ErrorAction Stop).Source
$start.WorkingDirectory = $backend
$start.UseShellExecute = $false
$start.CreateNoWindow = $true
$start.EnvironmentVariables['SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE'] = '5'
$start.EnvironmentVariables['SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE'] = '1'
$start.Arguments = '-ea -jar target/smart-parking-0.0.1-SNAPSHOT.jar --spring.profiles.active=postgres --server.address=127.0.0.1 --server.port=8081'
if ($Tunnel) {
    $start.Arguments = '-ea -jar target/smart-parking-0.0.1-SNAPSHOT.jar --spring.profiles.active=postgres,showcase --server.address=127.0.0.1 --server.port=8081'
    $start.EnvironmentVariables['PARKING_MEDIA_ROOT'] = (Join-Path $backend 'media')
}

$envFile = Join-Path $PSScriptRoot '.env'
if (Test-Path -LiteralPath $envFile) {
    foreach ($line in [IO.File]::ReadAllLines($envFile)) {
        if ($line -cmatch '^(DB_URL|DB_USER|DB_PASSWORD)=(.*)$') {
            $start.EnvironmentVariables[$Matches[1]] = $Matches[2]
        }
    }
}
foreach ($key in 'DB_URL', 'DB_USER', 'DB_PASSWORD') {
    if (-not $start.EnvironmentVariables[$key]) {
        throw "Set $key in the project .env file and run the launcher again."
    }
}
try {
    $server = [System.Diagnostics.Process]::Start($start)
} finally {
    $start.EnvironmentVariables.Remove('DB_PASSWORD')
}
if ($Background) {
    return $server
}
$server.WaitForExit()
exit $server.ExitCode

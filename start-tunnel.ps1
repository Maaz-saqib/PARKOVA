$ErrorActionPreference = 'Stop'
$cloudflared = Join-Path $PSScriptRoot 'tmp/cloudflared.exe'
if (-not (Test-Path -LiteralPath $cloudflared)) {
    $installed = Get-Command cloudflared.exe -ErrorAction SilentlyContinue
    if (-not $installed) { throw 'Install cloudflared first. See docs/TUNNEL.md.' }
    $cloudflared = $installed.Source
}

$listener = [Net.Sockets.TcpClient]::new()
try {
    $listener.Connect('127.0.0.1', 8081)
    throw 'Port 8081 is already in use. Stop the existing PARKOVA backend before running this launcher.'
} catch [Net.Sockets.SocketException] {
    # Port is available; start our own HTTPS-aware backend.
} finally {
    $listener.Dispose()
}

$server = & (Join-Path $PSScriptRoot 'start-supabase.ps1') -Tunnel -Background
try {
    $ready = $false
    for ($attempt = 0; $attempt -lt 90; $attempt++) {
        if ($server.HasExited) { throw "PARKOVA exited with code $($server.ExitCode). Check the startup output." }
        try {
            $health = Invoke-RestMethod 'http://127.0.0.1:8081/api/ready' -TimeoutSec 5
            if ($health.status -eq 'UP') { $ready = $true; break }
        } catch { }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) { throw 'PARKOVA did not become ready; the tunnel was not started.' }
    Write-Host 'PARKOVA is ready. Open the HTTPS trycloudflare.com address printed below.'
    Write-Host 'Keep this terminal and computer running. Press Ctrl+C to stop sharing.'
    & $cloudflared tunnel --url http://127.0.0.1:8081 --protocol http2 --no-autoupdate
    if ($LASTEXITCODE -ne 0) { throw "Cloudflare Tunnel exited with code $LASTEXITCODE." }
} finally {
    if (-not $server.HasExited) { Stop-Process -Id $server.Id -ErrorAction SilentlyContinue }
}

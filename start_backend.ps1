#requires -Version 5.0
<#
  ElderShield — backend launcher for beta testing on a real phone.

  - Picks up your active LAN IP (the one your phone needs to reach).
  - Starts uvicorn bound to 0.0.0.0 so external devices can connect.
  - Prints a copy-pasteable line for `mobile\local.properties` (only needed
    if you rebuild the APK; the shipped APK already points at this host's
    loopback by default).
  - Optionally starts an ngrok tunnel if `ngrok` is on PATH — paste the
    https URL into local.properties to test from outside your WiFi.

  Usage:
      .\start_backend.ps1
      .\start_backend.ps1 -Port 8000
      .\start_backend.ps1 -Ngrok
#>
param(
    [int] $Port = 8000,
    [switch] $Ngrok
)

$ErrorActionPreference = 'Stop'

# Find our venv python; fall back to system Python.
$pythonCandidates = @(".\.venv\Scripts\python.exe", "python")
$py = $pythonCandidates | Where-Object { Test-Path $_ -ErrorAction SilentlyContinue -or (Get-Command $_ -ErrorAction SilentlyContinue) } | Select-Object -First 1
if (-not $py) { throw "Couldn't find python. Activate your venv first." }

# Detect LAN IP — first non-virtual IPv4 address.
$lanIp = (Get-NetIPAddress -AddressFamily IPv4 -PrefixOrigin Dhcp -ErrorAction SilentlyContinue |
          Where-Object { $_.IPAddress -notlike '169.254.*' } |
          Select-Object -First 1).IPAddress
if (-not $lanIp) {
    $lanIp = (Test-Connection -ComputerName 8.8.8.8 -Count 1 -ErrorAction SilentlyContinue).IPV4Address.IPAddressToString
}

# Kill any prior backend on this port (best-effort).
Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | ForEach-Object {
    try { Stop-Process -Id $_.OwningProcess -Force -ErrorAction Stop; Write-Host "  killed prior process PID $($_.OwningProcess)" }
    catch {}
}
Start-Sleep -Seconds 1

# Clear any stale __pycache__ so new code is picked up.
Get-ChildItem backend\app -Recurse -Filter "__pycache__" -Directory -ErrorAction SilentlyContinue |
    Remove-Item -Recurse -Force -ErrorAction SilentlyContinue

Write-Host "`n=== ElderShield backend ===" -ForegroundColor Cyan
Write-Host "  Port:           $Port"
Write-Host "  LAN IP:         $lanIp"
Write-Host "  URLs:"
Write-Host "    localhost:    http://127.0.0.1:$Port/"
Write-Host "    LAN (phone):  http://$lanIp:$Port/"
Write-Host ""

if ($Ngrok) {
    if (Get-Command ngrok -ErrorAction SilentlyContinue) {
        Write-Host "  Starting ngrok tunnel..." -ForegroundColor Cyan
        Start-Process ngrok -ArgumentList "http",$Port -WindowStyle Minimized
        Start-Sleep -Seconds 3
        try {
            $tunnels = Invoke-RestMethod "http://127.0.0.1:4040/api/tunnels"
            $publicUrl = ($tunnels.tunnels | Where-Object { $_.proto -eq 'https' } | Select-Object -First 1).public_url
            Write-Host "  ngrok URL:    $publicUrl/"
            Write-Host ""
            Write-Host "  >>> If you want to rebuild the APK with this URL, add this to mobile\local.properties:" -ForegroundColor Yellow
            Write-Host "      ELDERSHIELD_BASE_URL_PROD=$publicUrl/" -ForegroundColor Yellow
        } catch {
            Write-Host "  ngrok started, but the local API isn't responding. Check the ngrok window." -ForegroundColor DarkYellow
        }
    } else {
        Write-Host "  ngrok not found on PATH. Install from https://ngrok.com/download" -ForegroundColor DarkYellow
        Write-Host "  Continuing with LAN access only..." -ForegroundColor DarkYellow
    }
    Write-Host ""
}

Write-Host "  To rebuild the APK for a different URL, set in mobile\local.properties:" -ForegroundColor Gray
Write-Host "      ELDERSHIELD_BASE_URL_DEV=http://$lanIp:$Port/" -ForegroundColor Gray
Write-Host "  ...then run .\build_apk.ps1`n" -ForegroundColor Gray

Write-Host "  Tail dev OTPs / reset codes with:" -ForegroundColor Gray
Write-Host "      Get-Content `$env:TEMP\eldershield_backend.err -Wait | Select-String 'DEV '" -ForegroundColor Gray
Write-Host ""

# Foreground run — Ctrl+C kills the server.
$env:PYTHONPATH = (Resolve-Path "backend").Path
Push-Location backend
try {
    & $py -m uvicorn app.main:app --host 0.0.0.0 --port $Port --log-level info
} finally {
    Pop-Location
}

#requires -Version 5.0
<#
  Rebuild the debug APK and copy it to the project root as ElderShield-beta.apk.
  Reads URL config from mobile\local.properties.
#>
param(
    [switch] $Verbose
)
$ErrorActionPreference = 'Stop'

if (-not (Test-Path "_build_env.ps1")) {
    Write-Host "Missing _build_env.ps1 — run from the project root." -ForegroundColor Red
    exit 1
}
. .\_build_env.ps1

Push-Location mobile
try {
    Write-Host "Building debug APK..." -ForegroundColor Cyan
    $out = & gradle ":app:assembleDebug" --console=plain --no-daemon 2>&1
    if ($Verbose) { $out | ForEach-Object { Write-Host $_ } }
    else { $out | Where-Object { $_ -match "^(BUILD |^[we]: |FAILED)" } | Select-Object -Last 5 | ForEach-Object { Write-Host $_ } }
} finally { Pop-Location }

if ($LASTEXITCODE -ne 0) { Write-Host "BUILD FAILED" -ForegroundColor Red; exit 1 }

$src = "mobile\app\build\outputs\apk\debug\app-debug.apk"
$dst = "ElderShield-beta.apk"
Copy-Item $src $dst -Force
$info = Get-Item $dst
Write-Host "`n=== APK READY ===" -ForegroundColor Green
Write-Host "  Path:        $($info.FullName)"
Write-Host "  Size:        $([math]::Round($info.Length/1MB,2)) MB"
Write-Host "  Built:       $($info.LastWriteTime)"
Write-Host "  Application: com.eldershield.ai.debug"
Write-Host "  Version:     0.1.0-beta"
$sha = (Get-FileHash $dst -Algorithm SHA256).Hash
Write-Host "  SHA-256:     $sha"

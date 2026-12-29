$ErrorActionPreference = "Stop"
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
if (-not (Test-Path $adb)) { $adb = (Get-Command adb.exe).Source }
$script = Join-Path $PSScriptRoot 'screen-off.sh'
Write-Host 'Keep this window open during testing. Ctrl+C stops the helper.'
Get-Content -Raw -Path $script | & $adb shell "tr -d '\r' | sh"

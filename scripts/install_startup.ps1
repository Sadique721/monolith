$src = "d:\current using file\Projects\entitykart-monolith\scripts\EntityKartSmsDaemon.vbs"
$startupDir = [Environment]::GetFolderPath('Startup')
$dst = Join-Path $startupDir "EntityKartSmsDaemon.vbs"

Copy-Item -Path $src -Destination $dst -Force
if (Test-Path $dst) {
    Write-Host "SUCCESS: EntityKart SMS Daemon successfully installed to Windows Startup!" -ForegroundColor Green
    Write-Host "Target: $dst" -ForegroundColor Cyan
} else {
    Write-Host "FAILED to copy to Startup." -ForegroundColor Red
}

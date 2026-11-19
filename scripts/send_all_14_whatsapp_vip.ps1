# EntityKart 14 VIP WhatsApp Dispatcher (PowerShell Wrapper)
Write-Host "==========================================================================" -ForegroundColor Cyan
Write-Host "  🛍️ ENTITYKART: DISPATCHING ALL 14 ADVANCE VIP WHATSAPP NOTIFICATIONS" -ForegroundColor Yellow
Write-Host "  Standards: Images 2, 3, 4, 5 Exact VIP Visual Layout" -ForegroundColor Green
Write-Host "==========================================================================" -ForegroundColor Cyan

$scriptPath = Join-Path $PSScriptRoot "send_all_14_whatsapp_vip.py"
python $scriptPath

Set WshShell = CreateObject("WScript.Shell")
WshShell.Run "powershell.exe -ExecutionPolicy Bypass -NoProfile -WindowStyle Hidden -File ""d:\current using file\Projects\entitykart-monolith\scripts\entitykart_sms_daemon.ps1""", 0, False

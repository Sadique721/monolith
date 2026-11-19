# ==============================================================================
# EntityKart Universal Jio SIM Gateway Auto-Connect Daemon
# Automatically starts on Windows boot, monitors USB, Wi-Fi, and Bluetooth,
# and keeps the connection to the phone's Jio SIM gateway permanently active.
# ==============================================================================

$adb = "C:\platform-tools\adb.exe"
$projectRoot = "d:\current using file\Projects\entitykart-monolith"
$logFile = Join-Path $projectRoot "sms_daemon.log"
$envFile = Join-Path $projectRoot ".env"

function Log-Message([string]$msg) {
    $timestamp = (Get-Date).ToString("yyyy-MM-dd HH:mm:ss")
    $entry = "[$timestamp] $msg"
    try {
        Add-Content -Path $logFile -Value $entry -ErrorAction SilentlyContinue
    } catch {}
}

Log-Message "=== EntityKart SMS Gateway Daemon Started ==="

# Read configured IPs from .env if present
$wifiIp = ""
$tailscaleIp = ""
$bluetoothIp = ""

if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        if ($_ -match "^SMS_JIO_WIFI_IP=(.+)$") { $wifiIp = $matches[1].Trim() }
        if ($_ -match "^SMS_JIO_TAILSCALE_IP=(.+)$") { $tailscaleIp = $matches[1].Trim() }
        if ($_ -match "^SMS_JIO_BLUETOOTH_IP=(.+)$") { $bluetoothIp = $matches[1].Trim() }
    }
}

$lastStatus = ""
$lastTcpipSet = $false

while ($true) {
    try {
        if (-not (Test-Path $adb)) {
            Log-Message "[ERROR] adb.exe not found at $adb. Waiting 10s..."
            Start-Sleep -Seconds 10
            continue
        }

        # 1. Query attached devices
        $devicesOutput = & $adb devices 2>$null
        $usbConnected = $devicesOutput | Where-Object { $_ -match "\tdevice" -and $_ -notmatch ":5555" }
        $networkConnected = $devicesOutput | Where-Object { $_ -match ":5555\tdevice" }

        # 2. If USB is connected, automatically prime Wireless ADB port 5555
        if ($usbConnected) {
            if (-not $lastTcpipSet) {
                Log-Message "[USB] Phone detected via USB. Priming Wireless TCP/IP port 5555..."
                & $adb tcpip 5555 2>$null | Out-Null
                $lastTcpipSet = $true
                Log-Message "[USB] Wireless ADB port 5555 activated on phone!"
            }
            if ($lastStatus -ne "USB") {
                Log-Message "[STATUS] Active Transport: USB ADB (Connected)"
                $lastStatus = "USB"
            }
        } else {
            $lastTcpipSet = $false

            # 3. If USB is not connected, attempt Network / Bluetooth / Wi-Fi auto-connect
            if (-not $networkConnected) {
                $connected = $false

                # Check Bluetooth PAN Gateway
                $btAdapters = Get-NetAdapter -ErrorAction SilentlyContinue | Where-Object { $_.InterfaceDescription -like "*Bluetooth*" -and $_.Status -eq "Up" }
                if ($btAdapters) {
                    $btIpFound = ""
                    if ($bluetoothIp -ne "") {
                        $btIpFound = $bluetoothIp
                    } else {
                        # Default Android Bluetooth tethering gateway is 192.168.44.1
                        $btIpFound = "192.168.44.1"
                    }
                    $t = Test-NetConnection -ComputerName $btIpFound -Port 5555 -WarningAction SilentlyContinue
                    if ($t.TcpTestSucceeded) {
                        Log-Message "[BLUETOOTH] Connecting to phone via Bluetooth PAN ($btIpFound:5555)..."
                        & $adb connect "$btIpFound`:5555" 2>$null | Out-Null
                        $connected = $true
                    }
                }

                # Check Wi-Fi LAN
                if (-not $connected -and $wifiIp -ne "") {
                    $t = Test-NetConnection -ComputerName $wifiIp -Port 5555 -WarningAction SilentlyContinue
                    if ($t.TcpTestSucceeded) {
                        Log-Message "[WIFI] Connecting to phone via Wi-Fi ($wifiIp:5555)..."
                        & $adb connect "$wifiIp`:5555" 2>$null | Out-Null
                        $connected = $true
                    }
                }

                # Check Tailscale VPN
                if (-not $connected -and $tailscaleIp -ne "") {
                    $t = Test-NetConnection -ComputerName $tailscaleIp -Port 5555 -WarningAction SilentlyContinue
                    if ($t.TcpTestSucceeded) {
                        Log-Message "[TAILSCALE] Connecting to phone via Tailscale ($tailscaleIp:5555)..."
                        & $adb connect "$tailscaleIp`:5555" 2>$null | Out-Null
                        $connected = $true
                    }
                }

                if (-not $connected -and $lastStatus -ne "OFFLINE") {
                    Log-Message "[STATUS] Waiting for Phone connection (USB, Wi-Fi, or Bluetooth)..."
                    $lastStatus = "OFFLINE"
                }
            } else {
                if ($lastStatus -ne "NETWORK") {
                    Log-Message "[STATUS] Active Transport: Wireless ADB (Connected via Network)"
                    $lastStatus = "NETWORK"
                }
            }
        }
    } catch {
        Log-Message "[EXCEPTION] $($_.Exception.Message)"
    }

    Start-Sleep -Seconds 5
}

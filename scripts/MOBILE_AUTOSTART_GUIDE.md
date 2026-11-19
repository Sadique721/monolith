# 📱 OPPO A78 5G - Permanent Auto-Connect & Jio Free SMS Setup Guide

This guide ensures that your **OPPO A78 5G** phone with **Jio SIM (100 Free SMS/day)** stays permanently connected with your laptop via **USB, Wi-Fi, or Bluetooth** automatically.

---

## ⚡ Step 1: One-Time ColorOS Settings (Takes 30 seconds)

1. Open **Settings** on your OPPO phone.
2. Go to **About Device** -> **Version** -> Tap **Build Number** 7 times (until it says *"You are now in Developer mode!"*).
3. Go back to **Settings** -> **Additional Settings** -> **Developer Options**:
   - ✅ **USB Debugging**: Turn **ON**.
   - ✅ **Disable permission monitoring**: Turn **ON** *(Essential on ColorOS so background ADB taps work without prompt)*.
   - ✅ **Default USB configuration**: Select **File Transfer (MTP)**.
   - ⚠️ *Optional:* If you see **"Auto-disable USB debugging after 10 minutes"**, turn it **OFF**.

---

## 🔵 Step 2: Bluetooth Auto-Connect (Range: 10–15 meters)

Whenever you bring your phone near your laptop, Bluetooth can automatically route SMS without any USB cable:

1. On your OPPO phone:
   - Go to **Settings** -> **Connection & Sharing** -> **Personal Hotspot**.
   - Turn **ON** 👉 **Bluetooth tethering**.
2. On your Laptop:
   - Open **Windows Settings** -> **Bluetooth & Devices**.
   - Pair with **OPPO A78 5G**.
   - Right-click phone -> Connect using -> **Direct Connection / Access Point (PAN)**.
3. Our Windows background daemon (`entitykart_sms_daemon.ps1`) will auto-detect the Bluetooth adapter and lock the connection immediately!

---

## 📶 Step 3: Same Wi-Fi Auto-Connect (Range: 30–50 meters)

1. Connect both Phone and Laptop to the **same Wi-Fi router**.
2. Once connected by USB cable even once, the laptop daemon runs `adb tcpip 5555` automatically.
3. You can then **unplug the USB cable**, and the phone will stay connected wirelessly over Wi-Fi!

---

## 🌐 Step 4: Remote 4G/5G Cellular (Tailscale / Anywhere in the World)

If your mobile is outside using Jio 5G data:
1. Install the free **Tailscale** app from Google Play Store on your OPPO phone.
2. Sign in with your Google account.
3. Copy the phone's Tailscale IP (e.g. `100.85.x.x`).
4. Paste it in EntityKart `.env`:
   ```env
   SMS_JIO_TAILSCALE_IP=100.85.x.x
   ```
5. Done! The server will reach your Jio SIM from anywhere across the globe.

---

## 💻 Laptop Background Daemon Status:
- The daemon file is installed at:
  `C:\Users\MD SADIQUE AMIN\AppData\Roaming\Microsoft\Windows\Start Menu\Programs\Startup\EntityKartSmsDaemon.vbs`
- It runs **silently upon Windows boot** with zero console popups.
- Logs are actively saved to:
  `d:\current using file\Projects\entitykart-monolith\sms_daemon.log`

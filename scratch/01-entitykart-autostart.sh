#!/data/data/com.termux/files/usr/bin/bash
# ==============================================================================
# EntityKart Boot Auto-Starter (Termux:Boot)
# Runs automatically in background whenever Android phone turns on or reboots
# ==============================================================================
export PREFIX="/data/data/com.termux/files/usr"
export HOME="/data/data/com.termux/files/home"
export PATH="$PREFIX/bin:$PATH"

# Wait 5 seconds for system services to settle
sleep 5

# Acquire wake lock to keep services active
termux-wake-lock

# Start MariaDB, Spring Boot, WhatsApp, and Gateway silently
/data/data/com.termux/files/usr/bin/entitykart boot >> "$HOME/entitykart/logs/boot.log" 2>&1

import socket
import os
import subprocess

print("=== PORT PROBE ===")
for port in [3306, 8080, 4200, 3000, 9222]:
    s = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    s.settimeout(1.5)
    res = s.connect_ex(('127.0.0.1', port))
    s.close()
    status = "OPEN" if res == 0 else "CLOSED"
    print(f"Port {port}: {status}")

print("\n=== SYSTEM TOOLS PROBE ===")
for cmd in ["java -version", "node -v", "npm -v", "mysql --version", "git --version"]:
    try:
        out = subprocess.check_output(cmd, shell=True, stderr=subprocess.STDOUT, text=True)
        print(f"{cmd} -> {out.strip().splitlines()[0]}")
    except Exception as e:
        print(f"{cmd} -> FAILED: {e}")

print("\n=== BROWSER AUTOMATION PROBE ===")
chrome_paths = [
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
    os.path.expandvars(r"%LOCALAPPDATA%\Google\Chrome\Application\chrome.exe"),
    r"C:\Program Files\Microsoft\Edge\Application\msedge.exe"
]
for p in chrome_paths:
    exists = os.path.exists(p)
    print(f"Browser path: {p} -> Exists: {exists}")


import subprocess
import sys

sys.stdout.reconfigure(encoding='utf-8', errors='replace')
sys.stderr.reconfigure(encoding='utf-8', errors='replace')

ADB = r"C:\platform-tools\adb.exe"
DEVICE = "192.168.1.35:5555"

def run_termux_cmd(cmd):
    full_cmd = [
        ADB, "-s", DEVICE, "shell",
        f"run-as com.termux /data/data/com.termux/files/usr/bin/bash -c '{cmd}'"
    ]
    res = subprocess.run(full_cmd, capture_output=True, text=True, encoding="utf-8", errors="replace")
    return res.stdout, res.stderr, res.returncode

if __name__ == "__main__":
    c = sys.argv[1] if len(sys.argv) > 1 else "ls -la /data/data/com.termux/files/home/entitykart"
    out, err, code = run_termux_cmd(c)
    print("STDOUT:\n", out)
    if err:
        print("STDERR:\n", err)
    print("EXIT CODE:", code)

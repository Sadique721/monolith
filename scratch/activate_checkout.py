import urllib.request
import json
import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"

req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
tabs = json.loads(req.read().decode("utf-8"))

for t in tabs:
    if "checkout" in t.get("url", ""):
        tid = t["id"]
        print("Found checkout tab:", tid, t["url"])
        try:
            urllib.request.urlopen("http://127.0.0.1:9222/json/activate/" + tid)
            print("Activated checkout tab!")
        except Exception as e:
            print("Activate error:", e)
        break

time.sleep(1)
out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"
out_file = os.path.join(out_dir, "screen_checkout_active_real.png")
subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/screen_chk_real.png"])
subprocess.run([ADB, "pull", "/data/local/tmp/screen_chk_real.png", out_file])
print("Pulled real checkout screen to:", out_file)

import subprocess
import tarfile
import os
import time

ADB = r"C:\platform-tools\adb.exe"
DEVICE = "192.168.1.35:5555"
dist_browser = r"d:\current using file\Projects\entitykart-monolith\frontend\dist\frontend-app\browser"
tar_path = r"d:\current using file\Projects\entitykart-monolith\scratch\browser_dist.tar.gz"

print("1. Packaging frontend...")
with tarfile.open(tar_path, "w:gz") as tar:
    for root, dirs, files in os.walk(dist_browser):
        for file in files:
            full_p = os.path.join(root, file)
            rel_p = os.path.relpath(full_p, dist_browser)
            tar.add(full_p, arcname=rel_p)

print(f"2. Pushing {os.path.getsize(tar_path)/1024:.1f} KB to device...")
subprocess.run([ADB, "-s", DEVICE, "push", tar_path, "/data/local/tmp/browser_dist.tar.gz"], check=True)

print("3. Unpacking into Termux browser directory...")
cmd = "run-as com.termux sh -c 'tar -xzf /data/local/tmp/browser_dist.tar.gz -C /data/data/com.termux/files/home/entitykart/browser && echo FRONTEND_DEPLOY_SUCCESS'"
res = subprocess.run([ADB, "-s", DEVICE, "shell", cmd], capture_output=True, text=True)
print("Output:", res.stdout.strip())

# Clean up /data/local/tmp
subprocess.run([ADB, "-s", DEVICE, "shell", "rm -f /data/local/tmp/browser_dist.tar.gz"])
print("Done!")

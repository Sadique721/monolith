import subprocess
import tarfile
import os
import shutil

ADB = r"C:\platform-tools\adb.exe"
dist_browser = r"d:\current using file\Projects\entitykart-monolith\frontend\dist\frontend-app\browser"
tar_path = r"d:\current using file\Projects\entitykart-monolith\scratch\browser_dist.tar.gz"

print("1. Creating tar.gz of built frontend...")
with tarfile.open(tar_path, "w:gz") as tar:
    for root, dirs, files in os.walk(dist_browser):
        for file in files:
            full_p = os.path.join(root, file)
            rel_p = os.path.relpath(full_p, dist_browser)
            tar.add(full_p, arcname=rel_p)

print(f"Created {tar_path} ({os.path.getsize(tar_path)} bytes)")

print("2. Pushing to device /data/local/tmp/...")
subprocess.run([ADB, "push", tar_path, "/data/local/tmp/browser_dist.tar.gz"], check=True)

print("3. Unpacking into Termux entitykart/browser...")
# We unpack into /data/data/com.termux/files/home/entitykart/browser
unpack_cmd = """
run-as com.termux sh -c '
mkdir -p /data/data/com.termux/files/home/entitykart/browser &&
rm -rf /data/data/com.termux/files/home/entitykart/browser/* &&
cp /data/local/tmp/browser_dist.tar.gz /data/data/com.termux/files/home/entitykart/browser_dist.tar.gz &&
tar -xzf /data/data/com.termux/files/home/entitykart/browser_dist.tar.gz -C /data/data/com.termux/files/home/entitykart/browser &&
rm -f /data/data/com.termux/files/home/entitykart/browser_dist.tar.gz /data/local/tmp/browser_dist.tar.gz &&
ls -la /data/data/com.termux/files/home/entitykart/browser
'
"""
res = subprocess.run([ADB, "shell", unpack_cmd], capture_output=True, text=True)
print("Unpack output:\n", res.stdout)
if res.stderr:
    print("Unpack stderr:\n", res.stderr)

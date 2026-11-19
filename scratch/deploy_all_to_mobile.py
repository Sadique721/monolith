import subprocess
import tarfile
import os
import sys
import time

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
    except Exception:
        pass

ADB_EXE = r"C:\platform-tools\adb.exe"
DEVICE_SERIAL = "192.168.1.35:5555"

def adb_cmd(*args):
    return [ADB_EXE, "-s", DEVICE_SERIAL] + list(args)

dist_browser = r"d:\current using file\Projects\entitykart-monolith\frontend\dist\frontend-app\browser"
backend_jar = r"d:\current using file\Projects\entitykart-monolith\build\libs\entitykart-monolith.jar"
tar_path = r"d:\current using file\Projects\entitykart-monolith\scratch\browser_dist.tar.gz"

print("==================================================")
print(f"[*] ENTITYKART MOBILE DEPLOYMENT SCRIPT (Target: {DEVICE_SERIAL})")
print("==================================================")

if not os.path.exists(dist_browser):
    print(f"[-] Error: Frontend dist directory does not exist: {dist_browser}")
    sys.exit(1)

if not os.path.exists(backend_jar):
    print(f"[-] Error: Backend jar does not exist: {backend_jar}")
    sys.exit(1)

print("\n1. Compressing frontend browser build into tar.gz...")
if os.path.exists(tar_path):
    os.remove(tar_path)

with tarfile.open(tar_path, "w:gz") as tar:
    for root, dirs, files in os.walk(dist_browser):
        for file in files:
            full_p = os.path.join(root, file)
            rel_p = os.path.relpath(full_p, dist_browser)
            tar.add(full_p, arcname=rel_p)

tar_size_kb = os.path.getsize(tar_path) / 1024
print(f"[+] Created {tar_path} ({tar_size_kb:.1f} KB)")

print("\n2. Pushing frontend tarball and backend jar to mobile /data/local/tmp/ via ADB...")
t0 = time.time()
subprocess.run(adb_cmd("push", tar_path, "/data/local/tmp/browser_dist.tar.gz"), check=True)
print(f"[+] Pushed frontend tarball ({time.time() - t0:.1f}s)")

t1 = time.time()
subprocess.run(adb_cmd("push", backend_jar, "/data/local/tmp/entitykart-monolith.jar"), check=True)
print(f"[+] Pushed backend jar ({time.time() - t1:.1f}s)")

print("\n3. Stopping running Termux services...")
stop_cmd = "run-as com.termux /data/data/com.termux/files/usr/bin/entitykart stop"
subprocess.run(adb_cmd("shell", stop_cmd))

print("\n4. Deploying files into Termux EntityKart home directory...")
deploy_cmd = """
run-as com.termux sh -c '
set -e
HOME_DIR=/data/data/com.termux/files/home/entitykart
mkdir -p "$HOME_DIR/browser"
mkdir -p "$HOME_DIR/logs"

# Deploy backend jar
cp -f /data/local/tmp/entitykart-monolith.jar "$HOME_DIR/entitykart-monolith.jar"
chmod 755 "$HOME_DIR/entitykart-monolith.jar"

# Deploy frontend browser
rm -rf "$HOME_DIR/browser/*"
cp -f /data/local/tmp/browser_dist.tar.gz "$HOME_DIR/browser_dist.tar.gz"
tar -xzf "$HOME_DIR/browser_dist.tar.gz" -C "$HOME_DIR/browser"
rm -f "$HOME_DIR/browser_dist.tar.gz"
rm -f /data/local/tmp/browser_dist.tar.gz
rm -f /data/local/tmp/entitykart-monolith.jar

echo "DEPLOY_COMPLETE"
'
"""
res = subprocess.run(adb_cmd("shell", deploy_cmd), capture_output=True, text=True)
print("Deployment output:\n", res.stdout.strip())
if "DEPLOY_COMPLETE" not in res.stdout:
    print("Deployment stderr:\n", res.stderr.strip())

print("\n5. Starting EntityKart services on mobile device...")
start_cmd = "run-as com.termux /data/data/com.termux/files/usr/bin/entitykart restart"
subprocess.run(adb_cmd("shell", start_cmd))

print("\n6. Checking service health...")
time.sleep(8)
status_cmd = "run-as com.termux /data/data/com.termux/files/usr/bin/entitykart status"
res_status = subprocess.run(adb_cmd("shell", status_cmd), capture_output=True, text=True)
print(res_status.stdout)

print("==================================================")
print("[+] DEPLOYMENT FINISHED SUCCESSFULLY!")
print("==================================================")

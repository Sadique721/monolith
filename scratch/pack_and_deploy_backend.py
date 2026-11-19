import subprocess
import os
import sys

ADB = r"C:\platform-tools\adb.exe"
jar_local = r"d:\current using file\Projects\entitykart-monolith\build\libs\entitykart-monolith.jar"
server_local = r"d:\current using file\Projects\entitykart-monolith\whatsapp-service\server.js"

print("1. Pushing backend files to phone /data/local/tmp/...")
subprocess.run([ADB, "push", jar_local, "/data/local/tmp/entitykart-monolith.jar"], check=True)
subprocess.run([ADB, "push", server_local, "/data/local/tmp/server.js"], check=True)
print("Files pushed to /data/local/tmp/ successfully.")

print("2. Deploying files into Termux environment...")
deploy_cmd = """
run-as com.termux sh -c '
echo "--- Updating server.js ---"
cp /data/local/tmp/server.js /data/data/com.termux/files/home/entitykart/whatsapp-service/server.js
chmod 666 /data/data/com.termux/files/home/entitykart/whatsapp-service/server.js

echo "--- Updating entitykart-monolith.jar ---"
cp /data/local/tmp/entitykart-monolith.jar /data/data/com.termux/files/home/entitykart/entitykart-monolith.jar
chmod 755 /data/data/com.termux/files/home/entitykart/entitykart-monolith.jar

echo "--- Cleaning /data/local/tmp ---"
rm -f /data/local/tmp/server.js /data/local/tmp/entitykart-monolith.jar

echo "--- Verifying Files in Termux ---"
ls -la /data/data/com.termux/files/home/entitykart/entitykart-monolith.jar
ls -la /data/data/com.termux/files/home/entitykart/whatsapp-service/server.js

echo "--- Restarting WhatsApp server.js on Termux ---"
pkill -f "node.*server.js" || true
sleep 1
cd /data/data/com.termux/files/home/entitykart/whatsapp-service
nohup node server.js > server.log 2>&1 &
echo "WhatsApp server restarted!"
'
"""
res = subprocess.run([ADB, "shell", deploy_cmd], capture_output=True, text=True)
print("Deploy output:\n", res.stdout)
if res.stderr:
    print("Deploy stderr:\n", res.stderr)

print("3. Checking Termux processes...")
proc_check = subprocess.run([ADB, "shell", "run-as com.termux ps -ef | grep -E 'node|java'"], capture_output=True, text=True)
print(proc_check.stdout)

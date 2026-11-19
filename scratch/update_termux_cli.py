import subprocess

ADB = r"C:\platform-tools\adb.exe"

print("1. Pushing enhanced CLI script to device...")
subprocess.run([ADB, "push", "scratch/entitykart_cli.sh", "/data/local/tmp/entitykart"], check=True)

print("2. Installing to Termux /usr/bin/entitykart...")
cmd = """
run-as com.termux sh -c '
cp /data/local/tmp/entitykart /data/data/com.termux/files/usr/bin/entitykart &&
chmod 755 /data/data/com.termux/files/usr/bin/entitykart &&
echo "alias entitykart=/data/data/com.termux/files/usr/bin/entitykart" > /data/data/com.termux/files/home/.bashrc &&
echo "alias ek=/data/data/com.termux/files/usr/bin/entitykart" >> /data/data/com.termux/files/home/.bashrc &&
ls -la /data/data/com.termux/files/usr/bin/entitykart
'
"""
res = subprocess.run([ADB, "shell", cmd], capture_output=True, text=True)
print("Output:\n", res.stdout)
if res.stderr:
    print("Stderr:\n", res.stderr)
print("Done installing entitykart CLI in Termux!")

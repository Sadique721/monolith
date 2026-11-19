import subprocess

ADB = r"C:\platform-tools\adb.exe"
pic_url = "https://res.cloudinary.com/dcnoffp8x/image/upload/v1789558435/entitykart/avatars/sadique_profile_pic.jpg"

sql = f"UPDATE users SET profile_picurl='{pic_url}' WHERE id=1;"
cmd = f"run-as com.termux /data/data/com.termux/files/usr/bin/mariadb -u root entitykart -e \"{sql}\""

res = subprocess.run([ADB, "shell", cmd], capture_output=True, text=True)
print("Return code:", res.returncode)
print("Stdout:", res.stdout)
print("Stderr:", res.stderr)

# Verify
check_cmd = "run-as com.termux /data/data/com.termux/files/usr/bin/mariadb -u root entitykart -e 'SELECT id, email, profile_picurl FROM users WHERE id=1;'"
res = subprocess.run([ADB, "shell", check_cmd], capture_output=True, text=True)
print("Verification:\n", res.stdout)

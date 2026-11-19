import zipfile
import subprocess
import os
import shutil

JDK_BIN = r"C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot\bin"
JARSIGNER = os.path.join(JDK_BIN, "jarsigner.exe")
KEYSTORE = r"d:\current using file\Mine\Projects\entitykart-monolith\scratch\debug.keystore"
SOURCE_APK = r"d:\current using file\Mine\Projects\entitykart-monolith\scratch\base.apk"
TEMP_APK = r"d:\current using file\Mine\Projects\entitykart-monolith\scratch\temp_unsigned.apk"
FINAL_APK = r"d:\current using file\Mine\Projects\entitykart-monolith\scratch\entitykart_updated.apk"
DIST_DIR = r"d:\current using file\Mine\Projects\entitykart-monolith\frontend\dist\frontend-app\browser"
ADB = r"C:\platform-tools\adb.exe"

print("1. Repackaging APK with updated assets...")
with zipfile.ZipFile(SOURCE_APK, 'r') as zin:
    with zipfile.ZipFile(TEMP_APK, 'w', zipfile.ZIP_DEFLATED) as zout:
        # Copy everything except META-INF and assets
        for item in zin.infolist():
            if item.filename.startswith("META-INF/") or item.filename.startswith("assets/"):
                continue
            zout.writestr(item, zin.read(item.filename))
        
        # Add updated assets
        for root, dirs, files in os.walk(DIST_DIR):
            for file in files:
                full_path = os.path.join(root, file)
                rel_path = os.path.relpath(full_path, DIST_DIR).replace("\\", "/")
                arcname = f"assets/{rel_path}"
                zout.write(full_path, arcname)

print("2. Replacing original APK with repackaged version...")
shutil.move(TEMP_APK, FINAL_APK)

print("3. Signing APK with debug.keystore via jarsigner...")
sign_cmd = [
    JARSIGNER,
    "-keystore", KEYSTORE,
    "-storepass", "android",
    "-keypass", "android",
    "-sigalg", "SHA256withRSA",
    "-digestalg", "SHA-256",
    FINAL_APK,
    "androiddebugkey"
]
res = subprocess.run(sign_cmd, capture_output=True, text=True)
print("Signing result:\n", res.stdout)
if res.stderr:
    print("Signing stderr:\n", res.stderr)

print("4. Installing updated APK to physical device via ADB...")
install_res = subprocess.run([ADB, "install", "-r", FINAL_APK], capture_output=True, text=True)
print("Install output:\n", install_res.stdout)
if install_res.stderr:
    print("Install stderr:\n", install_res.stderr)

print("APK Update and Installation complete!")

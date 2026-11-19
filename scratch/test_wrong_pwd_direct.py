import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"

def run_adb(args):
    cmd = [ADB] + args
    res = subprocess.run(cmd, capture_output=True, text=True)
    return res.stdout

def tap(x, y):
    run_adb(["shell", "input", "tap", str(x), str(y)])
    time.sleep(0.4)

def input_text(txt):
    run_adb(["shell", "input", "text", txt])
    time.sleep(0.4)

def capture(dest_path):
    run_adb(["shell", "screencap", "-p", "/data/local/tmp/screen_tmp.png"])
    run_adb(["pull", "/data/local/tmp/screen_tmp.png", dest_path])
    time.sleep(0.2)

if __name__ == "__main__":
    out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"
    
    print("1. Enter Email: admin@entitykart.com")
    tap(360, 295)
    input_text("admin@entitykart.com")
    
    print("2. Enter Password: wrongpassword123")
    tap(360, 445)
    input_text("wrongpassword123")
    
    print("3. Enter Captcha: PX2TJ")
    tap(360, 900)
    input_text("PX2TJ")
    
    print("4. Tap Sign In button at (360, 1010)")
    tap(360, 1010)
    time.sleep(2.5)
    
    out_file = os.path.join(out_dir, "screen_auth_incorrect_password_result.png")
    capture(out_file)
    print("Done! Captured screenshot to", out_file)

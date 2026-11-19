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
    time.sleep(0.3)

def back():
    run_adb(["shell", "input", "keyevent", "4"])
    time.sleep(0.4)

def delete_chars(n):
    for _ in range(n):
        run_adb(["shell", "input", "keyevent", "67"])
    time.sleep(0.2)

def input_text(txt):
    run_adb(["shell", "input", "text", txt])
    time.sleep(0.3)

def capture(dest_path):
    run_adb(["shell", "screencap", "-p", "/data/local/tmp/screen_tmp.png"])
    run_adb(["pull", "/data/local/tmp/screen_tmp.png", dest_path])
    time.sleep(0.2)

if __name__ == "__main__":
    out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"
    
    print("Step 1: Tap email field and clear it")
    tap(600, 470)
    delete_chars(50)
    print("Step 2: Enter admin@entitykart.com")
    input_text("admin@entitykart.com")
    
    print("Step 3: Tap password field and clear it")
    tap(600, 600)
    delete_chars(30)
    print("Step 4: Enter wrong password")
    input_text("WrongPassword999!")
    
    print("Step 5: Dismiss keyboard")
    back()
    time.sleep(0.5)
    
    print("Step 6: Tap Sign In to Account button at (360, 1230)")
    tap(360, 1230)
    time.sleep(2)
    
    out_file = os.path.join(out_dir, "screen_auth_wrong_pwd_result.png")
    capture(out_file)
    print("Done! Captured screenshot to", out_file)

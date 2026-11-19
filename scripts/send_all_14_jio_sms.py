import subprocess
import time
import urllib.parse
import sys

try:
    sys.stdout.reconfigure(encoding='utf-8')
except Exception:
    pass

ADB = r"C:\platform-tools\adb.exe"
DEVICE = "WS9X6LLJXW7H7TFQ"
TARGET_PHONE = "9318302850"
TAP_X = 659
TAP_Y = 1489

sms_list = [
    {
        "id": 1,
        "name": "VIP Welcome & Activation",
        "text": "🎉 Welcome to EntityKart VIP, Md Sadique Amin! 🌟 Your account is active. Enjoy VIP discounts, express delivery & 1,000+ items. Shop: https://entitykart.com 🛍️"
    },
    {
        "id": 2,
        "name": "Order Placed & Confirmed",
        "text": "🛍️ EntityKart Order Placed: Woohoo! Order #10024 of INR 4999.00 is successfully placed. 📦 Packing with care. Track: https://entitykart.com/orders/10024 🚀"
    },
    {
        "id": 3,
        "name": "Order Shipped in Transit",
        "text": "🚚 EntityKart on the Move: Exciting news! Order #10024 has been SHIPPED. 📦 En route to Kolkata via BlueDart. Track live: https://entitykart.com/orders/10024 💨"
    },
    {
        "id": 4,
        "name": "Security OTP Verification",
        "text": "🔐 EntityKart Security: Your one-time verification code is 849201. Valid for 15 minutes. Do not share this OTP with anyone. Ref: #EK-SEC-8492"
    }
]

def send_sms_adb(item):
    encoded = urllib.parse.quote(item["text"])
    uri = f"sms:{TARGET_PHONE}?body={encoded}"

    # Wake screen & dismiss keyguard
    subprocess.run([ADB, "-s", DEVICE, "shell", "input", "keyevent", "224"], capture_output=True)
    subprocess.run([ADB, "-s", DEVICE, "shell", "wm", "dismiss-keyguard"], capture_output=True)

    # Launch SMS intent
    subprocess.run([ADB, "-s", DEVICE, "shell", "am", "start", "-a", "android.intent.action.SENDTO", "-d", uri], capture_output=True)
    time.sleep(2.0)

    # Tap send button
    subprocess.run([ADB, "-s", DEVICE, "shell", "input", "tap", str(TAP_X), str(TAP_Y)], capture_output=True)
    time.sleep(1.5)

    # Press back
    subprocess.run([ADB, "-s", DEVICE, "shell", "input", "keyevent", "4"], capture_output=True)

def main():
    print("=" * 80)
    print("📲 JIO FREE SIM SMS GATEWAY DISPATCH (via USB ADB)")
    print(f"📱 Target Recipient: +91 {TARGET_PHONE}")
    print(f"🔌 Hardware Device ID: {DEVICE}")
    print("=" * 80)

    for item in sms_list:
        n_id = item["id"]
        name = item["name"]
        print(f"[{n_id}/{len(sms_list)}] Dispatching Jio SIM SMS: {name}...")
        start_t = time.time()
        send_sms_adb(item)
        elapsed = round((time.time() - start_t), 1)
        print(f"     ✅ Dispatched via Jio SIM in {elapsed}s")
        time.sleep(1.0)

    print("\n" + "=" * 80)
    print(f"🏁 JIO SIM SMS DISPATCH COMPLETE! All messages sent to +91 {TARGET_PHONE}")
    print("=" * 80)

if __name__ == "__main__":
    main()

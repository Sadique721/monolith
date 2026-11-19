import subprocess

ADB = r"C:\platform-tools\adb.exe"

sql = """
USE entitykart;
INSERT INTO notifications (user_id, email, subject, message, type, status, is_read, created_at)
VALUES 
(1, 'entitykart@gmail.com', 'Items Left in Your Cart - EntityKart', 'You have items left in your shopping cart. Complete your order now!', 'CART', 'SENT', 0, NOW()),
(1, 'entitykart@gmail.com', 'Price Drop Alert on Wishlist - EntityKart', 'An item on your wishlist is now 20% off for limited time.', 'WISHLIST', 'SENT', 0, NOW()),
(1, 'entitykart@gmail.com', 'System Security Notice - EntityKart', 'New device connection established successfully.', 'SYSTEM', 'SENT', 0, NOW());
"""

cmd = [ADB, "shell", f"run-as com.termux /data/data/com.termux/files/usr/bin/mariadb -u root -e \"{sql}\""]
res = subprocess.run(cmd, capture_output=True, text=True)
print("Result stdout:\n", res.stdout)
if res.stderr:
    print("Result stderr:\n", res.stderr)

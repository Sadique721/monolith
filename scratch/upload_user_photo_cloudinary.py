import urllib.request
import urllib.parse
import json
import base64
import time
import hashlib

cloud_name = "dcnoffp8x"
api_key = "563865189212327"
api_secret = "r4AUWImkWRkvcH3Fn9kDGYK6uEc"

with open("frontend/public/images/profile_sadique.jpg", "rb") as f:
    img_bytes = f.read()

# Cloudinary unsigned or signed upload
timestamp = str(int(time.time()))
folder = "entitykart/avatars"
public_id = "sadique_profile_pic"

to_sign = f"folder={folder}&public_id={public_id}&timestamp={timestamp}{api_secret}"
sig = hashlib.sha1(to_sign.encode("utf-8")).hexdigest()

data = {
    "file": "data:image/jpeg;base64," + base64.b64encode(img_bytes).decode("utf-8"),
    "api_key": api_key,
    "timestamp": timestamp,
    "folder": folder,
    "public_id": public_id,
    "signature": sig
}

post_data = urllib.parse.urlencode(data).encode("utf-8")
req = urllib.request.Request(f"https://api.cloudinary.com/v1_1/{cloud_name}/image/upload", data=post_data)

try:
    with urllib.request.urlopen(req) as resp:
        res = json.loads(resp.read().decode("utf-8"))
        print("Upload success!")
        print("Secure URL:", res.get("secure_url"))
except Exception as e:
    print("Upload error:", e)

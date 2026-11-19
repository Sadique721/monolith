import os
import sys
import json
import ssl
import smtplib
import socket
import urllib.request
import urllib.parse
import urllib.error
import base64
import subprocess
import time
from datetime import datetime

# Set standard output encoding to utf-8 safely
sys.stdout.reconfigure(encoding='utf-8')

print("=" * 70)
print("ENTITYKART DEEP CREDENTIALS ANALYSIS & VERIFICATION SUITE")
print("=" * 70)

results = {}

def record(name, status, message, details=None):
    results[name] = {
        "status": status,
        "message": message,
        "details": details or {}
    }
    status_icon = "[PASS]" if status == "PASS" else ("[WARN]" if status == "WARN" else "[FAIL]")
    print(f"\n{status_icon} {name}")
    print(f"   Summary: {message}")
    if details:
        for k, v in details.items():
            print(f"   - {k}: {v}")

# 1. LOCAL MYSQL DATABASE
print("\n--- 1. Testing Local MySQL Database ---")
try:
    import pymysql
    start = time.time()
    conn = pymysql.connect(
        host="localhost",
        port=3306,
        user="root",
        password="0721",
        database="entitykart",
        connect_timeout=4
    )
    latency_ms = round((time.time() - start) * 1000, 2)
    with conn.cursor() as cursor:
        cursor.execute("SELECT VERSION(), DATABASE();")
        db_ver, db_name = cursor.fetchone()
        cursor.execute("SHOW TABLES;")
        tables = [row[0] for row in cursor.fetchall()]
    conn.close()
    record("Local MySQL (localhost:3306)", "PASS", f"Connected successfully in {latency_ms}ms", {
        "Version": db_ver,
        "Database": db_name,
        "Tables Count": len(tables),
        "Tables Sample": tables[:8] if tables else "No tables yet"
    })
except Exception as e:
    record("Local MySQL (localhost:3306)", "FAIL", str(e))

# 2. REMOTE AIVEN CLOUD MYSQL DATABASE
print("\n--- 2. Testing Remote Aiven Cloud MySQL Database ---")
try:
    import pymysql
    start = time.time()
    ssl_ctx = ssl.create_default_context()
    ssl_ctx.check_hostname = False
    ssl_ctx.verify_mode = ssl.CERT_NONE
    
    conn = pymysql.connect(
        host="entitkart-mdsadiqueamin721786-entitykart.a.aivencloud.com",
        port=20904,
        user="avnadmin",
        password="AVNS_ur8ZC4od2H-2qVUwjtG",
        database="defaultdb",
        ssl=ssl_ctx,
        connect_timeout=8
    )
    latency_ms = round((time.time() - start) * 1000, 2)
    with conn.cursor() as cursor:
        cursor.execute("SELECT VERSION(), DATABASE();")
        db_ver, db_name = cursor.fetchone()
        cursor.execute("SHOW TABLES;")
        tables = [row[0] for row in cursor.fetchall()]
    conn.close()
    record("Remote Aiven MySQL", "PASS", f"Connected successfully over SSL in {latency_ms}ms", {
        "Version": db_ver,
        "Database": db_name,
        "Tables Count": len(tables),
        "Tables Sample": tables[:8] if tables else "Empty database"
    })
except Exception as e:
    record("Remote Aiven MySQL", "FAIL", str(e))

# 3. GMAIL SMTP
print("\n--- 3. Testing Gmail SMTP Credentials ---")
try:
    start = time.time()
    mail_user = "mdsadiqueamin721786@gmail.com"
    mail_pass = "zlduszpdhedzhuza"
    
    server = smtplib.SMTP("smtp.gmail.com", 587, timeout=10)
    server.ehlo()
    server.starttls()
    server.ehlo()
    auth_res = server.login(mail_user, mail_pass)
    server.quit()
    latency_ms = round((time.time() - start) * 1000, 2)
    record("Gmail SMTP (App Password)", "PASS", f"Authenticated successfully in {latency_ms}ms", {
        "User": mail_user,
        "SMTP Response": str(auth_res),
        "Port": "587 (STARTTLS)"
    })
except Exception as e:
    record("Gmail SMTP (App Password)", "FAIL", str(e))

# 4. CLOUDINARY
print("\n--- 4. Testing Cloudinary Credentials ---")
try:
    cloud_name = "dcnoffp8x"
    api_key = "563865189212327"
    api_secret = "r4AUWImkWRkvcH3Fn9kDGYK6uEc"
    
    auth_str = f"{api_key}:{api_secret}"
    b64_auth = base64.b64encode(auth_str.encode()).decode()
    
    headers = {
        "Authorization": f"Basic {b64_auth}"
    }
    
    req = urllib.request.Request(f"https://api.cloudinary.com/v1_1/{cloud_name}/usage", headers=headers)
    with urllib.request.urlopen(req, timeout=10) as response:
        data = json.loads(response.read().decode())
        record("Cloudinary", "PASS", "API credentials valid & authorized", {
            "Plan": data.get("plan"),
            "Storage (Bytes)": data.get("storage", {}).get("usage"),
            "Objects Count": data.get("objects", {}).get("usage"),
            "Bandwidth (Bytes)": data.get("bandwidth", {}).get("usage"),
            "Credits Used %": data.get("credits", {}).get("usage")
        })
except urllib.error.HTTPError as e:
    record("Cloudinary", "FAIL", f"HTTP {e.code}: {e.read().decode()}")
except Exception as e:
    record("Cloudinary", "FAIL", str(e))

# 5. AUTHORIZE.NET SANDBOX
print("\n--- 5. Testing Authorize.Net Sandbox Credentials ---")
try:
    api_login = "89g9AHbvJ"
    tran_key = "3d7G3BsP98qjbJ6r"
    url = "https://apitest.authorize.net/xml/v1/request.api"
    
    payload = {
        "authenticateTestRequest": {
            "merchantAuthentication": {
                "name": api_login,
                "transactionKey": tran_key
            }
        }
    }
    
    data = json.dumps(payload).encode('utf-8')
    req = urllib.request.Request(url, data=data, headers={'Content-Type': 'application/json'})
    
    with urllib.request.urlopen(req, timeout=10) as response:
        raw_res = response.read().decode('utf-8')
        if raw_res.startswith('\ufeff'):
            raw_res = raw_res[1:]
        res_json = json.loads(raw_res)
        result_code = res_json.get("messages", {}).get("resultCode")
        messages = res_json.get("messages", {}).get("message", [])
        msg_text = messages[0].get("text") if messages else "No message"
        msg_code = messages[0].get("code") if messages else ""
        
        if result_code == "Ok":
            record("Authorize.Net (Sandbox)", "PASS", "Merchant authentication succeeded", {
                "Result Code": result_code,
                "Message Code": msg_code,
                "Message Text": msg_text,
                "Environment": "Sandbox (apitest.authorize.net)"
            })
        else:
            record("Authorize.Net (Sandbox)", "FAIL", f"Authentication failed: {msg_text} ({msg_code})")
except Exception as e:
    record("Authorize.Net (Sandbox)", "FAIL", str(e))

# 6. RAZORPAY
print("\n--- 6. Testing Razorpay Credentials ---")
try:
    key_id = "rzp_test_TZszxkeb5GY4IH"
    key_sec = "oiCJWvr3b8yegJhyW0o2s5ks"
    auth_str = f"{key_id}:{key_sec}"
    b64_auth = base64.b64encode(auth_str.encode()).decode()
    
    headers = {"Authorization": f"Basic {b64_auth}"}
    req = urllib.request.Request("https://api.razorpay.com/v1/orders?count=1", headers=headers)
    
    with urllib.request.urlopen(req, timeout=10) as response:
        data = json.loads(response.read().decode())
        record("Razorpay (Test Mode)", "PASS", "Key ID and Secret valid & authorized", {
            "Key ID": key_id,
            "HTTP Status": response.status,
            "Total Existing Orders in Account": data.get("count", 0),
            "Entity": data.get("entity")
        })
except urllib.error.HTTPError as e:
    record("Razorpay (Test Mode)", "FAIL", f"HTTP {e.code}: {e.read().decode()}")
except Exception as e:
    record("Razorpay (Test Mode)", "FAIL", str(e))

# 7. TWILIO SMS
print("\n--- 7. Testing Twilio Credentials ---")
try:
    account_sid = "ACf796fc5ab17dcb19393aa3cbdfd5e03d"
    auth_token = "deb2b26bff9d09740e7d9a35a8d03155"
    phone_num = "+16414546213"
    auth_str = f"{account_sid}:{auth_token}"
    b64_auth = base64.b64encode(auth_str.encode()).decode()
    headers = {"Authorization": f"Basic {b64_auth}"}
    
    url = f"https://api.twilio.com/2010-04-01/Accounts/{account_sid}.json"
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=10) as response:
        data = json.loads(response.read().decode())
        acct_status = data.get("status")
        friendly_name = data.get("friendly_name")
        acct_type = data.get("type")
        
        # Check incoming phone numbers
        num_url = f"https://api.twilio.com/2010-04-01/Accounts/{account_sid}/IncomingPhoneNumbers.json"
        num_req = urllib.request.Request(num_url, headers=headers)
        with urllib.request.urlopen(num_req, timeout=10) as num_res:
            num_data = json.loads(num_res.read().decode())
            numbers = [n.get("phone_number") for n in num_data.get("incoming_phone_numbers", [])]
            
        record("Twilio SMS", "PASS" if acct_status == "active" else "WARN", f"Account status: {acct_status}", {
            "Account Name": friendly_name,
            "Account Type": acct_type,
            "Configured Phone": phone_num,
            "Associated Incoming Numbers": numbers,
            "Phone Number Match": phone_num in numbers
        })
except urllib.error.HTTPError as e:
    record("Twilio SMS", "FAIL", f"HTTP {e.code}: {e.read().decode()}")
except Exception as e:
    record("Twilio SMS", "FAIL", str(e))

# 8. META WHATSAPP CLOUD API
print("\n--- 8. Testing Meta WhatsApp Cloud API Credentials ---")
try:
    phone_id = "1309997955529066"
    token = "EAANtBFZAhwRIBSaZBQqk4blwV8ladAO7pYiDZAcYXYTK7J98Nu2kZAvjrVRLnfpjm3r0Uh3WmLZCb71iP74vWCLy3iHHVLZB1bB1OoqGD60u7GTiX2EOdTsSyOzM1V4pGSNoPGUw8MSqSHZAF0yUlNMebX7qR2cDnwb2w9BeLmqP248fWLCOuZBKVJXXtIQwTZBMVywZDZD"
    version = "v20.0"
    
    url = f"https://graph.facebook.com/{version}/{phone_id}?fields=verified_name,code_verification_status,display_phone_number,quality_rating,name_status"
    headers = {"Authorization": f"Bearer {token}"}
    req = urllib.request.Request(url, headers=headers)
    phone_details = {}
    with urllib.request.urlopen(req, timeout=10) as response:
        phone_details = json.loads(response.read().decode())
    
    debug_url = f"https://graph.facebook.com/debug_token?input_token={token}&access_token={token}"
    debug_req = urllib.request.Request(debug_url)
    token_debug = {}
    try:
        with urllib.request.urlopen(debug_req, timeout=10) as response:
            token_debug = json.loads(response.read().decode()).get("data", {})
    except Exception as d_err:
        token_debug = {"debug_note": str(d_err)}
        
    expires_at = token_debug.get("expires_at", 0)
    is_valid = token_debug.get("is_valid", True)
    expiry_date = datetime.fromtimestamp(expires_at).strftime('%Y-%m-%d %H:%M:%S') if expires_at else "Never (Permanent)"
    
    record("Meta WhatsApp Cloud API", "PASS" if is_valid else "FAIL", "Token valid and phone number accessible", {
        "Verified Name": phone_details.get("verified_name"),
        "Display Phone Number": phone_details.get("display_phone_number"),
        "Quality Rating": phone_details.get("quality_rating"),
        "Code Verification Status": phone_details.get("code_verification_status"),
        "Token Valid": is_valid,
        "Token Expiry": expiry_date,
        "Scopes / Granular Scopes": token_debug.get("scopes", [])
    })
except urllib.error.HTTPError as e:
    err_body = e.read().decode()
    record("Meta WhatsApp Cloud API", "FAIL", f"HTTP {e.code}: {err_body}")
except Exception as e:
    record("Meta WhatsApp Cloud API", "FAIL", str(e))

# 9. GOOGLE OAUTH 2.0 CREDENTIALS
print("\n--- 9. Testing Google OAuth 2.0 Credentials ---")
try:
    client_id = "553276643596-e0626m1jqd5s2lblh4o00eulrldr79p4.apps.googleusercontent.com"
    client_secret = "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"
    
    disc_req = urllib.request.Request("https://accounts.google.com/.well-known/openid-configuration")
    with urllib.request.urlopen(disc_req, timeout=5) as disc_res:
        disc_data = json.loads(disc_res.read().decode())
        token_endpoint = disc_data.get("token_endpoint")
    
    test_params = urllib.parse.urlencode({
        "code": "4/dummy_test_code_to_verify_credentials",
        "client_id": client_id,
        "client_secret": client_secret,
        "redirect_uri": "http://localhost:8080/login/oauth2/code/google",
        "grant_type": "authorization_code"
    }).encode('utf-8')
    
    req = urllib.request.Request(token_endpoint, data=test_params, headers={
        "Content-Type": "application/x-www-form-urlencoded"
    })
    
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            resp_body = resp.read().decode()
            record("Google OAuth 2.0", "PASS", "Client recognized", {"Response": resp_body})
    except urllib.error.HTTPError as e:
        err_content = e.read().decode()
        err_json = json.loads(err_content) if err_content.startswith("{") else {}
        err_type = err_json.get("error", "")
        err_desc = err_json.get("error_description", "")
        
        if err_type == "invalid_grant":
            record("Google OAuth 2.0", "PASS", "Client ID & Client Secret are 100% VALID & recognized by Google", {
                "Client ID": client_id,
                "Google Response": f"{err_type} ({err_desc})",
                "Explanation": "Google authenticated client credentials successfully. Rejected only dummy code as expected."
            })
        elif err_type == "invalid_client":
            record("Google OAuth 2.0", "FAIL", "Invalid Client ID or Secret rejected by Google", {
                "Client ID": client_id,
                "Google Response": f"{err_type} ({err_desc})"
            })
        else:
            record("Google OAuth 2.0", "WARN", f"Unexpected Google response: {err_content}")
except Exception as e:
    record("Google OAuth 2.0", "FAIL", str(e))

# 10. JIO ADB / SMS HARDWARE GATEWAY
print("\n--- 10. Testing Jio ADB & USB Gateway ---")
adb_path = r"C:\platform-tools\adb.exe"
if not os.path.exists(adb_path):
    record("Jio ADB Gateway (Local Phone)", "FAIL", f"adb.exe not found at path: {adb_path}")
else:
    try:
        proc = subprocess.run([adb_path, "devices", "-l"], capture_output=True, text=True, timeout=5)
        lines = [line.strip() for line in proc.stdout.splitlines() if line.strip() and not line.startswith("*")]
        device_lines = [l for l in lines if not l.startswith("List of devices")]
        if device_lines:
            record("Jio ADB Gateway (Local Phone)", "PASS", "ADB found and device(s) connected", {
                "ADB Binary": adb_path,
                "Connected Devices": device_lines
            })
        else:
            record("Jio ADB Gateway (Local Phone)", "WARN", "ADB binary exists, but NO phone currently connected/authorized via USB", {
                "ADB Binary": adb_path,
                "Raw Output": proc.stdout.strip(),
                "Note": "Connect phone with USB debugging or Wi-Fi ADB for local Jio SMS dispatch"
            })
    except Exception as e:
        record("Jio ADB Gateway (Local Phone)", "FAIL", str(e))

# 11. SECURITY TOKENS & JWT
print("\n--- 11. Analyzing Security & JWT Keys ---")
jwt_secret = "entitykart_secure_jwt_secret_key_minimum_32_chars_2026_prod"
jwt_refresh = "entitykart_secure_jwt_refresh_secret_key_minimum_32_chars_2026_prod"

jwt_valid = len(jwt_secret) >= 32 and len(jwt_refresh) >= 32
record("JWT Tokens & Secrets", "PASS" if jwt_valid else "FAIL", "JWT secrets meet HMAC-SHA256 standards", {
    "JWT_SECRET Length": f"{len(jwt_secret)} chars (>= 32 required for HS256/256-bit)",
    "JWT_REFRESH_SECRET Length": f"{len(jwt_refresh)} chars (>= 32 required for HS256/256-bit)",
    "Distinct Secrets": jwt_secret != jwt_refresh
})

print("\n" + "=" * 70)
print("COMPREHENSIVE CREDENTIAL TESTING COMPLETE")
print("=" * 70)

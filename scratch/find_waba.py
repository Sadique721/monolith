import urllib.request
import json

token = "EAANtBFZAhwRIBSaZBQqk4blwV8ladAO7pYiDZAcYXYTK7J98Nu2kZAvjrVRLnfpjm3r0Uh3WmLZCb71iP74vWCLy3iHHVLZB1bB1OoqGD60u7GTiX2EOdTsSyOzM1V4pGSNoPGUw8MSqSHZAF0yUlNMebX7qR2cDnwb2w9BeLmqP248fWLCOuZBKVJXXtIQwTZBMVywZDZD"
phone_id = "1309997955529066"

# 1. Query phone number parent WABA
url = f"https://graph.facebook.com/v20.0/{phone_id}?fields=id,verified_name,display_phone_number,whatsapp_business_api_data"
req = urllib.request.Request(url, headers={"Authorization": f"Bearer {token}"})
try:
    with urllib.request.urlopen(req) as resp:
        print("Phone fields:", resp.read().decode())
except urllib.error.HTTPError as e:
    print("Phone err:", e.code, e.read().decode())

# 2. Query debug_token to get app_id, user_id, granular_scopes
debug_url = f"https://graph.facebook.com/debug_token?input_token={token}&access_token={token}"
try:
    with urllib.request.urlopen(urllib.request.Request(debug_url)) as resp:
        debug_data = json.loads(resp.read().decode())
        print("Token Debug:", json.dumps(debug_data, indent=2))
except urllib.error.HTTPError as e:
    print("Debug err:", e.code, e.read().decode())

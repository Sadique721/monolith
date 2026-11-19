import urllib.request
import json
import ssl

token = "EAANtBFZAhwRIBSaZBQqk4blwV8ladAO7pYiDZAcYXYTK7J98Nu2kZAvjrVRLnfpjm3r0Uh3WmLZCb71iP74vWCLy3iHHVLZB1bB1OoqGD60u7GTiX2EOdTsSyOzM1V4pGSNoPGUw8MSqSHZAF0yUlNMebX7qR2cDnwb2w9BeLmqP248fWLCOuZBKVJXXtIQwTZBMVywZDZD"
phone_id = "1309997955529066"

url = f"https://graph.facebook.com/v20.0/{phone_id}?fields=verified_name,code_verification_status,display_phone_number,quality_rating,name_status"
headers = {"Authorization": f"Bearer {token}"}
req = urllib.request.Request(url, headers=headers)
try:
    with urllib.request.urlopen(req) as resp:
        print("Phone details:", resp.read().decode())
except Exception as e:
    print("Phone err:", e)

# Test sending a direct message to 919318302850
send_url = f"https://graph.facebook.com/v20.0/{phone_id}/messages"
payload = {
    "messaging_product": "whatsapp",
    "recipient_type": "individual",
    "to": "919318302850",
    "type": "text",
    "text": {
        "preview_url": False,
        "body": "EntityKart Test: Hello Md Sadique Amin!"
    }
}
send_data = json.dumps(payload).encode('utf-8')
send_headers = {
    "Authorization": f"Bearer {token}",
    "Content-Type": "application/json"
}
send_req = urllib.request.Request(send_url, data=send_data, headers=send_headers)
try:
    with urllib.request.urlopen(send_req) as resp:
        print("Send status:", resp.status)
        print("Send response:", resp.read().decode())
except urllib.error.HTTPError as he:
    print("Send HTTPError:", he.code, he.read().decode())
except Exception as e:
    print("Send Exception:", e)

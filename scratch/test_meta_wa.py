import urllib.request
import urllib.parse
import json

phone_id = "1309997955529066"
token = "EAANtBFZAhwRIBSaZBQqk4blwV8ladAO7pYiDZAcYXYTK7J98Nu2kZAvjrVRLnfpjm3r0Uh3WmLZCb71iP74vWCLy3iHHVLZB1bB1OoqGD60u7GTiX2EOdTsSyOzM1V4pGSNoPGUw8MSqSHZAF0yUlNMebX7qR2cDnwb2w9BeLmqP248fWLCOuZBKVJXXtIQwTZBMVywZDZD"
version = "v20.0"

# 1. Check message templates registered on the WABA (WhatsApp Business Account)
print("--- 1. Fetching WABA details and templates ---")
try:
    # First get WABA ID
    url = f"https://graph.facebook.com/{version}/{phone_id}?fields=whatsapp_business_management_api,account_mode"
    req = urllib.request.Request(url, headers={"Authorization": f"Bearer {token}"})
    with urllib.request.urlopen(req) as resp:
        print("Phone metadata:", resp.read().decode())
except Exception as e:
    print("Error fetching phone meta:", e)

# 2. Let's see what WABA IDs are associated with the token
try:
    url = f"https://graph.facebook.com/{version}/debug_token?input_token={token}&access_token={token}"
    req = urllib.request.Request(url)
    with urllib.request.urlopen(req) as resp:
        data = json.loads(resp.read().decode())
        print("Token Debug:", json.dumps(data, indent=2))
except Exception as e:
    print("Error debug token:", e)

# 3. Test sending text to 919318302850
print("\n--- 2. Sending text message test ---")
try:
    url = f"https://graph.facebook.com/{version}/{phone_id}/messages"
    payload = {
        "messaging_product": "whatsapp",
        "recipient_type": "individual",
        "to": "919318302850",
        "type": "text",
        "text": {"body": "🔔 EntityKart Live System Test: Freeform Text Test"}
    }
    req = urllib.request.Request(
        url,
        data=json.dumps(payload).encode('utf-8'),
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json"
        }
    )
    with urllib.request.urlopen(req) as resp:
        print("Send Text Response:", resp.status, resp.read().decode())
except urllib.error.HTTPError as e:
    print("Send Text HTTPError:", e.code, e.read().decode())
except Exception as e:
    print("Send Text Exception:", e)

# 4. Test sending media image card to 919318302850
print("\n--- 3. Sending media image card test ---")
try:
    payload = {
        "messaging_product": "whatsapp",
        "recipient_type": "individual",
        "to": "919318302850",
        "type": "image",
        "image": {
            "link": "https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141968/entitykart_vip_card.jpg",
            "caption": "🌟 *WELCOME TO ENTITYKART VIP ELITE* 🌟\n\nDear Md Sadique Amin,\nYour account has been officially verified!\n\n🎟️ Promo Code: *WELCOME100*\n🛍️ Shop Now: https://entitykart.com/products"
        }
    }
    req = urllib.request.Request(
        url,
        data=json.dumps(payload).encode('utf-8'),
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json"
        }
    )
    with urllib.request.urlopen(req) as resp:
        print("Send Media Response:", resp.status, resp.read().decode())
except urllib.error.HTTPError as e:
    print("Send Media HTTPError:", e.code, e.read().decode())
except Exception as e:
    print("Send Media Exception:", e)

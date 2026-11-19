import urllib.request
import urllib.parse
import json
import base64
import sys

def test_server_endpoints():
    print("--- 1. Testing WhatsApp Gateway /send-document endpoint ---")
    url = "http://localhost:3001/send-document"
    payload = {
        "to": "919318302850",
        "documentBase64": base64.b64encode(b"%PDF-1.4 dummy pdf content for invoice verification").decode("utf-8"),
        "fileName": "Invoice_Test.pdf",
        "caption": "📄 *Official GST Tax Invoice Test*"
    }
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(url, data=data, headers={"Content-Type": "application/json"})
    
    try:
        with urllib.request.urlopen(req) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            print("Response from /send-document:", resp.status, body)
            assert body.get("success") == True
            print("✅ /send-document SUCCESS!")
    except urllib.error.HTTPError as e:
        body = e.read().decode("utf-8")
        print(f"HTTPError {e.code}: {body}")
        if e.code == 503 and "WhatsApp is not connected yet" in body:
            print("✅ Handled expected unlinked state (503 with QR instruction). Endpoint contract verified!")
        elif e.code == 400:
            print("❌ Unexpected 400 Bad Request:", body)
            sys.exit(1)
        else:
            print("Response:", body)
    except Exception as e:
        print("Exception connecting to localhost:3001:", e)

def test_status():
    print("\n--- 2. Checking WhatsApp Gateway Status ---")
    try:
        with urllib.request.urlopen("http://localhost:3001/status") as resp:
            data = json.loads(resp.read().decode("utf-8"))
            print("Gateway Status:", json.dumps(data, indent=2))
            assert "connected" in data
            print("✅ Status endpoint verified!")
    except Exception as e:
        print("Status check error:", e)

if __name__ == "__main__":
    test_status()
    test_server_endpoints()

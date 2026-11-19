import requests

BASE = "http://localhost:8080"

# 1. Login as Admin
login_res = requests.post(f"{BASE}/api/users/login", json={"email": "entitykart@gmail.com", "password": "Amin@123"})
print("Login status:", login_res.status_code)
data = login_res.json()
token = data.get("token")
print("Admin token obtained:", bool(token))

# 2. Trigger All 14 Notifications
headers = {"Authorization": f"Bearer {token}"}
params = {
    "phone": "9318302850",
    "email": "mdsadiqueamin721@gmail.com",
    "name": "Md Sadique Amin",
    "channel": "WHATSAPP"
}
demo_res = requests.post(f"{BASE}/api/admin/notifications/demo/all-14", headers=headers, params=params)
print("Demo 14 status:", demo_res.status_code)
print("Response:", demo_res.json())

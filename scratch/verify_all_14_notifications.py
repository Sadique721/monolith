import time
import requests
import json
import sys

BACKEND_URL = "http://localhost:8080"

def wait_for_backend(timeout=60):
    start = time.time()
    print("Waiting for Spring Boot backend on port 8080...")
    while time.time() - start < timeout:
        try:
            r = requests.get(f"{BACKEND_URL}/actuator/health", timeout=2)
            if r.status_code == 200:
                print("Backend is HEALTHY and READY!")
                return True
        except Exception:
            pass
        time.sleep(2)
    print("Backend health check timed out.")
    return False

def test_password_reset_otp_whatsapp():
    print("\n--- Testing Notification 13: Password Reset OTP via WHATSAPP (Image 1 VIP Card) ---")
    try:
        r = requests.post(f"{BACKEND_URL}/api/users/forgot-password?identifier=9318302850&channel=WHATSAPP", timeout=15)
        print(f"Status Code: {r.status_code}")
        print(f"Response: {r.text}")
        if r.status_code == 200:
            print("SUCCESS: Forgot password OTP request dispatched via WhatsApp!")
            return True
        else:
            print(f"FAILED: Status {r.status_code}")
            return False
    except Exception as e:
        print(f"Error testing forgot password: {e}")
        return False

def main():
    if not wait_for_backend():
        sys.exit(1)
    
    success = test_password_reset_otp_whatsapp()
    if success:
        print("\nAll live integration checks passed!")
    else:
        print("\nIntegration check failed.")
        sys.exit(1)

if __name__ == "__main__":
    main()

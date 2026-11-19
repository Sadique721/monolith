import subprocess
import time
import requests
import sys

print("Starting backend subprocess writing to scratch/backend.log...", flush=True)
with open("scratch/backend.log", "w", encoding="utf-8") as out:
    proc = subprocess.Popen(
        ["java", "-jar", "build/libs/entitykart-monolith.jar"],
        stdout=out,
        stderr=subprocess.STDOUT
    )

started = False
for i in range(45):
    time.sleep(1)
    try:
        res = requests.get("http://127.0.0.1:8080/actuator/health", timeout=1)
        if res.status_code == 200:
            print(f"Actuator health check 200 OK after {i+1}s! {res.json()}", flush=True)
            started = True
            break
    except Exception:
        pass

if started:
    res = requests.get("http://127.0.0.1:8080/api/products?page=0&size=2")
    print("Products API status:", res.status_code, flush=True)
    try:
        print("Products API response:", res.json(), flush=True)
    except Exception:
        print("Products API text:", res.text, flush=True)
else:
    print("Backend failed to start in time. Inspect scratch/backend.log", flush=True)

proc.terminate()
try:
    proc.wait(timeout=5)
except Exception:
    proc.kill()
print("Backend terminated cleanly.", flush=True)

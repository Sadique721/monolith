import subprocess
import time
import requests
import os

# Set no_proxy in environment
os.environ["NO_PROXY"] = "127.0.0.1,localhost"
os.environ["no_proxy"] = "127.0.0.1,localhost"

print("Starting backend with scratch/backend.log...", flush=True)
with open("scratch/backend.log", "w", encoding="utf-8") as out:
    proc = subprocess.Popen(
        ["java", "-jar", "build/libs/entitykart-monolith.jar"],
        stdout=out,
        stderr=subprocess.STDOUT
    )

started = False
for i in range(30):
    time.sleep(1)
    try:
        res = requests.get(
            "http://127.0.0.1:8080/actuator/health",
            proxies={"http": None, "https": None},
            timeout=2
        )
        if res.status_code == 200:
            print(f"BINGO! Actuator health check 200 OK after {i+1}s! {res.json()}", flush=True)
            started = True
            break
    except Exception as e:
        pass

if started:
    res = requests.get(
        "http://127.0.0.1:8080/api/products?page=0&size=2",
        proxies={"http": None, "https": None}
    )
    print("Products API status:", res.status_code, flush=True)
    data = res.json()
    print("Total products in database:", data.get("totalElements"), flush=True)
    print("First 2 products:", [p.get("productName") for p in data.get("content", [])], flush=True)
else:
    print("Failed to reach backend.", flush=True)

proc.terminate()
try:
    proc.wait(timeout=5)
except Exception:
    proc.kill()
print("Backend stopped cleanly.", flush=True)

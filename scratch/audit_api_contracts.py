import os
import re

controllers_dir = r"src/main/java/com/entitykart/monolith/controller"
services_dir = r"frontend/src/app/services"

# Extract backend endpoints
backend_endpoints = []
for f in os.listdir(controllers_dir):
    if f.endswith(".java"):
        path = os.path.join(controllers_dir, f)
        with open(path, "r", encoding="utf-8") as file:
            content = file.read()
            # Find class level RequestMapping
            base_mapping = ""
            base_m = re.search(r'@RequestMapping\(\s*["\']([^"\']+)["\']\s*\)', content)
            if base_m:
                base_mapping = base_m.group(1)
            
            # Find all mapping annotations
            mappings = re.findall(r'@(GetMapping|PostMapping|PatchMapping|PutMapping|DeleteMapping)\s*(?:\(\s*(?:value\s*=\s*)?["\']([^"\']*)["\']|\(\s*\))?', content)
            for m_type, m_val in mappings:
                http_method = m_type.replace("Mapping", "").upper()
                sub_path = m_val if m_val else ""
                full_path = (base_mapping + ("/" + sub_path if sub_path and not sub_path.startswith("/") else sub_path)).replace("//", "/")
                backend_endpoints.append({
                    "controller": f,
                    "method": http_method,
                    "path": full_path
                })

print(f"Total backend endpoints discovered: {len(backend_endpoints)}")

# Extract frontend service calls
frontend_calls = []
for f in os.listdir(services_dir):
    if f.endswith(".ts") and not f.endswith(".spec.ts"):
        path = os.path.join(services_dir, f)
        with open(path, "r", encoding="utf-8") as file:
            lines = file.readlines()
            for i, line in enumerate(lines):
                # match this.http.get, post, patch, put, delete
                call_m = re.search(r'this\.http\.(get|post|patch|put|delete)(?:<[^>]+>)?\(\s*(?:[`"\']([^`"\']+)|\$\{(?:this\.)?apiUrl\}([^`"\',]+)|([^,)]+))', line)
                if call_m:
                    http_method = call_m.group(1).upper()
                    raw_path = line.strip()
                    frontend_calls.append({
                        "service": f,
                        "line": i + 1,
                        "method": http_method,
                        "call": raw_path
                    })

print(f"Total frontend service calls discovered: {len(frontend_calls)}")

with open("scratch/backend_endpoints.txt", "w", encoding="utf-8") as out:
    for ep in sorted(backend_endpoints, key=lambda x: (x['path'], x['method'])):
        out.write(f"{ep['method']} {ep['path']} -> {ep['controller']}\n")

with open("scratch/frontend_calls.txt", "w", encoding="utf-8") as out:
    for fc in frontend_calls:
        out.write(f"{fc['service']}:{fc['line']} {fc['method']} -> {fc['call']}\n")


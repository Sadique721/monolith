import os
import re

components_dir = "frontend/src/app/components"

for root, dirs, files in os.walk(components_dir):
    for f in files:
        if f.endswith(".ts"):
            path = os.path.join(root, f)
            with open(path, "r", encoding="utf-8") as fl:
                content = fl.read()
            # check for array assignments with literals
            matches = re.findall(r'(\w+)\s*:\s*[^=\n]+\s*=\s*\[\s*\{[^]]+\}\s*\]', content)
            if matches:
                print(f"File {f}: potential hardcoded object array: {matches}")
            # check for catchError
            if "catchError" in content:
                print(f"File {f}: contains catchError")

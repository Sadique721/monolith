# -*- coding: utf-8 -*-
import os
import re
import json

controller_dir = r"d:\current using file\Projects\entitykart-monolith\src\main\java\com\entitykart\monolith\controller"
endpoints = []

for fname in sorted(os.listdir(controller_dir)):
    if fname.endswith(".java"):
        path = os.path.join(controller_dir, fname)
        with open(path, "r", encoding="utf-8") as f:
            content = f.read()

        # Find base @RequestMapping
        base_path = ""
        bm = re.search(r'@RequestMapping\s*\(\s*(?:value\s*=\s*)?["\']([^"\']+)["\']', content)
        if bm:
            base_path = bm.group(1)

        # Regex to find method level mappings
        pattern = re.compile(
            r'@(GetMapping|PostMapping|PutMapping|DeleteMapping|PatchMapping|RequestMapping)\s*(\([^)]*\))?\s*(?:@[A-Za-z0-9_]+\s*)*public\s+[^\n;]+?\s+(\w+)\s*\(([^)]*)\)',
            re.DOTALL
        )

        for match in pattern.finditer(content):
            mapping_type = match.group(1)
            mapping_arg = match.group(2) or ""
            fn_name = match.group(3)
            raw_params = match.group(4) or ""

            # Determine HTTP method
            if mapping_type.startswith("Get"): http_method = "GET"
            elif mapping_type.startswith("Post"): http_method = "POST"
            elif mapping_type.startswith("Put"): http_method = "PUT"
            elif mapping_type.startswith("Delete"): http_method = "DELETE"
            elif mapping_type.startswith("Patch"): http_method = "PATCH"
            else:
                m_method = re.search(r'method\s*=\s*RequestMethod\.([A-Z]+)', mapping_arg)
                http_method = m_method.group(1) if m_method else "GET"

            # Determine Subpath
            sub_path = ""
            pm = re.search(r'["\']([^"\']+)["\']', mapping_arg)
            if pm:
                sub_path = pm.group(1)

            if not sub_path:
                full_path = base_path if base_path else "/"
            else:
                if not sub_path.startswith("/"): sub_path = "/" + sub_path
                full_path = (base_path + sub_path).replace("//", "/")

            clean_params = " ".join(raw_params.split())

            endpoints.append({
                "controller": fname,
                "method": http_method,
                "path": full_path,
                "fn": fn_name,
                "params": clean_params
            })

with open(r"scratch\discovered_apis.json", "w", encoding="utf-8") as out:
    json.dump(endpoints, out, indent=2)

print(f"Discovered {len(endpoints)} API endpoints across controllers:")
for ep in endpoints:
    print(f"{ep['method']:7} {ep['path']:48} | {ep['controller']}::{ep['fn']}")

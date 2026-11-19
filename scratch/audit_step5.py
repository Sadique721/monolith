import os
import re

frontend_dir = "frontend/src"

files_inventory = []
for root, dirs, files in os.walk(frontend_dir):
    for f in files:
        full_path = os.path.join(root, f)
        rel_path = os.path.relpath(full_path, "frontend")
        size = os.path.getsize(full_path)
        ext = os.path.splitext(f)[1]
        files_inventory.append({
            "rel_path": rel_path.replace("\\", "/"),
            "full_path": full_path,
            "filename": f,
            "size": size,
            "ext": ext
        })

print(f"Total frontend files: {len(files_inventory)}")

# Categorize files
categories = {
    "components": [],
    "services": [],
    "guards": [],
    "interceptors": [],
    "models": [],
    "utils": [],
    "environments": [],
    "specs": [],
    "root_configs": [],
    "templates": [],
    "styles": []
}

for item in files_inventory:
    p = item["rel_path"]
    if p.endswith(".spec.ts"):
        categories["specs"].append(item)
    elif "/components/" in p:
        if p.endswith(".ts"):
            categories["components"].append(item)
        elif p.endswith(".html"):
            categories["templates"].append(item)
        elif p.endswith(".css"):
            categories["styles"].append(item)
    elif "/services/" in p:
        categories["services"].append(item)
    elif "/guards/" in p:
        categories["guards"].append(item)
    elif "/interceptors/" in p:
        categories["interceptors"].append(item)
    elif "/models/" in p:
        categories["models"].append(item)
    elif "/utils/" in p:
        categories["utils"].append(item)
    elif "/environments/" in p:
        categories["environments"].append(item)
    elif item["ext"] == ".ts":
        categories["root_configs"].append(item)
    elif item["ext"] == ".css":
        categories["styles"].append(item)

for cat, lst in categories.items():
    print(f"  {cat}: {len(lst)} files")

# Scan patterns
scan_results = {
    "hardcoded_urls": [],
    "catch_error_fallbacks": [],
    "mock_or_fake": [],
    "local_storage": [],
    "hardcoded_phone_email": [],
    "hardcoded_arrays": []
}

url_pattern = re.compile(r'https?://[^\s\'"`,;]+|localhost:\d+')
mock_pattern = re.compile(r'\b(mock|fake|dummy|stub|placeholder)\b', re.IGNORECASE)
phone_email_pattern = re.compile(r'([a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\.[a-zA-Z0-9-.]+)|(\b\d{10}\b)')
of_fallback_pattern = re.compile(r'catchError\s*\(\s*(?:\([^)]*\)|[a-zA-Z0-9_]+)\s*=>\s*of\s*\(([^)]*)\)')

for item in files_inventory:
    if item["ext"] in [".ts", ".html", ".json"]:
        with open(item["full_path"], "r", encoding="utf-8", errors="ignore") as f:
            lines = f.readlines()
            for idx, line in enumerate(lines, 1):
                # URLs
                for u in url_pattern.findall(line):
                    if not u.startswith("http://www.w3.org") and not u.startswith("https://v21.angular.dev"):
                        scan_results["hardcoded_urls"].append({
                            "file": item["rel_path"],
                            "line": idx,
                            "match": u,
                            "code": line.strip()
                        })
                # catchError of(...)
                m_of = of_fallback_pattern.search(line)
                if m_of:
                    scan_results["catch_error_fallbacks"].append({
                        "file": item["rel_path"],
                        "line": idx,
                        "fallback_val": m_of.group(1).strip(),
                        "code": line.strip()
                    })
                # Mock or fake
                if mock_pattern.search(line) and not item["rel_path"].endswith(".spec.ts"):
                    scan_results["mock_or_fake"].append({
                        "file": item["rel_path"],
                        "line": idx,
                        "code": line.strip()
                    })
                # LocalStorage
                if "localStorage" in line:
                    scan_results["local_storage"].append({
                        "file": item["rel_path"],
                        "line": idx,
                        "code": line.strip()
                    })

with open("scratch/scan_summary.txt", "w", encoding="utf-8") as out:
    out.write(f"Hardcoded URLs: {len(scan_results['hardcoded_urls'])}\n")
    for r in scan_results['hardcoded_urls']:
        out.write(f"  {r['file']}:{r['line']} -> {r['match']} ({r['code']})\n")
    out.write(f"\nCatchError Fallbacks: {len(scan_results['catch_error_fallbacks'])}\n")
    for r in scan_results['catch_error_fallbacks']:
        out.write(f"  {r['file']}:{r['line']} -> val: '{r['fallback_val']}' ({r['code']})\n")
    out.write(f"\nMock/Fake references (non-spec): {len(scan_results['mock_or_fake'])}\n")
    for r in scan_results['mock_or_fake']:
        out.write(f"  {r['file']}:{r['line']} -> {r['code']}\n")
    out.write(f"\nLocalStorage usages: {len(scan_results['local_storage'])}\n")
    for r in scan_results['local_storage']:
        out.write(f"  {r['file']}:{r['line']} -> {r['code']}\n")

print("Scan complete! Output written to scratch/scan_summary.txt")

# -*- coding: utf-8 -*-
import urllib.request
import urllib.parse
import re
import json

headers = {'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'}

def ddg_images(query, count=3):
    q = urllib.parse.quote(query)
    url = f"https://duckduckgo.com/?q={q}"
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=5) as r:
        html = r.read().decode('utf-8', errors='ignore')
    vqd_match = re.search(r'vqd=([\d-]+)', html) or re.search(r'vqd="([\d-]+)"', html)
    if not vqd_match:
        print("No vqd found in HTML")
        return []
    vqd = vqd_match.group(1)
    
    i_url = f"https://duckduckgo.com/i.js?l=us-en&o=json&q={q}&vqd={vqd}&f=,,,&p=1"
    req2 = urllib.request.Request(i_url, headers=headers)
    with urllib.request.urlopen(req2, timeout=5) as r2:
        data = json.loads(r2.read().decode('utf-8'))
        return [res['image'] for res in data.get('results', [])[:count]]

try:
    imgs = ddg_images("boAt Bassheads 100 wired earphones", 3)
    print("Found images:", len(imgs))
    for img in imgs:
        print(img)
except Exception as e:
    print("Error:", e)

# -*- coding: utf-8 -*-
import urllib.request
import urllib.parse
import json

def get_subcat_images(keywords, count=8):
    urls = []
    seen = set()
    for kw in keywords:
        q = urllib.parse.quote(kw)
        api_url = f"https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch={q}&gsrlimit=12&prop=pageimages&pithumbsize=800&format=json"
        req = urllib.request.Request(api_url, headers={'User-Agent': 'EntityKartMarketplace/1.0 (contact@entitykart.com)'})
        try:
            with urllib.request.urlopen(req, timeout=8) as resp:
                data = json.loads(resp.read().decode('utf-8'))
                pages = data.get('query', {}).get('pages', {})
                for p in pages.values():
                    thumb = p.get('thumbnail', {}).get('source')
                    if thumb and thumb not in seen and not thumb.endswith('.svg.png'):
                        seen.add(thumb)
                        urls.append((p.get('title'), thumb))
                        if len(urls) >= count:
                            return urls
        except Exception as e:
            print(f"Error searching {kw}: {e}")
    return urls

test_subcats = {
    1: ("Smartphones", ["smartphone mobile phone", "android phone", "iphone"]),
    8: ("Headphones", ["headphones earphone", "headset audio", "in-ear monitor"]),
    11: ("T-Shirts", ["t-shirt clothing", "polo shirt", "jersey clothing"]),
    40: ("Rice & Grains", ["basmati rice grain", "poha flattened rice", "dal pulse grain"]),
    47: ("Cricket", ["cricket ball bat", "cricket equipment", "cricket glove"]),
    62: ("Car Accessories", ["car air freshener", "car dashboard", "car detailing"]),
    70: ("First Aid", ["first aid kit bandage", "antiseptic wound", "adhesive bandage"])
}

for sid, (name, kws) in test_subcats.items():
    imgs = get_subcat_images(kws, 8)
    print(f"\nSubcat {sid}: {name} -> Found {len(imgs)} images:")
    for title, url in imgs[:3]:
        print(f"  - [{title[:30]}] -> {url[:65]}...")

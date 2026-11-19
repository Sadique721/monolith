import zipfile
import re

for apk in ['scratch/entitykart_updated.apk', 'scratch/base.apk']:
    try:
        z = zipfile.ZipFile(apk)
        print(f"=== {apk} ===")
        for name in z.namelist():
            if name.endswith('.dex'):
                data = z.read(name)
                # Find http/https/localhost URLs
                matches = re.findall(b'https?://[a-zA-Z0-9.:_-]+', data)
                if matches:
                    print(f"  {name}: {set(matches)}")
    except Exception as e:
        print(f"Error {apk}: {e}")

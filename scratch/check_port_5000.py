import urllib.request
import re

try:
    html = urllib.request.urlopen('http://127.0.0.1:5000/').read().decode('utf-8')
    print("Port 5000 Main scripts:", re.findall(r'main-[a-zA-Z0-9_-]+\.js', html))
    print("Port 5000 Stylesheets:", re.findall(r'styles-[a-zA-Z0-9_-]+\.css', html))
except Exception as e:
    print("Error querying port 5000:", e)

try:
    html8080 = urllib.request.urlopen('http://127.0.0.1:8080/').read().decode('utf-8')
    print("Port 8080 Main scripts:", re.findall(r'main-[a-zA-Z0-9_-]+\.js', html8080))
    print("Port 8080 Stylesheets:", re.findall(r'styles-[a-zA-Z0-9_-]+\.css', html8080))
except Exception as e:
    print("Error querying port 8080:", e)

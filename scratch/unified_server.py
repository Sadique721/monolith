import os
import mimetypes
import http.server
import socketserver
import urllib.request
import urllib.error

BACKEND_URL = "http://127.0.0.1:8080"
DIST_DIR = os.path.abspath("frontend/dist/frontend-app/browser")
PORT = 4200

# Ensure proxy is bypassed for local communication
os.environ["NO_PROXY"] = "127.0.0.1,localhost"
os.environ["no_proxy"] = "127.0.0.1,localhost"

class UnifiedHandler(http.server.BaseHTTPRequestHandler):
    def log_message(self, format, *args):
        # Quiet standard logging to avoid filling logs
        pass

    def do_OPTIONS(self):
        self.send_response(200)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, PATCH, PUT, DELETE, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "*")
        self.end_headers()

    def do_GET(self):
        self.handle_proxy_or_static("GET")

    def do_POST(self):
        self.handle_proxy_or_static("POST")

    def do_PATCH(self):
        self.handle_proxy_or_static("PATCH")

    def do_PUT(self):
        self.handle_proxy_or_static("PUT")

    def do_DELETE(self):
        self.handle_proxy_or_static("DELETE")

    def handle_proxy_or_static(self, method):
        parsed_path = self.path
        
        # 1. API or Actuator Proxy
        if parsed_path.startswith("/api/") or parsed_path.startswith("/actuator"):
            target_url = BACKEND_URL + parsed_path
            content_length = int(self.headers.get("Content-Length", 0))
            body = self.rfile.read(content_length) if content_length > 0 else None

            # Prepare proxy request
            req = urllib.request.Request(target_url, data=body, method=method)
            for key, val in self.headers.items():
                if key.lower() not in ["host", "content-length"]:
                    req.add_header(key, val)
            req.add_header("Host", "localhost:8080")

            # Bypass proxies
            opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
            try:
                with opener.open(req, timeout=10) as resp:
                    resp_body = resp.read()
                    self.send_response(resp.status)
                    for k, v in resp.headers.items():
                        if k.lower() not in ["transfer-encoding", "content-length"]:
                            self.send_header(k, v)
                    self.send_header("Content-Length", str(len(resp_body)))
                    self.end_headers()
                    self.wfile.write(resp_body)
            except urllib.error.HTTPError as e:
                err_body = e.read()
                self.send_response(e.code)
                for k, v in e.headers.items():
                    if k.lower() not in ["transfer-encoding", "content-length"]:
                        self.send_header(k, v)
                self.send_header("Content-Length", str(len(err_body)))
                self.end_headers()
                self.wfile.write(err_body)
            except Exception as e:
                self.send_response(502)
                err_msg = f'{{"error": "Backend unreachable: {str(e)}"}}'.encode("utf-8")
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(err_msg)))
                self.end_headers()
                self.wfile.write(err_msg)
            return

        # 2. Static file serving from Angular build
        clean_path = parsed_path.split("?")[0].lstrip("/")
        local_path = os.path.join(DIST_DIR, clean_path)

        if os.path.isfile(local_path):
            file_to_serve = local_path
        else:
            # SPA fallback to index.html
            file_to_serve = os.path.join(DIST_DIR, "index.html")

        if os.path.isfile(file_to_serve):
            ctype, _ = mimetypes.guess_type(file_to_serve)
            if not ctype:
                ctype = "application/octet-stream"
            if file_to_serve.endswith(".js"):
                ctype = "application/javascript"
            elif file_to_serve.endswith(".css"):
                ctype = "text/css"
            elif file_to_serve.endswith(".svg"):
                ctype = "image/svg+xml"

            with open(file_to_serve, "rb") as f:
                content = f.read()
            self.send_response(200)
            self.send_header("Content-Type", ctype)
            self.send_header("Content-Length", str(len(content)))
            self.end_headers()
            self.wfile.write(content)
        else:
            self.send_response(404)
            self.end_headers()

def run_server():
    socketserver.TCPServer.allow_reuse_address = True
    with socketserver.TCPServer(("127.0.0.1", PORT), UnifiedHandler) as httpd:
        print(f"Unified Server serving on http://127.0.0.1:{PORT}")
        httpd.serve_forever()

if __name__ == "__main__":
    run_server()

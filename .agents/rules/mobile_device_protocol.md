# Mobile Device & Termux Connection Protocol

Whenever the user asks "kya mera mobile tum se connected hai" (or checks mobile connection):

1. **ADB / USB Connection Verification:**
   - Path: `C:\platform-tools\adb.exe`
   - Check device serial (`WS9X6LLJXW7H7TFQ`), model (OnePlus / OPPO CPH2495), state (`device`), and battery percentage (`dumpsys battery`).

2. **Termux Environment & Access Check:**
   - Command access via `run-as com.termux` through ADB.
   - Verify access to Termux home: `/data/data/com.termux/files/home`.
   - List available projects and status inside Termux:
     - `~/entitykart`: Contains `entitykart-monolith.jar`, `browser/`, `gateway.js`, `whatsapp-service/`, `.env`, etc.
     - `~/.msa_agent`: Mobile Smart Agent tools (Voice, Vision, OCR, Memory, Notification, WhatsApp tools).
     - Any other active scripts or directories.

3. **Running Services / Background Status:**
   - Check whether backend services (monolith JAR, gateway, whatsapp-service, or msa_agent) are running.

4. **Interaction History Summary:**
   - Report latest interaction between PC and mobile:
     - APK build, repackaging, and debug signing (`com.entitykart.app.debug`).
     - Frontend packaging & deployment (`browser_dist.tar.gz` deployed to Termux `entitykart/browser`).
     - WebView remote debugging sessions (ports 9222/9224).
     - Automated SMS, camera, and notification test scripts.

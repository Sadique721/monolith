package com.entitykart.monolith.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

/**
 * Universal Multi-Transport Jio SIM SMS Gateway Manager.
 * Supports 5 Interconnected Connection Protocols:
 * 1. USB Cable (Direct ADB Bus)
 * 2. Bluetooth PAN / Tethering (Auto-detected Network Interface)
 * 3. Wi-Fi LAN (Local network ADB over TCP/IP :5555)
 * 4. Tailscale Mesh VPN (Global secure IP 100.x.x.x across cellular & cloud)
 * 5. httpSMS Push API (Cloud push relay for remote cloud hosting)
 */
@Service
@Slf4j
public class JioSmsGatewayManager {

    @Value("${sms.jio.enabled:true}")
    private boolean jioEnabled;

    @Value("${sms.jio.adb-path:C:\\platform-tools\\adb.exe}")
    private String adbPath;

    @Value("${sms.jio.wifi-ip:}")
    private String wifiDeviceIp;

    @Value("${sms.jio.tailscale-ip:}")
    private String tailscaleDeviceIp;

    @Value("${sms.jio.bluetooth-ip:}")
    private String bluetoothDeviceIp;

    @Value("${sms.jio.tap-x:659}")
    private int tapX;

    @Value("${sms.jio.tap-y:1489}")
    private int tapY;

    @Value("${sms.httpsms.api-key:}")
    private String httpSmsApiKey;

    @Value("${sms.httpsms.from-phone:}")
    private String httpSmsFromPhone;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    public enum TransportType {
        TERMUX_LOCAL,
        USB_ADB,
        BLUETOOTH_PAN,
        WIFI_LAN,
        TAILSCALE_VPN,
        HTTPSMS_RELAY,
        NONE
    }

    /**
     * Attempts to send an SMS via Jio SIM using the best available active transport.
     */
    public boolean sendViaJioSim(String toPhoneNumber, String message) {
        if (!jioEnabled) {
            log.info("[Jio Gateway] Disabled via configuration.");
            return false;
        }

        String cleanPhone = toPhoneNumber.replaceAll("[^0-9+]", "");
        TransportType activeTransport = detectActiveTransport();
        log.info("[Jio Gateway] Active Transport selected: {}", activeTransport);

        return switch (activeTransport) {
            case TERMUX_LOCAL -> sendViaTermuxLocal(cleanPhone, message);
            case USB_ADB -> sendViaAdbDevice(null, cleanPhone, message, "USB Cable");
            case BLUETOOTH_PAN -> sendViaNetworkAdb(resolveBluetoothIp(), cleanPhone, message, "Bluetooth PAN");
            case WIFI_LAN -> sendViaNetworkAdb(wifiDeviceIp, cleanPhone, message, "Wi-Fi LAN");
            case TAILSCALE_VPN -> sendViaNetworkAdb(tailscaleDeviceIp, cleanPhone, message, "Tailscale Mesh");
            case HTTPSMS_RELAY -> sendViaHttpSms(cleanPhone, message);
            case NONE -> {
                log.warn("[Jio Gateway] No active Jio transport available (USB unplugged, Wi-Fi/BT/Tailscale unreachable).");
                yield false;
            }
        };
    }

    /**
     * Determines which transport channel is currently alive and responsive.
     */
    public TransportType detectActiveTransport() {
        // 0. Check Termux Local Device SMS (when running standalone on phone)
        if (isTermuxLocalAvailable()) {
            return TransportType.TERMUX_LOCAL;
        }

        // 1. Check USB Cable ADB
        if (isUsbAdbConnected()) {
            return TransportType.USB_ADB;
        }

        // 2. Check Bluetooth PAN / Tethering Gateway
        String btIp = resolveBluetoothIp();
        if (btIp != null && isHostReachable(btIp, 5555)) {
            return TransportType.BLUETOOTH_PAN;
        }

        // 3. Check Wi-Fi LAN
        if (wifiDeviceIp != null && !wifiDeviceIp.isBlank() && isHostReachable(wifiDeviceIp, 5555)) {
            return TransportType.WIFI_LAN;
        }

        // 4. Check Tailscale Mesh VPN
        if (tailscaleDeviceIp != null && !tailscaleDeviceIp.isBlank() && isHostReachable(tailscaleDeviceIp, 5555)) {
            return TransportType.TAILSCALE_VPN;
        }

        // 5. Check httpSMS Cloud Push Relay
        if (httpSmsApiKey != null && !httpSmsApiKey.isBlank() && !httpSmsApiKey.contains("dummy")) {
            return TransportType.HTTPSMS_RELAY;
        }

        return TransportType.NONE;
    }

    public boolean isUsbAdbConnected() {
        try {
            File adbFile = new File(adbPath);
            if (!adbFile.exists()) return false;

            Process p = new ProcessBuilder(adbPath, "devices").start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor();

            return out.lines().anyMatch(line -> {
                String trimmed = line.trim();
                return (trimmed.endsWith("\tdevice") || trimmed.contains(" device "))
                        && !trimmed.contains(":5555"); // USB devices don't have port 5555 in ID
            });
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Auto-discovers Bluetooth PAN Gateway IP by inspecting Windows network adapters.
     */
    public String resolveBluetoothIp() {
        if (bluetoothDeviceIp != null && !bluetoothDeviceIp.isBlank()) {
            return bluetoothDeviceIp;
        }
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                String name = ni.getDisplayName().toLowerCase();
                if (name.contains("bluetooth") && ni.isUp()) {
                    Enumeration<InetAddress> addrs = ni.getInetAddresses();
                    while (addrs.hasMoreElements()) {
                        InetAddress addr = addrs.nextElement();
                        if (addr instanceof java.net.Inet4Address && !addr.isLoopbackAddress()) {
                            String host = addr.getHostAddress();
                            // Typically Android Bluetooth tethering gateway is .1
                            int lastDot = host.lastIndexOf('.');
                            if (lastDot > 0) {
                                return host.substring(0, lastDot) + ".1";
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private boolean isHostReachable(String host, int port) {
        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress(host, port), 800);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean sendViaNetworkAdb(String targetIp, String cleanPhone, String message, String transportName) {
        try {
            log.info("[Jio Gateway] Connecting to {} via ADB ({}:5555)...", transportName, targetIp);
            Process pConnect = new ProcessBuilder(adbPath, "connect", targetIp + ":5555").start();
            pConnect.waitFor();
            return sendViaAdbDevice(targetIp + ":5555", cleanPhone, message, transportName);
        } catch (Exception e) {
            log.error("[Jio Gateway] Failed to connect via {}: {}", transportName, e.getMessage());
            return false;
        }
    }

    private boolean sendViaAdbDevice(String deviceSerial, String cleanPhone, String message, String transportLabel) {
        try {
            log.info("📲 [Jio Gateway] Dispatching SMS via {} to {}...", transportLabel, cleanPhone);

            // Step 1: Wake up mobile screen
            runAdbCommand(deviceSerial, "shell", "input", "keyevent", "224");

            // Step 2: Dismiss lockscreen/keyguard
            runAdbCommand(deviceSerial, "shell", "wm", "dismiss-keyguard");

            // Step 3: Launch SMS intent targeting default MMS package with URL-encoded body (preserves emojis & spaces)
            String encodedBody = java.net.URLEncoder.encode(message, StandardCharsets.UTF_8).replace("+", "%20");
            String smsUri = "sms:" + cleanPhone + "?body=" + encodedBody;
            runAdbCommand(deviceSerial, "shell", "am", "start",
                    "-p", "com.android.mms",
                    "-a", "android.intent.action.SENDTO",
                    "-d", smsUri);

            // Step 4: Render delay & Tap send button
            Thread.sleep(1500);
            runAdbCommand(deviceSerial, "shell", "input", "tap", String.valueOf(tapX), String.valueOf(tapY));

            // Step 5: Exit conversation to reset view for next dispatch
            Thread.sleep(1500);
            runAdbCommand(deviceSerial, "shell", "input", "keyevent", "4");

            log.info("✅ [Jio Gateway] SMS successfully sent via {} ({}) to {}", transportLabel, "100 Free SMS Jio SIM", cleanPhone);
            return true;
        } catch (Exception e) {
            log.error("[Jio Gateway] ADB dispatch error on {}: {}", transportLabel, e.getMessage(), e);
            return false;
        }
    }

    private void runAdbCommand(String deviceSerial, String... args) throws Exception {
        List<String> cmd = new ArrayList<>();
        cmd.add(adbPath);
        if (deviceSerial != null && !deviceSerial.isBlank()) {
            cmd.add("-s");
            cmd.add(deviceSerial);
        }
        cmd.addAll(Arrays.asList(args));
        Process p = new ProcessBuilder(cmd).start();
        p.waitFor();
    }

    private boolean sendViaHttpSms(String cleanPhone, String message) {
        try {
            log.info("🌐 [Jio Gateway] Dispatching SMS via httpSMS Cloud Relay to {}...", cleanPhone);
            String jsonPayload = String.format("{\"content\":\"%s\",\"from\":\"%s\",\"to\":\"%s\"}",
                    message.replace("\"", "\\\""),
                    httpSmsFromPhone,
                    cleanPhone);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.httpsms.com/v1/messages/send"))
                    .header("x-api-key", httpSmsApiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(6))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                log.info("✅ [Jio Gateway] httpSMS successfully queued to phone Jio SIM: {}", resp.body());
                return true;
            } else {
                log.warn("[Jio Gateway] httpSMS API responded with status {}: {}", resp.statusCode(), resp.body());
                return false;
            }
        } catch (Exception e) {
            log.error("[Jio Gateway] httpSMS dispatch error: {}", e.getMessage());
            return false;
        }
    }

    public boolean isTermuxLocalAvailable() {
        File termuxBin = new File("/data/data/com.termux/files/usr/bin/termux-sms-send");
        if (termuxBin.exists() && termuxBin.canExecute()) {
            return true;
        }
        String prefix = System.getenv("PREFIX");
        if (prefix != null) {
            File customBin = new File(prefix + "/bin/termux-sms-send");
            return customBin.exists() && customBin.canExecute();
        }
        return false;
    }

    private boolean sendViaTermuxLocal(String cleanPhone, String message) {
        try {
            log.info("📲 [Jio Gateway] Dispatching SMS via Termux:API (Local Phone Jio SIM) to {}...", cleanPhone);
            String binPath = "/data/data/com.termux/files/usr/bin/termux-sms-send";
            String prefix = System.getenv("PREFIX");
            if (prefix != null) {
                File customBin = new File(prefix + "/bin/termux-sms-send");
                if (customBin.exists()) binPath = customBin.getAbsolutePath();
            }

            ProcessBuilder pb = new ProcessBuilder(binPath, "-n", cleanPhone, message);
            Process p = pb.start();
            boolean finished = p.waitFor(8, java.util.concurrent.TimeUnit.SECONDS);
            if (finished && p.exitValue() == 0) {
                log.info("✅ [Jio Gateway] SMS successfully dispatched via Termux Local Jio SIM to {}", cleanPhone);
                return true;
            } else {
                log.warn("[Jio Gateway] termux-sms-send finished with status: {}", finished ? p.exitValue() : "TIMEOUT");
                return false;
            }
        } catch (Exception e) {
            log.error("[Jio Gateway] Termux Local dispatch error: {}", e.getMessage(), e);
            return false;
        }
    }

    public Map<String, Object> getGatewayStatusReport() {
        Map<String, Object> report = new LinkedHashMap<>();
        boolean usb = isUsbAdbConnected();
        String btIp = resolveBluetoothIp();
        boolean bt = btIp != null && isHostReachable(btIp, 5555);
        boolean wifi = wifiDeviceIp != null && !wifiDeviceIp.isBlank() && isHostReachable(wifiDeviceIp, 5555);
        boolean tailscale = tailscaleDeviceIp != null && !tailscaleDeviceIp.isBlank() && isHostReachable(tailscaleDeviceIp, 5555);
        boolean httpsms = httpSmsApiKey != null && !httpSmsApiKey.isBlank() && !httpSmsApiKey.contains("dummy");

        TransportType active = detectActiveTransport();

        report.put("jioEnabled", jioEnabled);
        report.put("activeTransport", active.name());
        report.put("usbAdbConnected", usb);
        report.put("bluetoothPanConnected", bt);
        report.put("bluetoothIp", btIp != null ? btIp : "None");
        report.put("wifiLanConnected", wifi);
        report.put("wifiIp", wifiDeviceIp != null ? wifiDeviceIp : "Not Configured");
        report.put("tailscaleConnected", tailscale);
        report.put("tailscaleIp", tailscaleDeviceIp != null ? tailscaleDeviceIp : "Not Configured");
        report.put("httpSmsConfigured", httpsms);
        report.put("quotaPerDay", "100 Free SMS/day (Jio SIM)");
        return report;
    }
}

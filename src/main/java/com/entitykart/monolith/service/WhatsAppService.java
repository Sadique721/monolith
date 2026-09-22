package com.entitykart.monolith.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
@Slf4j
public class WhatsAppService {

    // ─── Meta WhatsApp Cloud API (Official Protocol) ─────────────────────────
    @Value("${whatsapp.meta.enabled:false}")
    private boolean metaEnabled;

    @Value("${whatsapp.meta.phone-number-id:}")
    private String metaPhoneNumberId;

    @Value("${whatsapp.meta.access-token:}")
    private String metaAccessToken;

    @Value("${whatsapp.meta.api-version:v20.0}")
    private String metaApiVersion;

    // ─── Local Microservice Fallback ─────────────────────────────────────────
    @Value("${whatsapp.gateway.url:http://localhost:3001/send}")
    private String localGatewayUrl;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public boolean isMetaConfigured() {
        return metaPhoneNumberId != null && !metaPhoneNumberId.isBlank()
                && metaAccessToken != null && !metaAccessToken.isBlank();
    }

    public boolean sendMessage(String toPhone, String message) {
        if (toPhone == null || toPhone.isBlank() || message == null || message.isBlank()) {
            return false;
        }

        String cleanPhone = toPhone.replaceAll("[^0-9]", "");
        if (cleanPhone.length() == 10) {
            cleanPhone = "91" + cleanPhone;
        }

        // 1. Try Meta WhatsApp Cloud API (Primary Enterprise Protocol)
        if (metaEnabled || isMetaConfigured()) {
            boolean metaSuccess = sendViaMetaCloudApi(cleanPhone, message);
            if (metaSuccess) {
                return true;
            }
            log.warn("[Meta Cloud API] Send failed. Attempting fallback.");
        }

        // 2. Try Local Gateway Fallback
        return sendViaLocalGateway(cleanPhone, message);
    }

    private boolean sendViaMetaCloudApi(String cleanPhone, String message) {
        try {
            String endpoint = String.format("https://graph.facebook.com/%s/%s/messages",
                    metaApiVersion != null && !metaApiVersion.isBlank() ? metaApiVersion : "v19.0",
                    metaPhoneNumberId.trim());

            String jsonPayload = String.format(
                    "{\"messaging_product\":\"whatsapp\",\"recipient_type\":\"individual\",\"to\":\"%s\",\"type\":\"text\",\"text\":{\"preview_url\":false,\"body\":%s}}",
                    cleanPhone,
                    escapeJson(message)
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Authorization", "Bearer " + metaAccessToken.trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(6))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("✅ [Meta Cloud API] WhatsApp message delivered to {}: Status {}", cleanPhone, response.statusCode());
                return true;
            } else {
                log.error("❌ [Meta Cloud API] Error {}: {}", response.statusCode(), response.body());
                if (response.body() != null && response.body().contains("131030")) {
                    log.error("🚫 [Meta Cloud API Sandbox Policy] Error 131030: Phone number {} is NOT in Meta Sandbox Allowed List! In Development mode, Meta only allows sending to numbers added in Meta Developer Console > WhatsApp > API Setup > 'To' phone number list.", cleanPhone);
                } else if (response.body() != null && response.body().contains("131047")) {
                    log.warn("⚠️ [Meta Cloud API] 24-hr customer care window closed (131047) for {}. Routing to fallback transport.", cleanPhone);
                }
                return false;
            }
        } catch (Exception e) {
            log.error("❌ [Meta Cloud API] Exception during send: {}", e.getMessage());
            return false;
        }
    }

    public boolean sendMediaMessage(String toPhone, String imageUrl, String caption) {
        if (toPhone == null || toPhone.isBlank()) return false;
        String cleanPhone = toPhone.replaceAll("[^0-9]", "");
        if (cleanPhone.length() == 10) cleanPhone = "91" + cleanPhone;

        if (imageUrl == null || imageUrl.isBlank()) {
            return sendMessage(cleanPhone, caption);
        }

        if (metaEnabled || isMetaConfigured()) {
            try {
                String endpoint = String.format("https://graph.facebook.com/%s/%s/messages",
                        metaApiVersion != null && !metaApiVersion.isBlank() ? metaApiVersion : "v20.0",
                        metaPhoneNumberId.trim());

                String jsonPayload = String.format(
                        "{\"messaging_product\":\"whatsapp\",\"recipient_type\":\"individual\",\"to\":\"%s\",\"type\":\"image\",\"image\":{\"link\":%s,\"caption\":%s}}",
                        cleanPhone,
                        escapeJson(imageUrl),
                        escapeJson(caption != null ? caption : "")
                );

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(endpoint))
                        .header("Authorization", "Bearer " + metaAccessToken.trim())
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                        .timeout(Duration.ofSeconds(8))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    log.info("✅ [Meta Cloud API Media] WhatsApp image card delivered to {}: Status {}", cleanPhone, response.statusCode());
                    return true;
                } else {
                    log.warn("⚠️ [Meta Cloud API Media] Status {}: {}. Falling back to local gateway / text message.", response.statusCode(), response.body());
                    boolean localSuccess = sendViaLocalGateway(cleanPhone, caption, imageUrl);
                    if (localSuccess) return true;
                    return sendMessage(cleanPhone, caption);
                }
            } catch (Exception e) {
                log.error("❌ [Meta Cloud API Media] Exception: {}. Falling back to local gateway / text.", e.getMessage());
                boolean localSuccess = sendViaLocalGateway(cleanPhone, caption, imageUrl);
                if (localSuccess) return true;
                return sendMessage(cleanPhone, caption);
            }
        }
        boolean localSuccess = sendViaLocalGateway(cleanPhone, caption, imageUrl);
        if (localSuccess) return true;
        return sendMessage(cleanPhone, caption);
    }

    public boolean sendTemplateViaMetaCloudApi(String cleanPhone, String templateName, String langCode) {
        try {
            String endpoint = String.format("https://graph.facebook.com/%s/%s/messages",
                    metaApiVersion != null && !metaApiVersion.isBlank() ? metaApiVersion : "v20.0",
                    metaPhoneNumberId.trim());

            String jsonPayload = String.format(
                    "{\"messaging_product\":\"whatsapp\",\"to\":\"%s\",\"type\":\"template\",\"template\":{\"name\":\"%s\",\"language\":{\"code\":\"%s\"}}}",
                    cleanPhone,
                    templateName,
                    langCode
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Authorization", "Bearer " + metaAccessToken.trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(6))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("✅ [Meta Cloud API] WhatsApp template [{}] delivered to {}: Status {}", templateName, cleanPhone, response.statusCode());
                return true;
            } else {
                log.error("❌ [Meta Cloud API Template] Error {}: {}", response.statusCode(), response.body());
                return false;
            }
        } catch (Exception e) {
            log.error("❌ [Meta Cloud API Template] Exception: {}", e.getMessage());
            return false;
        }
    }

    public boolean sendDocumentMessage(String toPhone, byte[] documentBytes, String fileName, String caption) {
        if (toPhone == null || toPhone.isBlank() || documentBytes == null || documentBytes.length == 0) {
            return false;
        }
        String cleanPhone = toPhone.replaceAll("[^0-9]", "");
        if (cleanPhone.length() == 10) cleanPhone = "91" + cleanPhone;

        String safeFileName = (fileName != null && !fileName.isBlank()) ? fileName : "Invoice.pdf";
        String safeCaption = (caption != null) ? caption : "";

        // 1. Try Meta WhatsApp Cloud API first if configured
        if (metaEnabled || isMetaConfigured()) {
            boolean metaSuccess = sendDocumentBytesViaMetaCloudApi(cleanPhone, documentBytes, safeFileName, safeCaption);
            if (metaSuccess) {
                return true;
            }
            log.warn("[Meta Cloud API Document] Upload failed. Falling back to local gateway.");
        }

        // 2. Try local gateway for raw bytes buffer
        return sendDocumentViaLocalGateway(cleanPhone, documentBytes, safeFileName, safeCaption);
    }

    private boolean sendDocumentBytesViaMetaCloudApi(String cleanPhone, byte[] documentBytes, String fileName, String caption) {
        try {
            String uploadUrl = String.format("https://graph.facebook.com/%s/%s/media",
                    metaApiVersion != null && !metaApiVersion.isBlank() ? metaApiVersion : "v20.0",
                    metaPhoneNumberId.trim());

            String boundary = "----EntityKartBoundary" + System.currentTimeMillis();
            ByteArrayOutputStream out = new ByteArrayOutputStream();

            // 1. Part: messaging_product
            out.write(("--" + boundary + "\r\n").getBytes());
            out.write("Content-Disposition: form-data; name=\"messaging_product\"\r\n\r\n".getBytes());
            out.write("whatsapp\r\n".getBytes());

            // 2. Part: type
            out.write(("--" + boundary + "\r\n").getBytes());
            out.write("Content-Disposition: form-data; name=\"type\"\r\n\r\n".getBytes());
            out.write("application/pdf\r\n".getBytes());

            // 3. Part: file
            out.write(("--" + boundary + "\r\n").getBytes());
            out.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n").getBytes());
            out.write("Content-Type: application/pdf\r\n\r\n".getBytes());
            out.write(documentBytes);
            out.write("\r\n".getBytes());

            // End boundary
            out.write(("--" + boundary + "--\r\n").getBytes());

            HttpRequest uploadRequest = HttpRequest.newBuilder()
                    .uri(URI.create(uploadUrl))
                    .header("Authorization", "Bearer " + metaAccessToken.trim())
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()))
                    .timeout(Duration.ofSeconds(15))
                    .build();

            HttpResponse<String> uploadResponse = httpClient.send(uploadRequest, HttpResponse.BodyHandlers.ofString());
            if (uploadResponse.statusCode() >= 200 && uploadResponse.statusCode() < 300) {
                String body = uploadResponse.body();
                int idIdx = body.indexOf("\"id\":\"");
                if (idIdx != -1) {
                    int start = idIdx + 6;
                    int end = body.indexOf("\"", start);
                    if (end != -1) {
                        String mediaId = body.substring(start, end);
                        return sendDocumentIdViaMetaCloudApi(cleanPhone, mediaId, fileName, caption);
                    }
                }
            } else {
                log.warn("[Meta Cloud API Media Upload] Status {}: {}", uploadResponse.statusCode(), uploadResponse.body());
            }
        } catch (Exception e) {
            log.warn("[Meta Cloud API Media Upload] Failed: {}", e.getMessage());
        }
        return false;
    }

    private boolean sendDocumentIdViaMetaCloudApi(String cleanPhone, String mediaId, String fileName, String caption) {
        try {
            String endpoint = String.format("https://graph.facebook.com/%s/%s/messages",
                    metaApiVersion != null && !metaApiVersion.isBlank() ? metaApiVersion : "v20.0",
                    metaPhoneNumberId.trim());

            String jsonPayload = String.format(
                    "{\"messaging_product\":\"whatsapp\",\"recipient_type\":\"individual\",\"to\":\"%s\",\"type\":\"document\",\"document\":{\"id\":%s,\"filename\":%s,\"caption\":%s}}",
                    cleanPhone,
                    escapeJson(mediaId),
                    escapeJson(fileName),
                    escapeJson(caption != null ? caption : "")
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Authorization", "Bearer " + metaAccessToken.trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("✅ [Meta Cloud API Document] PDF invoice delivered to {}: Status {}", cleanPhone, response.statusCode());
                return true;
            } else {
                log.warn("[Meta Cloud API Document ID] Status {}: {}", response.statusCode(), response.body());
            }
        } catch (Exception e) {
            log.error("[Meta Cloud API Document ID] Exception: {}", e.getMessage());
        }
        return false;
    }

    public boolean sendDocumentMessage(String toPhone, String documentUrl, String fileName, String caption) {
        if (toPhone == null || toPhone.isBlank() || documentUrl == null || documentUrl.isBlank()) {
            return false;
        }
        String cleanPhone = toPhone.replaceAll("[^0-9]", "");
        if (cleanPhone.length() == 10) cleanPhone = "91" + cleanPhone;

        String safeFileName = (fileName != null && !fileName.isBlank()) ? fileName : "Invoice.pdf";
        String safeCaption = (caption != null) ? caption : "";

        if (metaEnabled || isMetaConfigured()) {
            boolean metaSuccess = sendDocumentUrlViaMetaCloudApi(cleanPhone, documentUrl, safeFileName, safeCaption);
            if (metaSuccess) return true;
        }

        return sendDocumentUrlViaLocalGateway(cleanPhone, documentUrl, safeFileName, safeCaption);
    }

    private boolean sendDocumentViaLocalGateway(String cleanPhone, byte[] documentBytes, String fileName, String caption) {
        try {
            String base64 = java.util.Base64.getEncoder().encodeToString(documentBytes);
            String docEndpoint = localGatewayUrl != null && localGatewayUrl.endsWith("/send")
                    ? localGatewayUrl.substring(0, localGatewayUrl.length() - 5) + "/send-document"
                    : "http://localhost:3001/send-document";

            String jsonPayload = String.format(
                    "{\"to\":\"%s\",\"documentBase64\":\"%s\",\"fileName\":%s,\"caption\":%s}",
                    cleanPhone,
                    base64,
                    escapeJson(fileName),
                    escapeJson(caption)
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(docEndpoint))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(10))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("✅ [WhatsApp Gateway Document] PDF invoice dispatched successfully to {}", cleanPhone);
                return true;
            } else {
                log.warn("Local WhatsApp Gateway document dispatch returned status {}: {}", response.statusCode(), response.body());
                return false;
            }
        } catch (Exception e) {
            log.warn("Local WhatsApp Gateway document dispatch failed: {}", e.getMessage());
            return false;
        }
    }

    private boolean sendDocumentUrlViaLocalGateway(String cleanPhone, String documentUrl, String fileName, String caption) {
        try {
            String docEndpoint = localGatewayUrl != null && localGatewayUrl.endsWith("/send")
                    ? localGatewayUrl.substring(0, localGatewayUrl.length() - 5) + "/send-document"
                    : "http://localhost:3001/send-document";

            String jsonPayload = String.format(
                    "{\"to\":\"%s\",\"documentUrl\":%s,\"fileName\":%s,\"caption\":%s}",
                    cleanPhone,
                    escapeJson(documentUrl),
                    escapeJson(fileName),
                    escapeJson(caption)
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(docEndpoint))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(10))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (Exception e) {
            log.warn("Local WhatsApp Gateway document url dispatch failed: {}", e.getMessage());
            return false;
        }
    }

    private boolean sendDocumentUrlViaMetaCloudApi(String cleanPhone, String documentUrl, String fileName, String caption) {
        try {
            String endpoint = String.format("https://graph.facebook.com/%s/%s/messages",
                    metaApiVersion != null && !metaApiVersion.isBlank() ? metaApiVersion : "v20.0",
                    metaPhoneNumberId.trim());

            String jsonPayload = String.format(
                    "{\"messaging_product\":\"whatsapp\",\"recipient_type\":\"individual\",\"to\":\"%s\",\"type\":\"document\",\"document\":{\"link\":%s,\"filename\":%s,\"caption\":%s}}",
                    cleanPhone,
                    escapeJson(documentUrl),
                    escapeJson(fileName),
                    escapeJson(caption != null ? caption : "")
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Authorization", "Bearer " + metaAccessToken.trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (Exception e) {
            log.error("❌ [Meta Cloud API Document] Exception: {}", e.getMessage());
            return false;
        }
    }


    private boolean sendViaLocalGateway(String cleanPhone, String message) {
        return sendViaLocalGateway(cleanPhone, message, null);
    }

    private boolean sendViaLocalGateway(String cleanPhone, String message, String imageUrl) {
        try {
            String jsonPayload;
            if (imageUrl != null && !imageUrl.isBlank()) {
                jsonPayload = String.format("{\"to\": \"%s\", \"message\": %s, \"imageUrl\": %s}",
                        cleanPhone,
                        escapeJson(message),
                        escapeJson(imageUrl));
            } else {
                jsonPayload = String.format("{\"to\": \"%s\", \"message\": %s}",
                        cleanPhone,
                        escapeJson(message));
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(localGatewayUrl))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(5))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("WhatsApp notification dispatched successfully via Local Gateway to {}", cleanPhone);
                return true;
            } else {
                log.warn("Local WhatsApp Gateway returned status {}: {}", response.statusCode(), response.body());
                return false;
            }
        } catch (Exception e) {
            log.warn("Local WhatsApp Gateway dispatch failed: {}", e.getMessage());
            return false;
        }
    }

    private String escapeJson(String raw) {
        if (raw == null) return "\"\"";
        return "\"" + raw.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t") + "\"";
    }
}


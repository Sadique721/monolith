package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.CaptchaDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class CaptchaService {

    private static final String CHAR_POOL = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 5;
    private static final long EXPIRY_MILLIS = 5 * 60 * 1000L;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, CaptchaRecord> cache = new ConcurrentHashMap<>();

    private record CaptchaRecord(String code, long expiry) {}

    public CaptchaDTO generateCaptcha() {
        String captchaId = UUID.randomUUID().toString();
        StringBuilder codeBuilder = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            int idx = random.nextInt(CHAR_POOL.length());
            codeBuilder.append(CHAR_POOL.charAt(idx));
        }
        String code = codeBuilder.toString();
        cache.put(captchaId, new CaptchaRecord(code, System.currentTimeMillis() + EXPIRY_MILLIS));

        String svg = renderSvg(code);
        return new CaptchaDTO(captchaId, svg);
    }

    public boolean validateCaptcha(String captchaId, String userInput) {
        if (captchaId == null || captchaId.isBlank() || userInput == null || userInput.isBlank()) {
            return false;
        }
        CaptchaRecord record = cache.remove(captchaId);
        if (record == null) {
            return false;
        }
        if (System.currentTimeMillis() > record.expiry()) {
            return false;
        }
        return record.code().equalsIgnoreCase(userInput.trim());
    }

    @Scheduled(fixedDelay = 300_000)
    public void cleanupExpiredCaptchas() {
        long now = System.currentTimeMillis();
        int count = 0;
        for (Iterator<Map.Entry<String, CaptchaRecord>> it = cache.entrySet().iterator(); it.hasNext(); ) {
            if (it.next().getValue().expiry() < now) {
                it.remove();
                count++;
            }
        }
        if (count > 0) {
            log.debug("Evicted {} expired captchas from cache.", count);
        }
    }

    private String renderSvg(String code) {
        int width = 200;
        int height = 60;
        StringBuilder sb = new StringBuilder();

        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ")
          .append(width).append(" ").append(height)
          .append("\" width=\"").append(width).append("\" height=\"").append(height)
          .append("\" style=\"border-radius: 12px; background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%); user-select: none;\">");

        for (int i = 0; i < 4; i++) {
            int x1 = random.nextInt(width);
            int y1 = random.nextInt(height);
            int x2 = random.nextInt(width);
            int y2 = random.nextInt(height);
            String[] colors = new String[]{"#6366f1", "#8b5cf6", "#ec4899", "#38bdf8", "#10b981"};
            String color = colors[random.nextInt(colors.length)];
            sb.append("<line x1=\"").append(x1).append("\" y1=\"").append(y1)
              .append("\" x2=\"").append(x2).append("\" y2=\"").append(y2)
              .append("\" stroke=\"").append(color).append("\" stroke-width=\"1.5\" stroke-opacity=\"0.45\" />");
        }

        for (int i = 0; i < 24; i++) {
            int cx = random.nextInt(width);
            int cy = random.nextInt(height);
            int r = random.nextInt(2) + 1;
            sb.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy)
              .append("\" r=\"").append(r).append("\" fill=\"#94a3b8\" fill-opacity=\"0.35\" />");
        }

        String[] charColors = new String[]{"#38bdf8", "#818cf8", "#f472b6", "#4ade80", "#fbbf24", "#c084fc"};
        int charSpacing = (width - 40) / code.length();

        for (int i = 0; i < code.length(); i++) {
            char ch = code.charAt(i);
            int x = 24 + (i * charSpacing) + random.nextInt(8) - 4;
            int y = 40 + random.nextInt(8) - 4;
            int angle = random.nextInt(40) - 20;
            String color = charColors[i % charColors.length];

            sb.append("<text x=\"").append(x).append("\" y=\"").append(y)
              .append("\" font-family=\"'Segoe UI', Roboto, sans-serif\" font-size=\"28\" font-weight=\"bold\" fill=\"").append(color)
              .append("\" transform=\"rotate(").append(angle).append(" ").append(x).append(" ").append(y).append(")\"")
              .append(" filter=\"drop-shadow(0 2px 4px rgba(0,0,0,0.5))\">")
              .append(ch)
              .append("</text>");
        }

        sb.append("</svg>");
        return sb.toString();
    }
}

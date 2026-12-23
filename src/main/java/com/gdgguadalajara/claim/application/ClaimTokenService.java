package com.gdgguadalajara.claim.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ClaimTokenService {

    public static final int WINDOW_SECONDS = 30;
    private static final String CODE_CHARS = "abcdefghjkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    public String generateShortCode(int length) {
        var sb = new StringBuilder(length);
        for (int i = 0; i < length; i++)
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        return sb.toString();
    }

    public String generateSecret() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String currentRotatingToken(String secret, Instant now) {
        long window = now.getEpochSecond() / WINDOW_SECONDS;
        return computeWindowToken(secret, window);
    }

    public int secondsRemainingInWindow(Instant now) {
        long elapsed = now.getEpochSecond() % WINDOW_SECONDS;
        return (int) (WINDOW_SECONDS - elapsed);
    }

    public boolean verifyRotatingToken(String secret, String candidate, Instant now) {
        if (candidate == null || candidate.isBlank())
            return false;
        long currentWindow = now.getEpochSecond() / WINDOW_SECONDS;
        // Accept current window and previous window as grace margin when attendees scan
        return constantTimeEquals(computeWindowToken(secret, currentWindow), candidate)
                || constantTimeEquals(computeWindowToken(secret, currentWindow - 1), candidate);
    }

    private String computeWindowToken(String secret, long window) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(Long.toString(window).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest).substring(0, 12);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo generar el token rotativo", e);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}

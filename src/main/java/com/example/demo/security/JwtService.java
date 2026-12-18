package com.example.demo.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Minimal HS256 JSON Web Token implementation (header.payload.signature) so the
 * project needs no extra dependency. Mirrors the JWT login described in the report.
 */
@Component
public class JwtService {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final byte[] secret;
    private final long expirationMinutes;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-minutes:120}") long expirationMinutes) {
        if (secret == null || secret.length() < 16) {
            throw new IllegalStateException("app.jwt.secret (set JWT_SECRET) must be at least 16 characters");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMinutes = expirationMinutes;
    }

    public long getExpirationMinutes() {
        return expirationMinutes;
    }

    public String generateToken(String subject, String role) {
        long issuedAt = Instant.now().getEpochSecond();
        long expiresAt = issuedAt + expirationMinutes * 60;
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = encode("{\"sub\":\"" + escape(subject) + "\",\"role\":\"" + escape(role)
                + "\",\"iat\":" + issuedAt + ",\"exp\":" + expiresAt + "}");
        String signingInput = header + "." + payload;
        return signingInput + "." + encode(sign(signingInput));
    }

    public TokenClaims parse(String token) {
        if (token == null) {
            throw new IllegalArgumentException("Missing token");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Malformed token");
        }
        String signingInput = parts[0] + "." + parts[1];
        byte[] expected = sign(signingInput);
        byte[] actual;
        try {
            actual = DECODER.decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Malformed token signature");
        }
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new IllegalArgumentException("Invalid token signature");
        }
        String payload;
        try {
            payload = new String(DECODER.decode(parts[1]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Malformed token payload");
        }
        long expiresAt = Long.parseLong(claim(payload, "exp"));
        if (Instant.now().getEpochSecond() >= expiresAt) {
            throw new IllegalArgumentException("Token expired");
        }
        return new TokenClaims(claim(payload, "sub"), claim(payload, "role"), expiresAt);
    }

    private byte[] sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to sign token", ex);
        }
    }

    private static String encode(String value) {
        return ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String encode(byte[] value) {
        return ENCODER.encodeToString(value);
    }

    private static String claim(String json, String name) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(name) + "\"\\s*:\\s*\"?([^\",}]+)\"?")
                .matcher(json);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Missing token claim: " + name);
        }
        return matcher.group(1).trim();
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public record TokenClaims(String subject, String role, long expiresAtEpochSecond) {

    }
}
package com.example.demo.library;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

/**
 * Creates and checks the short-lived links that let a borrower read an online
 * copy of a book. The link is signed with the app secret, so nobody can change
 * the loan it belongs to, and it stops working after a few minutes.
 */
@Component
public class ReadTicketService {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    /** A link never lasts longer than one day, even if the property is too large. */
    private static final long MAX_LIFETIME_MINUTES = 24 * 60;

    private final byte[] secret;
    private final long lifetimeMinutes;

    public ReadTicketService(@Value("${app.jwt.secret}") String secret,
                             @Value("${app.library.read-link-minutes:60}") long lifetimeMinutes) {
        if (secret == null || secret.length() < 16) {
            throw new IllegalStateException("app.jwt.secret (set JWT_SECRET) must be at least 16 characters");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.lifetimeMinutes = Math.max(1, Math.min(lifetimeMinutes, MAX_LIFETIME_MINUTES));
    }

    public long getLifetimeMinutes() {
        return lifetimeMinutes;
    }

    /** Build a new link ticket for a loan, with the time it stops working. */
    public IssuedReadTicket create(long issueId, long userId) {
        long expiresAt = Instant.now().getEpochSecond() + lifetimeMinutes * 60;
        String payload = encode((issueId + ":" + userId + ":" + expiresAt).getBytes(StandardCharsets.UTF_8));
        return new IssuedReadTicket(payload + "." + encode(sign(payload)), expiresAt);
    }

    /** Check the signature and the age of a ticket, then return what it stands for. */
    public ReadTicket parse(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            throw new IllegalArgumentException("The read link is missing its ticket.");
        }
        int dot = ticket.indexOf('.');
        if (dot <= 0 || dot != ticket.lastIndexOf('.')) {
            throw new IllegalArgumentException("This read link is not valid.");
        }
        String payload = ticket.substring(0, dot);
        byte[] actual;
        try {
            actual = DECODER.decode(ticket.substring(dot + 1));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("This read link is not valid.", ex);
        }
        if (!MessageDigest.isEqual(sign(payload), actual)) {
            throw new IllegalArgumentException("This read link is not valid.");
        }
        String text;
        try {
            text = new String(DECODER.decode(payload), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("This read link is not valid.", ex);
        }
        String[] parts = text.split(":");
        if (parts.length != 3) {
            throw new IllegalArgumentException("This read link is not valid.");
        }
        long issueId;
        long userId;
        long expiresAt;
        try {
            issueId = Long.parseLong(parts[0]);
            userId = Long.parseLong(parts[1]);
            expiresAt = Long.parseLong(parts[2]);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("This read link is not valid.", ex);
        }
        if (Instant.now().getEpochSecond() >= expiresAt) {
            throw new IllegalArgumentException("This read link has expired. Open the Library section again to get a new one.");
        }
        return new ReadTicket(issueId, userId, expiresAt);
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to sign the read link", ex);
        }
    }

    private static String encode(byte[] value) {
        return ENCODER.encodeToString(value);
    }

    public record IssuedReadTicket(String ticket, long expiresAtEpochSecond) {

    }

    public record ReadTicket(long issueId, long userId, long expiresAtEpochSecond) {

    }
}
package com.soundemotion.comment;

import com.soundemotion.common.ApiException;
import com.soundemotion.security.SecurityProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class CursorCodec {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final byte[] secret;

    public CursorCodec(SecurityProperties properties) {
        this.secret = properties.cursorSecret().getBytes(StandardCharsets.UTF_8);
    }

    public String encode(Instant createdAt, String id) {
        String payload = createdAt.getEpochSecond() + ":" + createdAt.getNano() + ":" + id;
        byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
        String payloadPart = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadBytes);
        String signaturePart = Base64.getUrlEncoder().withoutPadding().encodeToString(hmac(payloadBytes));
        return payloadPart + "." + signaturePart;
    }

    public DecodedCursor decode(String cursor) {
        try {
            if (cursor == null || cursor.isBlank() || cursor.length() > 512) {
                throw ApiException.invalidCursor();
            }
            String[] parts = cursor.split("\\.", -1);
            if (parts.length != 2) {
                throw ApiException.invalidCursor();
            }
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[0]);
            byte[] signatureBytes = Base64.getUrlDecoder().decode(parts[1]);
            if (!MessageDigest.isEqual(hmac(payloadBytes), signatureBytes)) {
                throw ApiException.invalidCursor();
            }
            String payload = new String(payloadBytes, StandardCharsets.UTF_8);
            String[] values = payload.split(":", -1);
            if (values.length != 3 || values[2].isBlank() || values[2].length() > 40) {
                throw ApiException.invalidCursor();
            }
            long epochSecond = Long.parseLong(values[0]);
            int nano = Integer.parseInt(values[1]);
            if (nano < 0 || nano >= 1_000_000_000) {
                throw ApiException.invalidCursor();
            }
            return new DecodedCursor(Instant.ofEpochSecond(epochSecond, nano), values[2]);
        } catch (ApiException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw ApiException.invalidCursor();
        }
    }

    private byte[] hmac(byte[] payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("无法计算游标签名", ex);
        }
    }

    public record DecodedCursor(Instant createdAt, String lastId) {
    }
}

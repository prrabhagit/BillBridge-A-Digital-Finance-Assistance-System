package com.billbridge.security;

import com.billbridge.config.AppProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Keyed hash (HMAC-SHA256) for national ID numbers. ID numbers have low entropy, so a plain hash could be
 * brute-forced from a database leak; the secret key (kept outside the database) prevents that.
 */
@Component
public class HmacHasher {

    private final SecretKeySpec key;

    @Autowired
    public HmacHasher(AppProperties props) {
        this(props.identity().hmacKey());
    }

    public HmacHasher(String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("IDENTITY_HMAC_KEY must be set and at least 32 bytes long");
        }
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public String hash(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}

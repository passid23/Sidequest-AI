package at.htl.sidequest.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/** Minimale JWT-Implementierung (HS256) fuer das Anmelde-Token. */
@Service
public class JwtService {

    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final byte[] secret;
    private final Duration validity;

    public JwtService(@Value("${sidequest.jwt.secret}") String secret,
                      @Value("${sidequest.jwt.validity-days}") int validityDays) {
        if (secret.length() < 32) {
            throw new IllegalStateException("sidequest.jwt.secret muss mindestens 32 Zeichen lang sein");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.validity = Duration.ofDays(validityDays);
    }

    public String createToken(long userId) {
        long now = Instant.now().getEpochSecond();
        String payload = "{\"sub\":\"" + userId + "\",\"iat\":" + now + ",\"exp\":" + (now + validity.toSeconds()) + "}";
        String unsigned = encode(HEADER) + "." + encode(payload);
        return unsigned + "." + ENCODER.encodeToString(sign(unsigned));
    }

    /** Liefert die User-ID, wenn das Token gueltig und nicht abgelaufen ist. */
    public Optional<Long> parseUserId(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }
            byte[] expected = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(expected, DECODER.decode(parts[2]))) {
                return Optional.empty();
            }
            JsonNode payload = JSON.readTree(new String(DECODER.decode(parts[1]), StandardCharsets.UTF_8));
            if (payload.path("exp").asLong(0) < Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            return Optional.of(Long.parseLong(payload.path("sub").asString()));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static String encode(String json) {
        return ENCODER.encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}

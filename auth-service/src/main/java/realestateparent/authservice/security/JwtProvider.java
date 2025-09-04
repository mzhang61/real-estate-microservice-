package realestateparent.authservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import realestateparent.authservice.entities.Role;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Set;

@Component
public class JwtProvider {

    private final SecretKey key;
    private final String issuer;
    private final long accessTtl;
    private final long refreshTtl;

    public JwtProvider(
            @Value("${jwt.secret}") String secret, // Base64 string OR raw text (>= 32 bytes)
            @Value("${jwt.issuer}") String issuer,
            @Value("${jwt.access-token-ttl-seconds}") long accessTtl,
            @Value("${jwt.refresh-token-ttl-seconds}") long refreshTtl
    ) {
        this.key = buildKey(secret);
        this.issuer = issuer;
        this.accessTtl = accessTtl;
        this.refreshTtl = refreshTtl;
    }

    /**
     * Try Base64 first; if it fails, treat the secret as raw text (must be >= 32 bytes for HS256).
     */
    private static SecretKey buildKey(String secret) {
        // Trim to avoid accidental trailing spaces/newlines from YAML
        String trimmed = secret == null ? "" : secret.trim();

        // 1) Try Base64
        try {
            byte[] decoded = Decoders.BASE64.decode(trimmed);
            if (decoded.length >= 32) {
                return Keys.hmacShaKeyFor(decoded);
            }
            // If Base64 decoded but too short, fall through to raw check for a clearer error.
        } catch (Exception ignored) {
            // Not valid Base64; will try raw bytes next.
        }

        // 2) Fallback: raw UTF-8 bytes
        byte[] raw = trimmed.getBytes(StandardCharsets.UTF_8);
        if (raw.length < 32) {
            throw new IllegalArgumentException(
                    "jwt.secret must be either a valid Base64 string or a raw string at least 32 bytes long.");
        }
        return Keys.hmacShaKeyFor(raw);
    }

    /**
     * Create an access token with subject=userId and useful claims.
     */
    public String generateAccessToken(Long userId, String email, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuer(issuer)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessTtl)))
                .claim("email", email)
                .claim("role", role.name())
                .claim("typ", "access")
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Create a refresh token; mark with typ=refresh.
     */
    public String generateRefreshToken(Long userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuer(issuer)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(refreshTtl)))
                .claim("typ", "refresh")
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Parse & verify a signed JWT and return its claims.
     */
    public Jws<Claims> parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token);
    }
}
package userservice.userservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Component
public class JwtAuthFilter implements Filter {

    private final SecretKey key;
    private final String issuer;

    public JwtAuthFilter(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.issuer}") String issuer
    ) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.issuer = issuer;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7);
            try {
                Claims claims = Jwts.parser()
                        .requireIssuer(issuer)
                        .verifyWith(key)
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                // principal = JWT "sub" (auth user id as String)
                String sub = claims.getSubject();

                // Accept both:
                //   roles: ["BUYER","ADMIN"]  (array)
                //   role:  "BUYER"            (single string)
                List<String> roles = extractRoles(claims);

                var authorities = roles.stream()
                        .filter(r -> r != null && !r.isBlank())
                        .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                        .toList();

                var authToken = new UsernamePasswordAuthenticationToken(sub, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authToken);
            } catch (Exception ignore) {
                // leave unauthenticated; downstream security will return 401 if required
            }
        }
        chain.doFilter(req, res);
    }

    /**
     * Safely extract roles claim from JWT:
     * - If "roles" exists and is a collection, convert each element to String.
     * - Else if "role" exists and is a single string, wrap it into a list.
     * - Else return an empty list.
     */
    private static List<String> extractRoles(Claims claims) {
        Object rolesObj = claims.get("roles");
        if (rolesObj instanceof Collection<?> coll) {
            List<String> out = new ArrayList<>(coll.size());
            for (Object o : coll) {
                if (o != null) out.add(String.valueOf(o));
            }
            return out;
        }
        Object roleObj = claims.get("role");
        if (roleObj != null) {
            return List.of(String.valueOf(roleObj));
        }
        return List.of();
    }
}
package realestateparent.authservice.config;

import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class SecurityConfig {

    // === Password encoding for registration/login ===
    @Bean
    public PasswordEncoder passwordEncoder() {
        // Use BCrypt; it automatically prefixes {bcrypt} and is safe by default
        return new BCryptPasswordEncoder();
    }

    // === JWT decoder using your Base64 secret from application.yml ===
    @Bean
    public JwtDecoder jwtDecoder(@Value("${jwt.secret}") String base64Secret) {
        // Decode Base64 to real key bytes (must match the signing side exactly)
        byte[] keyBytes = Decoders.BASE64.decode(base64Secret);
        SecretKey key = Keys.hmacShaKeyFor(keyBytes);
        return NimbusJwtDecoder.withSecretKey(key).build();
    }

    // === Security filter chain: stateless + bearer JWT ===
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                // Stateless API (no HTTP session)
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Public endpoints (registration/login/health), everything else requires JWT
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        .anyRequest().authenticated()
                )

                // Enable OAuth2 resource server with JWT support
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> {
                    // Map "role" claim to ROLE_* authority
                    jwt.jwtAuthenticationConverter(this::jwtToAuth);
                }))

                // No form login / basic auth for APIs
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(httpBasic -> { })

                .build();
    }

    // Convert "role":"BUYER" -> ROLE_BUYER, and use sub as principal
    private AbstractAuthenticationToken jwtToAuth(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        String email = jwt.getClaimAsString("email");  // use email from token
        List<GrantedAuthority> auths = new ArrayList<>();
        if (role != null) {
            auths.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        // Use email as principal instead of sub
        return new JwtAuthenticationToken(jwt, auths, email);
    }
}
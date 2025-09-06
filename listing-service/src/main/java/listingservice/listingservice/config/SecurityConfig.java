package listingservice.listingservice.config;


import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Value("${jwt.issuer}")
    private String issuer;

    @Value("${jwt.secret}")
    private String base64Secret;

    private SecretKey secretKey;

    @PostConstruct
    void init() {
        byte[] keyBytes = Base64.getDecoder().decode(base64Secret);
        this.secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey).build();
        // 可选：严格校验 iss
        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuer);
        decoder.setJwtValidator(withIssuer);
        return decoder;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(reg -> reg
                        // Public reads
                        .requestMatchers("/api/listings/search").permitAll()
                        .requestMatchers("/api/listings/*").permitAll()
                        .requestMatchers("/actuator/**").permitAll()

                        // Agent-only writes
                        .requestMatchers("/api/listings").hasRole("AGENT")      // POST
                        .requestMatchers("/api/listings/**").hasRole("AGENT")   // PUT/DELETE
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> {
                    jwt.jwtAuthenticationConverter(this::toAuth);
                    jwt.decoder(jwtDecoder());
                }))
                .build();
    }

    // 把 JWT 的 "role" 声明转换成 ROLE_*
    private AbstractAuthenticationToken toAuth(Jwt jwt) {
        String role = jwt.getClaimAsString("role");   // 你的 auth-service 里发的 role
        List<SimpleGrantedAuthority> auths = new ArrayList<>();
        if (role != null && !role.isBlank()) {
            auths.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        // 用 sub 作为 principal（即 authUserId）
        return new JwtAuthenticationToken(jwt, auths, jwt.getSubject());
    }
}
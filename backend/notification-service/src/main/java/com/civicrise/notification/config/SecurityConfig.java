package com.civicrise.notification.config;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
@Configuration
public class SecurityConfig{
 @Bean SecretKey jwtSecretKey(@Value("${app.jwt.secret}")String secret){
  byte[] b=secret.getBytes(StandardCharsets.UTF_8);if(b.length<32)throw new IllegalStateException("JWT secret must be at least 32 bytes.");
  return new SecretKeySpec(b,"HmacSHA256");
 }
 @Bean JwtDecoder jwtDecoder(SecretKey key,@Value("${app.jwt.issuer}")String issuer){
  NimbusJwtDecoder d=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
  d.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));return d;
 }
 @Bean SecurityFilterChain security(HttpSecurity http)throws Exception{
  return http.csrf(AbstractHttpConfigurer::disable).cors(cors->{})
   .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers(HttpMethod.OPTIONS,"/**").permitAll()
    .requestMatchers("/actuator/health","/actuator/info").permitAll()
    .requestMatchers("/v3/api-docs/**","/swagger-ui/**","/swagger-ui.html").permitAll()
    .requestMatchers("/api/notifications/**").authenticated().anyRequest().denyAll())
   .oauth2ResourceServer(o->o.jwt(jwt->{})).build();
 }
 @Bean CorsConfigurationSource cors(@Value("${app.cors.allowed-origins}")String origins){
  CorsConfiguration c=new CorsConfiguration();c.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).toList());
  c.setAllowedMethods(List.of("GET","PATCH","OPTIONS"));c.setAllowedHeaders(List.of("Authorization","Content-Type"));c.setAllowCredentials(true);
  UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;
 }
}

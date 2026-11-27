package com.civicrise.login.service;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import com.civicrise.login.dto.AuthDtos.*;
import com.civicrise.login.model.UserAccount;
import com.civicrise.login.model.UserAccount.Role;
import com.civicrise.login.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
@Service
public class AuthService {
 private final UserAccountRepository users; private final PasswordEncoder passwords;
 private final JwtEncoder encoder; private final String issuer; private final long minutes;
 public AuthService(UserAccountRepository users,PasswordEncoder passwords,JwtEncoder encoder,
  @Value("${app.jwt.issuer}") String issuer,@Value("${app.jwt.ttl-minutes}") long minutes) {
  this.users=users; this.passwords=passwords; this.encoder=encoder; this.issuer=issuer; this.minutes=minutes;
 }
 public AuthResponse register(RegisterRequest r) {
  String email=clean(r.email());
  if(users.existsByEmail(email)) throw conflict();
  UserAccount user=new UserAccount(null,r.fullName().trim(),email,passwords.encode(r.password()),Role.CITIZEN,Instant.now());
  try { return response(users.save(user)); } catch(DuplicateKeyException ex) { throw conflict(); }
 }
 public AuthResponse login(LoginRequest r) {
  UserAccount user=users.findByEmail(clean(r.email())).filter(u->passwords.matches(r.password(),u.passwordHash()))
   .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"The email or password is incorrect."));
  return response(user);
 }
 private AuthResponse response(UserAccount u) {
  Instant now=Instant.now();
  JwtClaimsSet claims=JwtClaimsSet.builder().issuer(issuer).issuedAt(now).expiresAt(now.plus(minutes,ChronoUnit.MINUTES))
   .subject(u.id()).claim("email",u.email()).claim("fullName",u.fullName()).claim("role",u.role().name())
   .claim("roles",List.of("ROLE_"+u.role().name())).build();
  String token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
  return new AuthResponse(token,"Bearer",minutes*60,new UserProfileResponse(u.id(),u.fullName(),u.email(),u.role().name()));
 }
 private String clean(String email) { return email.trim().toLowerCase(Locale.ROOT); }
 private ResponseStatusException conflict() { return new ResponseStatusException(HttpStatus.CONFLICT,"An account with this email already exists."); }
}

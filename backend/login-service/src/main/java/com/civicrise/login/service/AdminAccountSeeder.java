package com.civicrise.login.service;
import java.time.Instant;
import java.util.Locale;
import com.civicrise.login.model.UserAccount;
import com.civicrise.login.model.UserAccount.Role;
import com.civicrise.login.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
@Component
public class AdminAccountSeeder implements ApplicationRunner {
 private final UserAccountRepository users; private final PasswordEncoder passwords;
 private final String name,email,password;
 public AdminAccountSeeder(UserAccountRepository users,PasswordEncoder passwords,
  @Value("${app.admin.name:}") String name,@Value("${app.admin.email:}") String email,
  @Value("${app.admin.password:}") String password) {
  this.users=users; this.passwords=passwords; this.name=name; this.email=email; this.password=password;
 }
 public void run(ApplicationArguments args) {
  if(email.isBlank()||password.isBlank()) return;
  String normalized=email.trim().toLowerCase(Locale.ROOT);
  if(users.existsByEmail(normalized)) return;
  users.save(new UserAccount(null,name.isBlank()?"CivicRise Administrator":name.trim(),normalized,
   passwords.encode(password),Role.ADMIN,Instant.now()));
 }
}

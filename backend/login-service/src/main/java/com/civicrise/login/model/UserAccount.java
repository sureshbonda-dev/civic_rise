package com.civicrise.login.model;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document(collection="users")
public record UserAccount(@Id String id, String fullName, @Indexed(unique=true) String email,
                          String passwordHash, Role role, Instant createdAt) {
 public enum Role { CITIZEN, ADMIN }
}

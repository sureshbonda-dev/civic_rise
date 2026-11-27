package com.civicrise.login.dto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public final class AuthDtos {
 private AuthDtos() {}
 public record RegisterRequest(
  @NotBlank(message="Full name is required.") @Size(max=80) String fullName,
  @NotBlank(message="Email is required.") @Email @Size(max=254) String email,
  @NotBlank(message="Password is required.") @Size(min=10,max=72,message="Password must be between 10 and 72 characters.") String password) {}
 public record LoginRequest(@NotBlank @Email @Size(max=254) String email, @NotBlank String password) {}
 public record UserProfileResponse(String id,String fullName,String email,String role) {}
 public record AuthResponse(String accessToken,String tokenType,long expiresInSeconds,UserProfileResponse user) {}
}

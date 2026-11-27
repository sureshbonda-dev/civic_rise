package com.civicrise.login.controller;
import com.civicrise.login.dto.AuthDtos.*;
import com.civicrise.login.service.AuthService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Citizen registration, sign-in, and profile endpoints.")
public class AuthController {
 private final AuthService service;
 public AuthController(AuthService service) { this.service=service; }

 @Operation(summary = "Register a citizen account", description = "Creates a citizen account. The public registration endpoint cannot assign administrator access.")
 @ApiResponses({@ApiResponse(responseCode = "201", description = "Citizen account created and access token issued."),
  @ApiResponse(responseCode = "400", description = "Request fields failed validation."),
  @ApiResponse(responseCode = "409", description = "An account already exists for this email.")})
 @PostMapping("/register") public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest r) {
  return ResponseEntity.status(HttpStatus.CREATED).body(service.register(r));
 }

 @Operation(summary = "Sign in", description = "Validates credentials and returns a bearer JWT for subsequent requests.")
 @ApiResponses({@ApiResponse(responseCode = "200", description = "Credentials accepted; access token returned."),
  @ApiResponse(responseCode = "400", description = "Request fields failed validation."),
  @ApiResponse(responseCode = "401", description = "Email or password is incorrect.")})
 @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest r) { return service.login(r); }

 @Operation(summary = "Get current profile", description = "Returns the identity and role encoded in the supplied access token.",
  security = @SecurityRequirement(name = "bearerAuth"))
 @ApiResponses({@ApiResponse(responseCode = "200", description = "Authenticated profile returned."),
  @ApiResponse(responseCode = "401", description = "Token is missing, invalid, or expired.")})
 @GetMapping("/me") public UserProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
  return new UserProfileResponse(jwt.getSubject(),jwt.getClaimAsString("fullName"),jwt.getClaimAsString("email"),jwt.getClaimAsString("role"));
 }
}

package com.taxelea.focus.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService service;
    public AuthController(AuthService service) { this.service=service; }
    public record Register(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(max=100) String displayName, @NotBlank @Size(min=12,max=128) String password, @NotBlank @Size(max=100) String timezone) {}
    public record Login(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(max=128) String password) {}
    public record Refresh(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{43}") String refreshToken) {}
    public record Update(@NotBlank @Size(max=100) String displayName, @NotBlank @Size(max=100) String timezone) {}
    private static ResponseEntity<AuthService.Tokens> tokens(AuthService.Tokens t, HttpStatus status) { return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(t); }
    @PostMapping("/auth/register") public ResponseEntity<AuthService.Tokens> register(@Valid @RequestBody Register r) { return tokens(service.register(r.email(), r.displayName(), r.password(), r.timezone()), HttpStatus.CREATED); }
    @PostMapping("/auth/login") public ResponseEntity<AuthService.Tokens> login(@Valid @RequestBody Login r) { return tokens(service.login(r.email(),r.password()),HttpStatus.OK); }
    @PostMapping("/auth/refresh") public ResponseEntity<AuthService.Tokens> refresh(@Valid @RequestBody Refresh r) { return tokens(service.refresh(r.refreshToken()),HttpStatus.OK); }
    @PostMapping("/auth/logout") @ResponseStatus(HttpStatus.NO_CONTENT) public void logout(@Valid @RequestBody Refresh r) { service.logout(r.refreshToken()); }
    @GetMapping("/users/me") public AuthService.Profile profile(@AuthenticationPrincipal Jwt jwt) { return service.profile(UUID.fromString(jwt.getSubject())); }
    @PatchMapping("/users/me") public AuthService.Profile update(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Update r) { return service.update(UUID.fromString(jwt.getSubject()),r.displayName(),r.timezone()); }
}

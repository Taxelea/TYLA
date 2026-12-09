package com.taxelea.focus.auth;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final JdbcTemplate db;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final SecureRandom random = new SecureRandom();
    private final String dummyHash;
    public AuthService(JdbcTemplate db, PasswordEncoder passwords, JwtEncoder jwt) {
        this.db = db; this.passwords = passwords; this.jwt = jwt;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }
    public record Tokens(String accessToken, String refreshToken, long expiresIn, String tokenType) {}
    public record Profile(UUID id, String email, String displayName, String timezone) {}
    private record Account(UUID id, String hash) {}
    static String email(String s) { return s.strip().toLowerCase(Locale.ROOT); }
    static String zone(String s) {
        try { if (!ZoneId.getAvailableZoneIds().contains(s) && !s.equals("UTC")) throw new DateTimeException("Invalid zone"); return ZoneId.of(s).getId(); }
        catch (DateTimeException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use an IANA timezone such as Asia/Kolkata"); }
    }
    private static ResponseStatusException unauthorized() { return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials or refresh token"); }
    @Transactional public Tokens register(String email, String name, String password, String timezone) {
        UUID id = UUID.randomUUID();
        int inserted = db.update("insert into users(id,email,display_name,password_hash,timezone) values (?,?,?,?,?) on conflict(email) do nothing", id, email(email), name.strip(), passwords.encode(password), zone(timezone));
        if (inserted == 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        return issue(id);
    }
    @Transactional public Tokens login(String email, String password) {
        var accounts = db.query("select id,password_hash from users where email=?", (r,n) -> new Account(r.getObject(1, UUID.class), r.getString(2)), email(email));
        Account account = accounts.isEmpty() ? null : accounts.getFirst();
        boolean valid = passwords.matches(password, account == null ? dummyHash : account.hash());
        if (!valid || account == null) throw unauthorized();
        return issue(account.id());
    }
    @Transactional public Tokens refresh(String token) {
        // Atomic delete/return prevents two callers from using the same refresh token.
        var owners = db.query("delete from refresh_tokens where token_hash=? and expires_at>now() returning user_id", (r,n)->r.getObject(1,UUID.class), hash(token));
        if (owners.isEmpty()) throw unauthorized();
        return issue(owners.getFirst());
    }
    @Transactional public void logout(String token) { db.update("delete from refresh_tokens where token_hash=?", hash(token)); }
    public Profile profile(UUID id) {
        return db.query("select id,email,display_name,timezone from users where id=?", (r,n)->new Profile(r.getObject(1,UUID.class),r.getString(2),r.getString(3),r.getString(4)), id).stream().findFirst().orElseThrow(AuthService::unauthorized);
    }
    @Transactional public Profile update(UUID id, String name, String timezone) {
        if(db.update("update users set display_name=?,timezone=? where id=?", name.strip(), zone(timezone), id)==0) throw unauthorized();
        return profile(id);
    }
    private Tokens issue(UUID user) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).subject(user.toString()).audience(List.of(SecurityConfig.AUDIENCE)).issuedAt(now).expiresAt(now.plusSeconds(900)).id(UUID.randomUUID().toString()).build();
        String access = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        byte[] raw = new byte[32]; random.nextBytes(raw);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        db.update("insert into refresh_tokens(token_hash,user_id,expires_at) values (?,?,?)",hash(refresh),user,OffsetDateTime.ofInstant(now.plus(30,java.time.temporal.ChronoUnit.DAYS),ZoneOffset.UTC));
        return new Tokens(access, refresh, 900, "Bearer");
    }
    static String hash(String raw) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}

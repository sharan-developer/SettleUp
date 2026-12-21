package com.settleup.service;

import static com.settleup.mapper.Views.*;
import static com.settleup.util.Check.*;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.*;
import com.nimbusds.jwt.*;
import com.settleup.dto.*;
import com.settleup.dto.Data.*;
import com.settleup.entity.*;
import com.settleup.repository.*;
import com.settleup.service.*;
import jakarta.servlet.http.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

  final Store db;
  final Users users;
  final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

  @Value("${JWT_SECRET}")
  String secret;

  @Value("${COOKIE_SECURE:true}")
  boolean secure;

  @jakarta.annotation.PostConstruct
  void validateKey() {
    check(
      secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length >= 32,
      "JWT_SECRET must contain at least 32 bytes"
    );
  }

  public Person register(Credentials c) {
    check(
      c.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length <=
        72,
      "Password exceeds 72 bytes"
    );
    check(c.name() != null && !c.name().isBlank(), "Enter a name");
    var p = new Person();
    p.name = c.name().trim();
    p.email = c.email().toLowerCase(Locale.ROOT);
    p.passwordHash = encoder.encode(c.password());
    return db.add(p);
  }

  public Person login(Credentials c) {
    var p = users.findByEmail(c.email().toLowerCase(Locale.ROOT));
    allow(p.isPresent() && encoder.matches(c.password(), p.get().passwordHash));
    return p.get();
  }

  public String cookie(HttpServletRequest req, String name) {
    if (req.getCookies() != null) for (var c : req.getCookies())
      if (name.equals(c.getName())) return c.getValue();
    return "";
  }

  void set(HttpServletResponse res, String name, String value, long seconds) {
    res.addHeader(
      "Set-Cookie",
      ResponseCookie.from(name, value)
        .httpOnly(true)
        .secure(secure)
        .sameSite("Strict")
        .path(name.equals("access") ? "/" : "/api/auth")
        .maxAge(seconds)
        .build()
        .toString()
    );
  }

  @lombok.SneakyThrows
  void sign(
    HttpServletResponse res,
    SessionRecord s,
    String type,
    long seconds
  ) {
    var jwt = new SignedJWT(
      new JWSHeader(JWSAlgorithm.HS256),
      new JWTClaimsSet.Builder()
        .subject(s.user.id.toString())
        .jwtID(s.token)
        .issuer("settleup")
        .claim("type", type)
        .expirationTime(Date.from(Instant.now().plusSeconds(seconds)))
        .build()
    );
    jwt.sign(new MACSigner(secret));
    set(res, type, jwt.serialize(), seconds);
  }

  public void issue(Person p, HttpServletResponse res) {
    var s = new SessionRecord();
    s.user = p;
    s.token = UUID.randomUUID().toString();
    s.expiresAt = LocalDateTime.now().plusDays(14);
    db.add(s);
    sign(res, s, "access", 900);
    sign(res, s, "refresh", 1209600);
  }

  public SessionRecord verify(HttpServletRequest req, String type) {
    try {
      var jwt = SignedJWT.parse(cookie(req, type));
      if (
        !JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) ||
        !jwt.verify(new MACVerifier(secret))
      ) return null;
      var c = jwt.getJWTClaimsSet();
      if (
        !type.equals(c.getStringClaim("type")) ||
        !c.getExpirationTime().after(new Date())
      ) return null;
      return db
        .list(
          SessionRecord.class,
          "x.token=?1 and x.expiresAt>?2",
          c.getJWTID(),
          LocalDateTime.now()
        )
        .stream()
        .findFirst()
        .orElse(null);
    } catch (java.text.ParseException | JOSEException ex) {
      return null;
    }
  }

  public void end(
    HttpServletRequest req,
    HttpServletResponse res,
    boolean refresh
  ) {
    var s = verify(req, "refresh");
    if (s != null) {
      db.lock(SessionRecord.class, s.id);
      db.remove(s);
      if (refresh) issue(s.user, res);
    } else allow(!refresh);
    if (!refresh) {
      set(res, "access", "", 0);
      set(res, "refresh", "", 0);
    }
  }
}

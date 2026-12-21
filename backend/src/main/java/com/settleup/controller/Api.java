package com.settleup.controller;

import static com.settleup.mapper.Views.*;
import static com.settleup.util.Check.*;

import com.settleup.dto.*;
import com.settleup.dto.Data.*;
import com.settleup.entity.*;
import com.settleup.repository.*;
import com.settleup.service.*;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Transactional
public class Api {

  final AuthService auth;
  final UserService users;
  final GroupService groups;
  final ExpenseService bills;
  final SettlementService payments;
  final InvitationService invites;
  final Store db;
  final AnalyticsService analytics;
  final NotificationService notices;

  Person me() {
    return users.current();
  }

  GroupView group(long id) {
    return groups.view(groups.access(me(), id, false));
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/auth/csrf")
  public String csrf(org.springframework.security.web.csrf.CsrfToken token) {
    return token.getToken();
  }

  @PostMapping("/auth/register")
  public void register(
    @Valid @RequestBody Credentials c,
    HttpServletResponse res
  ) {
    auth.issue(auth.register(c), res);
  }

  @PostMapping("/auth/login")
  public void login(
    @Valid @RequestBody Credentials c,
    HttpServletResponse res
  ) {
    auth.issue(auth.login(c), res);
  }

  @PostMapping("/auth/refresh")
  public void refresh(HttpServletRequest req, HttpServletResponse res) {
    auth.end(req, res, true);
  }

  @PostMapping("/auth/logout")
  public void logout(HttpServletRequest req, HttpServletResponse res) {
    auth.end(req, res, false);
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/users/me")
  public Object profile() {
    var p = me();
    return Map.of(
      "user",
      user(p),
      "email",
      p.email,
      "currency",
      p.preferredCurrency
    );
  }

  @PutMapping("/users/me")
  public void edit(@Valid @RequestBody Profile form) {
    var p = me();
    p.name = form.name();
    p.avatarUrl = form.avatarUrl();
    p.updatedAt = LocalDateTime.now();
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/groups")
  public List<GroupView> all() {
    return groups.all(me());
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/groups/{id}")
  public GroupView get(@PathVariable long id) {
    return group(id);
  }

  @PostMapping("/groups")
  public long create(@Valid @RequestBody GroupForm f) {
    return groups.save(me(), null, f);
  }

  @PutMapping("/groups/{id}")
  public long update(@PathVariable long id, @Valid @RequestBody GroupForm f) {
    return groups.save(me(), id, f);
  }

  @DeleteMapping("/groups/{id}")
  public void archive(@PathVariable long id) {
    groups.archive(me(), id);
  }

  @PostMapping("/groups/{id}/members")
  public void add(@PathVariable long id, @Valid @RequestBody Address a) {
    var g = groups.own(me(), id);
    var p = users.lookup(a.email());
    allow(
      users
        .links(me())
        .stream()
        .anyMatch(
          f ->
            f.status.equals("Accepted") &&
            (f.requester.id.equals(p.id) || f.receiver.id.equals(p.id))
        )
    );
    groups.join(g, p);
  }

  @DeleteMapping("/groups/{id}/members/{uid}")
  public void remove(@PathVariable long id, @PathVariable long uid) {
    groups.remove(me(), id, uid);
  }

  @PostMapping("/groups/{id}/invitations")
  public String link(@PathVariable long id) {
    return invites.issue(me(), id);
  }

  @PostMapping("/invitations/{token}")
  public long join(@PathVariable String token) {
    return invites.accept(me(), token);
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/groups/{id}/expenses")
  public Object expenses(@PathVariable long id) {
    return group(id).expenses();
  }

  @PostMapping("/groups/{id}/expenses")
  public long add(@PathVariable long id, @Valid @RequestBody Bill b) {
    return bills.save(me(), id, null, b);
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/expenses/{id}")
  public Object read(@PathVariable long id) {
    return bills.read(me(), id);
  }

  @PutMapping("/expenses/{id}")
  public long modify(@PathVariable long id, @Valid @RequestBody Bill b) {
    return bills.save(me(), 0, id, b);
  }

  @DeleteMapping("/expenses/{id}")
  public void delete(@PathVariable long id) {
    bills.delete(me(), id);
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/balances")
  public Object balances() {
    return all()
      .stream()
      .collect(Collectors.toMap(GroupView::id, GroupView::balances));
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/groups/{id}/balances")
  public Object balances(@PathVariable long id) {
    return group(id).balances();
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/groups/{id}/simplify-debts")
  public Plan plan(@PathVariable long id) {
    return group(id).plan();
  }

  @PostMapping("/settlements")
  public long settle(@Valid @RequestBody Repayment r) {
    return payments.record(me(), r);
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/settlements")
  public Object history() {
    return all()
      .stream()
      .flatMap(g -> g.payments().stream())
      .toList();
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/groups/{id}/settlements")
  public Object history(@PathVariable long id) {
    return group(id).payments();
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/activities")
  public Object activities() {
    return all()
      .stream()
      .flatMap(g -> g.activities().stream())
      .sorted(Comparator.comparing(Log::id).reversed())
      .toList();
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/groups/{id}/activities")
  public Object activities(@PathVariable long id) {
    return group(id).activities();
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/analytics/{mode:overview|monthly|categories}")
  public Object report(
    @PathVariable String mode,
    @RequestParam(required = false) LocalDate from,
    @RequestParam(required = false) LocalDate to,
    @RequestParam(required = false) Long groupId
  ) {
    return analytics.totals(all(), mode, from, to, groupId);
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping(value = "/analytics/export", produces = "text/csv;charset=UTF-8")
  public org.springframework.http.ResponseEntity<String> csv(
    @RequestParam(required = false) LocalDate from,
    @RequestParam(required = false) LocalDate to,
    @RequestParam(required = false) Long groupId
  ) {
    return org.springframework.http.ResponseEntity.ok()
      .header("Content-Disposition", "attachment; filename=settleup.csv")
      .body(analytics.csv(all(), from, to, groupId));
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/friends")
  public Object friends() {
    var p = me();
    return users
      .links(p)
      .stream()
      .map(f -> {
        boolean incoming = f.receiver.id.equals(p.id);
        var other = incoming ? f.requester : f.receiver;
        return Map.of(
          "id",
          f.id,
          "person",
          user(other),
          "email",
          other.email,
          "incoming",
          incoming,
          "status",
          f.status
        );
      })
      .toList();
  }

  @PostMapping("/friends")
  public void friend(@Valid @RequestBody Address a) {
    users.request(me(), users.lookup(a.email()));
  }

  @PutMapping("/friends/{id}")
  public void confirm(@PathVariable long id) {
    var f = db.lock(Friend.class, id);
    allow(f.receiver.id.equals(me().id) && f.status.equals("Pending"));
    f.status = "Accepted";
    notices.send(f.requester, me().name + " accepted your request");
  }

  @DeleteMapping("/friends/{id}")
  public void unfriend(@PathVariable long id) {
    var f = db.lock(Friend.class, id);
    allow(f.receiver.id.equals(me().id) || f.requester.id.equals(me().id));
    db.remove(f);
  }

  @Transactional(
    readOnly = true,
    isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
  )
  @GetMapping("/notifications")
  public Object notifications() {
    return db
      .list(Notice.class, "x.user=?1 order by x.id desc", me())
      .stream()
      .map(n -> Map.of("message", n.message, "read", n.isRead, "id", n.id))
      .toList();
  }

  @PutMapping("/notifications")
  public void seen() {
    db.list(Notice.class, "x.user=?1", me()).forEach(n -> n.isRead = true);
  }
}

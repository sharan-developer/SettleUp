package com.settleup.service;

import static com.settleup.mapper.Views.*;
import static com.settleup.util.Check.*;

import com.settleup.dto.*;
import com.settleup.dto.Data.*;
import com.settleup.entity.*;
import com.settleup.mapper.Views;
import com.settleup.repository.*;
import com.settleup.service.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupService {

  final Store db;
  final ActivityService log;
  final BalanceService balance;
  final DebtSimplificationService debts;

  public List<Member> members(Circle g) {
    return db.list(Member.class, "x.group=?1 order by x.id", g);
  }

  public Person person(Circle g, long id) {
    return members(g)
      .stream()
      .map(m -> m.user)
      .filter(p -> p.id == id)
      .findFirst()
      .orElseThrow(() -> new IllegalArgumentException("Select a group member"));
  }

  public Circle access(Person p, long id, boolean write) {
    var g = write ? db.lock(Circle.class, id) : db.get(Circle.class, id);
    allow(
      members(g)
        .stream()
        .anyMatch(m -> m.user.id.equals(p.id))
    );
    if (write) check(!g.archived, "Group archived");
    return g;
  }

  public Circle own(Person p, long id) {
    var g = access(p, id, true);
    allow(g.createdBy.id.equals(p.id));
    return g;
  }

  public void join(Circle g, Person p) {
    check(
      members(g)
        .stream()
        .noneMatch(m -> m.user.id.equals(p.id)),
      "Already a member"
    );
    var m = new Member();
    m.group = g;
    m.user = p;
    m.role = g.createdBy.id.equals(p.id) ? "OWNER" : "MEMBER";
    db.add(m);
    log.record(g, p, "joined the group");
  }

  public long save(Person p, Long id, GroupForm form) {
    var g = id == null ? new Circle() : own(p, id);
    g.name = form.name();
    g.category = form.category();
    g.description = form.description();
    g.updatedAt = LocalDateTime.now();
    if (id == null) {
      g.createdBy = p;
      db.add(g);
      join(g, p);
    } else log.record(g, p, "edited the group");
    return g.id;
  }

  public void archive(Person p, long id) {
    var g = own(p, id);
    check(
      view(g)
        .balances()
        .values()
        .stream()
        .allMatch(v -> v.signum() == 0),
      "Settle outstanding balances first"
    );
    g.archived = true;
    log.record(g, p, "archived the group");
  }

  public void remove(Person p, long id, long uid) {
    var g = own(p, id);
    check(p.id != uid, "Owner must stay in group");
    var m = db.one(Member.class, "x.group=?1 and x.user.id=?2", g, uid);
    check(
      view(g).balances().get(uid).signum() == 0,
      "Settle this member’s balance first"
    );
    log.record(g, p, "removed " + m.user.name);
    db.remove(m);
  }

  public List<GroupView> all(Person p) {
    return db
      .list(Member.class, "x.user=?1 order by x.id desc", p)
      .stream()
      .map(m -> view(m.group))
      .toList();
  }

  public GroupView view(Circle g) {
    var people = members(g)
      .stream()
      .map(m -> user(m.user))
      .toList();
    var shares = db
      .list(Share.class, "x.expense.group=?1", g)
      .stream()
      .collect(Collectors.groupingBy(s -> s.expense.id));
    var bills = db
      .list(
        Expense.class,
        "x.group=?1 order by x.expenseDate desc,x.id desc",
        g
      )
      .stream()
      .map(e -> bill(e, shares.get(e.id)))
      .toList();
    var payments = db
      .list(
        Payment.class,
        "x.group=?1 order by x.settlementDate desc,x.id desc",
        g
      )
      .stream()
      .map(Views::paid)
      .toList();
    var events = db
      .list(Event.class, "x.group=?1 order by x.id desc", g)
      .stream()
      .map(e -> new Log(e.id, g.id, e.description, e.createdAt))
      .toList();
    var raw = balance.original(bills, payments);
    var net = balance.net(raw);
    people.forEach(u -> net.putIfAbsent(u.id(), BigDecimal.ZERO));
    return new GroupView(
      g.id,
      g.name,
      g.description,
      g.category,
      g.createdBy.id,
      g.archived,
      people,
      bills,
      payments,
      events,
      net,
      debts.solve(net, raw)
    );
  }
}

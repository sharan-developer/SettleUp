package com.settleup.service;

import static com.settleup.mapper.Views.*;
import static com.settleup.util.Check.*;

import com.settleup.dto.*;
import com.settleup.dto.Data.*;
import com.settleup.entity.*;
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
public class ExpenseService {

  final Store db;
  final GroupService groups;
  final ExpenseSplitService splitter;
  final ActivityService log;

  public ExpenseView read(Person p, long id) {
    var e = db.get(Expense.class, id);
    groups.access(p, e.group.id, false);
    return bill(e, db.list(Share.class, "x.expense=?1", e));
  }

  private void clear(Expense e) {
    db.list(Share.class, "x.expense=?1", e).forEach(db::remove);
    db.flush();
  }

  private void active(Circle g) {
    var ids = groups
      .members(g)
      .stream()
      .map(m -> m.user.id)
      .toList();
    groups
      .view(g)
      .balances()
      .forEach((id, v) ->
        check(
          v.signum() == 0 || ids.contains(id),
          "Re-add former members before changing their balances"
        )
      );
  }

  public long save(Person p, long gid, Long id, Bill b) {
    var g = groups.access(
      p,
      id == null ? gid : db.get(Expense.class, id).group.id,
      true
    );
    var e = id == null ? new Expense() : db.lock(Expense.class, id);
    var parts = splitter.split(b.amount(), b.splitType(), b.splits());
    if (id != null) clear(e);
    e.group = g;
    e.title = b.title();
    e.amount = b.amount();
    e.paidBy = groups.person(g, b.paidBy());
    e.category = b.category();
    e.expenseDate = b.expenseDate();
    e.notes = b.notes();
    e.splitType = b.splitType();
    e.updatedAt = LocalDateTime.now();
    if (id == null) db.add(e);
    parts.forEach((uid, v) -> {
      var s = new Share();
      s.expense = e;
      s.user = groups.person(g, uid);
      s.shareAmount = v;
      if ("Percentage".equals(e.splitType)) s.percentage = b.splits().get(uid);
      db.add(s);
    });
    if (id != null) active(g);
    log.record(g, p, (id == null ? "added " : "edited ") + e.title);
    return e.id;
  }

  public void delete(Person p, long id) {
    var g = groups.access(p, db.get(Expense.class, id).group.id, true);
    var e = db.lock(Expense.class, id);
    clear(e);
    db.remove(e);
    db.flush();
    active(g);
    log.record(g, p, "deleted " + e.title);
  }
}

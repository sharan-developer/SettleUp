package com.settleup.mapper;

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

public class Views {

  public static User user(Person p) {
    return new User(p.id, p.name, p.avatarUrl);
  }

  public static Paid paid(Payment p) {
    return new Paid(
      p.id,
      p.group.id,
      user(p.sender),
      user(p.receiver),
      p.amount,
      p.paymentMethod,
      p.settlementDate,
      p.notes
    );
  }

  public static ExpenseView bill(Expense e, List<Share> rows) {
    var splits = new TreeMap<Long, BigDecimal>();
    var pct = new TreeMap<Long, BigDecimal>();
    for (var s : rows) {
      splits.put(s.user.id, s.shareAmount);
      if (s.percentage != null) pct.put(s.user.id, s.percentage);
    }
    return new ExpenseView(
      e.id,
      e.group.id,
      e.title,
      e.amount,
      e.category,
      user(e.paidBy),
      e.expenseDate,
      e.notes,
      e.splitType,
      splits,
      pct
    );
  }
}

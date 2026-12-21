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
public class AnalyticsService {

  public Map<String, BigDecimal> totals(
    List<GroupView> groups,
    String mode,
    LocalDate from,
    LocalDate to,
    Long groupId
  ) {
    var sums = new TreeMap<String, BigDecimal>();
    for (var g : groups)
      if (groupId == null || groupId == g.id()) for (var b : g.expenses())
        if (
          (from == null || !b.expenseDate().isBefore(from)) &&
          (to == null || !b.expenseDate().isAfter(to))
        ) {
          String key = switch (mode) {
            case "monthly" -> YearMonth.from(b.expenseDate()).toString();
            case "categories" -> b.category();
            default -> "total";
          };
          sums.merge(key, b.amount(), BigDecimal::add);
        }
    return sums;
  }

  String cell(String v) {
    return (
      "\"" +
      (v.matches("(?s)^[\\s]*[=+@-].*") ? "'" : "") +
      v.replace("\"", "\"\"") +
      "\""
    );
  }

  public String csv(
    List<GroupView> groups,
    LocalDate from,
    LocalDate to,
    Long groupId
  ) {
    var out = new StringBuilder("Date,Group,Expense,Category,Payer,INR\r\n");
    for (var g : groups)
      if (groupId == null || groupId == g.id()) for (var b : g.expenses())
        if (
          (from == null || !b.expenseDate().isBefore(from)) &&
          (to == null || !b.expenseDate().isAfter(to))
        ) out
          .append(
            String.join(
              ",",
              b.expenseDate().toString(),
              cell(g.name()),
              cell(b.title()),
              cell(b.category()),
              cell(b.paidBy().name()),
              b.amount().toPlainString()
            )
          )
          .append("\r\n");
    return out.toString();
  }
}

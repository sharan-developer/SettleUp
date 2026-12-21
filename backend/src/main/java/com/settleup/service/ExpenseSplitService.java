package com.settleup.service;

import static com.settleup.util.Check.*;

import com.settleup.dto.*;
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
public class ExpenseSplitService {

  public Map<Long, BigDecimal> split(
    BigDecimal amount,
    String mode,
    Map<Long, BigDecimal> input
  ) {
    check(
      amount.signum() > 0 && amount.scale() <= 2 && !input.isEmpty(),
      "Invalid amount or participants"
    );
    var result = new TreeMap<Long, BigDecimal>();
    var total = BigDecimal.ZERO;
    for (var v : input.values()) {
      check(v.signum() >= 0 && v.scale() <= 2, "Invalid share");
      total = total.add(v);
    }
    var divisor = switch (mode) {
      case "Equal" -> BigDecimal.valueOf(input.size());
      case "Exact" -> {
        check(total.compareTo(amount) == 0, "Shares must match amount");
        yield amount;
      }
      case "Percentage" -> {
        check(
          total.compareTo(BigDecimal.valueOf(100)) == 0,
          "Percentages must total 100"
        );
        yield total;
      }
      default -> throw new IllegalArgumentException("Unknown split");
    };
    // Round cumulative shares so each rounding error is carried into the next share.
    BigDecimal cumulative = BigDecimal.ZERO,
      previous = BigDecimal.ZERO;
    for (var entry : new TreeMap<>(input).entrySet()) {
      cumulative = cumulative.add(
        mode.equals("Equal") ? BigDecimal.ONE : entry.getValue()
      );
      var next = amount
        .multiply(cumulative)
        .divide(divisor, 2, RoundingMode.HALF_UP);
      result.put(entry.getKey(), next.subtract(previous));
      previous = next;
    }
    return result;
  }
}

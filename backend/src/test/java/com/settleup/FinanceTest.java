package com.settleup;

import static com.settleup.util.Check.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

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
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

class FinanceTest {

  ExpenseSplitService splits = new ExpenseSplitService();
  BalanceService balances = new BalanceService();
  DebtSimplificationService debts = new DebtSimplificationService();

  BigDecimal d(long n) {
    return BigDecimal.valueOf(n);
  }

  @Test
  void equal() {
    assertEquals(
      new BigDecimal("300.00"),
      splits
        .split(d(1200), "Equal", Map.of(1L, d(0), 2L, d(0), 3L, d(0), 4L, d(0)))
        .get(1L)
    );
  }

  @Test
  void rounding() {
    var r = splits.split(d(1), "Equal", Map.of(3L, d(0), 1L, d(0), 2L, d(0)));
    assertEquals("[0.33, 0.34, 0.33]", r.values().toString());
  }

  @Test
  void exact() {
    assertEquals(
      new BigDecimal("35.00"),
      splits.split(d(40), "Exact", Map.of(1L, d(5), 2L, d(35))).get(2L)
    );
  }

  @Test
  void percentage() {
    assertEquals(
      new BigDecimal("0.01"),
      splits
        .split(
          new BigDecimal("0.01"),
          "Percentage",
          Map.of(1L, d(50), 2L, d(50))
        )
        .get(1L)
    );
  }

  @Test
  void invalid() {
    for (String mode : List.of("Exact", "Percentage"))
      assertThrows(IllegalArgumentException.class, () ->
        splits.split(d(22), mode, Map.of(1L, d(7)))
      );
  }

  @Test
  void chain() {
    var rows = List.of(new Transfer(1, 2, d(500)), new Transfer(2, 3, d(500)));
    var net = balances.net(rows);
    assertEquals(d(0), net.get(2L));
    assertEquals(
      List.of(new Transfer(1, 3, d(500))),
      debts.solve(net, rows).suggestions()
    );
  }

  @Test
  void minimumBeatsGreedy() {
    var net = Map.of(1L, d(-8), 2L, d(-7), 3L, d(-5), 4L, d(12), 5L, d(8));
    var plan = debts.solve(net, List.of());
    assertEquals(3, plan.suggestions().size());
    assertEquals(net, balances.net(plan.suggestions()));
  }

  @Test
  void larger() {
    var net = new TreeMap<Long, BigDecimal>();
    for (long i = 1; i <= 12; i++) net.put(i, d(i % 2 == 0 ? 1 : -1));
    var p = debts.solve(net, List.of());
    assertEquals("Greedy optimized", p.method());
    assertEquals(net, balances.net(p.suggestions()));
  }

  @Test
  void nonMember() {
    Store store = mock(Store.class);
    var group = new Circle();
    when(store.get(Circle.class, 7)).thenReturn(group);
    var service = new GroupService(store, null, balances, debts);
    assertThrows(
      org.springframework.security.access.AccessDeniedException.class,
      () -> service.access(new Person(), 7, false)
    );
  }
}

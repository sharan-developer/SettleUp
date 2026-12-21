package com.settleup.service;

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
public class BalanceService {

  public List<Transfer> original(List<ExpenseView> bills, List<Paid> payments) {
    var rows = new ArrayList<Transfer>();
    for (var e : bills)
      e.splits().forEach((id, v) -> {
        if (id != e.paidBy().id() && v.signum() > 0) rows.add(
          new Transfer(id, e.paidBy().id(), v)
        );
      });
    for (var p : payments)
      rows.add(new Transfer(p.receiver().id(), p.sender().id(), p.amount()));
    return rows;
  }

  public Map<Long, BigDecimal> net(List<Transfer> rows) {
    var result = new TreeMap<Long, BigDecimal>();
    for (var t : rows) {
      result.merge(t.sender(), t.amount().negate(), BigDecimal::add);
      result.merge(t.receiver(), t.amount(), BigDecimal::add);
    }
    return result;
  }
}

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
public class SettlementService {

  final Store db;
  final GroupService groups;
  final ActivityService log;

  public long record(Person who, Repayment r) {
    var g = groups.access(who, r.groupId(), true);
    allow(who.id == r.sender() || who.id == r.receiver());
    check(
      db
        .list(Payment.class, "x.requestKey=?1", r.requestKey().toString())
        .isEmpty(),
      "Payment already recorded"
    );
    var net = groups.view(g).balances();
    var p = new Payment();
    p.group = g;
    p.sender = groups.person(g, r.sender());
    p.receiver = groups.person(g, r.receiver());
    p.amount = r.amount();
    check(
      p.amount.signum() > 0 &&
        net.get(r.sender()).negate().compareTo(p.amount) >= 0 &&
        net.get(r.receiver()).compareTo(p.amount) >= 0,
      "Amount exceeds outstanding balance"
    );
    p.paymentMethod = r.paymentMethod();
    p.settlementDate = r.settlementDate();
    p.notes = r.notes();
    p.requestKey = r.requestKey().toString();
    db.add(p);
    log.record(
      g,
      who,
      "recorded ₹" +
        p.amount +
        " from " +
        p.sender.name +
        " to " +
        p.receiver.name
    );
    return p.id;
  }
}

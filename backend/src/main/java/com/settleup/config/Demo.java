package com.settleup.config;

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

@org.springframework.context.annotation.Profile("demo")
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class Demo implements org.springframework.boot.CommandLineRunner {

  final AuthService auth;
  final GroupService groups;
  final ExpenseService bills;
  final SettlementService payments;
  final Users users;
  final Store db;

  @Transactional
  public void run(String... args) {
    if (users.count() > 0) return;
    var names = List.of(
      "Arjun Mehta",
      "Priya Shah",
      "Rahul Kumar",
      "Ananya Rao",
      "Sai Patel"
    );
    var people = names
      .stream()
      .map(n ->
        auth.register(
          new Credentials(
            n.split(" ")[0].toLowerCase() + "@settleup.test",
            n.startsWith("Arjun")
              ? System.getenv("DEMO_PASSWORD")
              : UUID.randomUUID().toString(),
            n
          )
        )
      )
      .toList();
    var me = people.getFirst();
    for (var p : people.subList(1, 5)) {
      var f = new Friend();
      f.requester = me;
      f.receiver = p;
      f.status = "Accepted";
      db.add(f);
    }
    String[] titles = {
      "Goa Trip",
      "Apartment Expenses",
      "College Friends",
      "Weekend Hangout",
    };
    String[] items = {
      "Beachside dinner",
      "Airport cab",
      "Villa booking",
      "Monthly rent",
      "Electricity bill",
      "Groceries",
      "Movie tickets",
      "Lunch at Social",
      "Bowling",
      "Sunday brunch",
      "Coffee at Blue Tokai",
      "Metro rides",
    };
    String[] cats = {
      "Food",
      "Travel",
      "Stay",
      "Rent",
      "Utilities",
      "Groceries",
      "Entertainment",
      "Food",
      "Entertainment",
      "Food",
      "Food",
      "Travel",
    };
    int[] prices = {
      2480, 1200, 15600, 24000, 1840, 3290, 1600, 2340, 900, 1780, 640, 480,
    };
    for (int i = 3; i >= 0; i--) {
      var id = groups.save(
        me,
        null,
        new GroupForm(
          titles[i],
          "",
          List.of("Trip", "Roommates", "Friends", "Food").get(i)
        )
      );
      var g = db.get(Circle.class, id);
      var split = new HashMap<Long, BigDecimal>();
      split.put(me.id, BigDecimal.ZERO);
      for (int j = 1; j <= 3; j++) {
        var p = people.get(((i + j - 1) % 4) + 1);
        groups.join(g, p);
        split.put(p.id, BigDecimal.ZERO);
      }
      for (int j = 2; j >= 0; j--) {
        int k = i * 3 + j;
        var payer =
          j == 0 || (i == 0 && j == 2) ? me : people.get(((i + j - 1) % 4) + 1);
        bills.save(
          me,
          id,
          null,
          new Bill(
            items[k],
            BigDecimal.valueOf(prices[k]),
            cats[k],
            payer.id,
            LocalDate.now().minusDays(i + j * (i + 1) * 15),
            "",
            "Equal",
            split
          )
        );
      }
      var t = groups.view(g).plan().suggestions().getFirst();
      payments.record(
        groups.person(g, t.sender()),
        new Repayment(
          id,
          t.sender(),
          t.receiver(),
          i == 0 ? t.amount().divide(BigDecimal.valueOf(2)) : t.amount(),
          "UPI",
          LocalDate.now(),
          "Demo repayment",
          UUID.randomUUID()
        )
      );
      if (i == 3) {
        String[] events = {
          "Resort day passes",
          "Concert tickets",
          "Escape room",
        };
        int[] costs = { 6400, 8400, 3200 };
        int[] days = { 85, 119, 47 };
        for (int k = 0; k < events.length; k++) {
          bills.save(
            me,
            id,
            null,
            new Bill(
              events[k],
              BigDecimal.valueOf(costs[k]),
              "Entertainment",
              people.get(4).id,
              LocalDate.now().minusDays(days[k]),
              "",
              "Equal",
              split
            )
          );
        }
      }
    }
  }
}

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
@RequiredArgsConstructor
public class UserService {

  final Users users;
  final Store db;
  final NotificationService notices;

  public Person current() {
    return db.get(
      Person.class,
      Long.parseLong(
        org.springframework.security.core.context.SecurityContextHolder.getContext()
          .getAuthentication()
          .getName()
      )
    );
  }

  public Person lookup(String email) {
    return users
      .findByEmail(email.trim().toLowerCase(Locale.ROOT))
      .orElseThrow();
  }

  public List<Friend> links(Person p) {
    return db.list(Friend.class, "x.requester=?1 or x.receiver=?1", p);
  }

  public void request(Person p, Person q) {
    check(
      !p.id.equals(q.id) &&
        links(p)
          .stream()
          .noneMatch(
            f -> f.receiver.id.equals(q.id) || f.requester.id.equals(q.id)
          ),
      "Already connected or pending"
    );
    var f = new Friend();
    f.requester = p;
    f.receiver = q;
    f.status = "Pending";
    db.add(f);
    notices.send(q, p.name + " sent a friend request");
  }
}

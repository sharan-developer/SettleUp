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
public class InvitationService {

  final GroupService groups;
  final Store db;

  public String issue(Person p, long id) {
    var i = new Invite();
    i.group = groups.own(p, id);
    i.invitedBy = p;
    i.invitationToken = UUID.randomUUID().toString();
    i.expiresAt = LocalDateTime.now().plusDays(7);
    i.status = "OPEN";
    return db.add(i).invitationToken;
  }

  public long accept(Person p, String token) {
    var i = db.one(Invite.class, "x.invitationToken=?1", token);
    var g = db.lock(Circle.class, i.group.id);
    db.lock(Invite.class, i.id);
    check(
      !g.archived &&
        i.status.equals("OPEN") &&
        i.expiresAt.isAfter(LocalDateTime.now()),
      "Invitation expired or used"
    );
    groups.join(g, p);
    i.status = "USED";
    return g.id;
  }
}

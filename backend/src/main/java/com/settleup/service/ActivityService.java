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
public class ActivityService {

  final Store db;
  final NotificationService notifications;

  public void record(Circle g, Person who, String action) {
    var e = new Event();
    e.group = g;
    e.user = who;
    e.action = action;
    e.description = who.name + " " + action;
    db.add(e);
    for (var m : db.list(Member.class, "x.group=?1", g))
      notifications.send(m.user, g.name + " · " + e.description);
  }
}

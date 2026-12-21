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
public class NotificationService {

  final Store db;
  final org.springframework.context.ApplicationEventPublisher bus;

  public void send(Person p, String message) {
    var n = new Notice();
    n.user = p;
    n.message = message;
    db.add(n);
    bus.publishEvent(new Update(p.id));
  }

  public record Update(long user) {}
}

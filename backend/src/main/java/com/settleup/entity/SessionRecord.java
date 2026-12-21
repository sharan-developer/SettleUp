package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "sessions")
public class SessionRecord {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "user_id")
  public Person user;

  public String token;
  public LocalDateTime expiresAt = LocalDateTime.now();
}

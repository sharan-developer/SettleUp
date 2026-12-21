package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "notifications")
public class Notice {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "user_id")
  public Person user;

  public String message;
  public boolean isRead;
  public LocalDateTime createdAt = LocalDateTime.now();
}

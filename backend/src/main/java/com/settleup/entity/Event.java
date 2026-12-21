package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "activities")
public class Event {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "group_id")
  public Circle group;

  @ManyToOne
  @JoinColumn(name = "user_id")
  public Person user;

  public String action;
  public String description;
  public LocalDateTime createdAt = LocalDateTime.now();
}

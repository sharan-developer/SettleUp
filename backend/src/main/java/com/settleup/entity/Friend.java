package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "friends")
public class Friend {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "requester_id")
  public Person requester;

  @ManyToOne
  @JoinColumn(name = "receiver_id")
  public Person receiver;

  public String status;
  public LocalDateTime createdAt = LocalDateTime.now();
}

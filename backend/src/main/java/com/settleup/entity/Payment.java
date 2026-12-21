package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "settlements")
public class Payment {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "group_id")
  public Circle group;

  @ManyToOne
  @JoinColumn(name = "sender_id")
  public Person sender;

  @ManyToOne
  @JoinColumn(name = "receiver_id")
  public Person receiver;

  @Column(precision = 19, scale = 2)
  public BigDecimal amount;

  public String paymentMethod;
  public LocalDate settlementDate;
  public String notes;
  public String requestKey;
  public LocalDateTime createdAt = LocalDateTime.now();
}

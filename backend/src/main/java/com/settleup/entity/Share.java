package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "expense_splits")
public class Share {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "expense_id")
  public Expense expense;

  @ManyToOne
  @JoinColumn(name = "user_id")
  public Person user;

  @Column(precision = 19, scale = 2)
  public BigDecimal shareAmount;

  @Column(precision = 19, scale = 2)
  public BigDecimal percentage;
}

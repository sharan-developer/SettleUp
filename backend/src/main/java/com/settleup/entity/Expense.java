package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "expenses")
public class Expense {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "group_id")
  public Circle group;

  public String title;

  @Column(precision = 19, scale = 2)
  public BigDecimal amount;

  @ManyToOne
  @JoinColumn(name = "paid_by")
  public Person paidBy;

  public String category;
  public String splitType;
  public LocalDate expenseDate;
  public String notes;
  public LocalDateTime createdAt = LocalDateTime.now();
  public LocalDateTime updatedAt = LocalDateTime.now();
}

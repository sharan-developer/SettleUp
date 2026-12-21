package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "expense_groups")
public class Circle {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  public String name;
  public String description;
  public String category;
  public String currency = "INR";

  @ManyToOne
  @JoinColumn(name = "created_by")
  public Person createdBy;

  public boolean archived;
  public LocalDateTime createdAt = LocalDateTime.now();
  public LocalDateTime updatedAt = LocalDateTime.now();
}

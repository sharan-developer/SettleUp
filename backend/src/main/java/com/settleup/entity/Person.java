package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "users")
public class Person {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  public String name;
  public String email;
  public String passwordHash;
  public String avatarUrl;
  public String preferredCurrency = "INR";
  public LocalDateTime createdAt = LocalDateTime.now();
  public LocalDateTime updatedAt = LocalDateTime.now();
}

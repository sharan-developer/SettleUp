package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "group_members")
public class Member {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "group_id")
  public Circle group;

  @ManyToOne
  @JoinColumn(name = "user_id")
  public Person user;

  public String role;
  public LocalDateTime joinedAt = LocalDateTime.now();
}

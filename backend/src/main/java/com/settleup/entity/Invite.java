package com.settleup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "invitations")
public class Invite {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne
  @JoinColumn(name = "group_id")
  public Circle group;

  @ManyToOne
  @JoinColumn(name = "invited_by")
  public Person invitedBy;

  public String invitationToken;
  public LocalDateTime expiresAt = LocalDateTime.now();
  public String status;
}

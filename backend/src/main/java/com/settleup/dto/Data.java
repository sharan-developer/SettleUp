package com.settleup.dto;

import static com.settleup.util.Check.*;

import com.settleup.dto.*;
import com.settleup.entity.*;
import com.settleup.repository.*;
import com.settleup.service.*;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface Data {
  record Credentials(
    @NotBlank @Email @Size(max = 200) String email,
    @Size(min = 8, max = 64) @NotNull String password,
    @Size(max = 80) String name
  ) {}

  record Profile(
    @NotBlank @Size(max = 80) String name,
    @Size(max = 500) @Pattern(regexp = "https://.+|") String avatarUrl
  ) {}

  record Address(@Email @NotBlank String email) {}

  record GroupForm(
    @NotBlank @Size(max = 90) String name,
    @Size(max = 500) String description,
    @Pattern(regexp = "Trip|Roommates|Friends|Family|Food|Office|Other")
    @NotNull
    String category
  ) {}

  record Bill(
    @NotBlank @Size(max = 100) String title,
    @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
    @NotBlank @Size(max = 50) String category,
    long paidBy,
    @NotNull @PastOrPresent LocalDate expenseDate,
    @Size(max = 600) String notes,
    @NotNull String splitType,
    @NotEmpty
    Map<
      Long,
      @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal
    > splits
  ) {}

  record Repayment(
    long groupId,
    long sender,
    long receiver,
    @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
    @NotNull
    @Pattern(regexp = "UPI|Cash|Bank transfer|Other")
    String paymentMethod,
    @NotNull @PastOrPresent LocalDate settlementDate,
    @Size(max = 600) String notes,
    @NotNull UUID requestKey
  ) {}

  record User(long id, String name, String avatarUrl) {}

  record Transfer(long sender, long receiver, BigDecimal amount) {}

  record Plan(
    String method,
    List<Transfer> original,
    List<Transfer> suggestions,
    int reduced
  ) {}

  record ExpenseView(
    long id,
    long groupId,
    String title,
    BigDecimal amount,
    String category,
    User paidBy,
    LocalDate expenseDate,
    String notes,
    String splitType,
    Map<Long, BigDecimal> splits,
    Map<Long, BigDecimal> percentages
  ) {}

  record Paid(
    long id,
    long groupId,
    User sender,
    User receiver,
    BigDecimal amount,
    String paymentMethod,
    LocalDate settlementDate,
    String notes
  ) {}

  record Log(
    long id,
    long groupId,
    String description,
    LocalDateTime createdAt
  ) {}

  record GroupView(
    long id,
    String name,
    String description,
    String category,
    long owner,
    boolean archived,
    List<User> members,
    List<ExpenseView> expenses,
    List<Paid> payments,
    List<Log> activities,
    Map<Long, BigDecimal> balances,
    Plan plan
  ) {}
}

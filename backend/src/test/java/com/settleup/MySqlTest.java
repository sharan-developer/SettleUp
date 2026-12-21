package com.settleup;

import static com.settleup.util.Check.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.settleup.dto.*;
import com.settleup.dto.Data.*;
import com.settleup.entity.*;
import com.settleup.repository.*;
import com.settleup.service.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.stereotype.Service;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(
  named = "DB_URL",
  matches = "jdbc:mysql:.*"
)
class MySqlTest {

  @Test
  void registrationRefreshLogout() throws Exception {
    var token = mvc
      .perform(get("/api/auth/csrf"))
      .andReturn()
      .getResponse()
      .getContentAsString();
    var csrf = new jakarta.servlet.http.Cookie("XSRF-TOKEN", token);
    var body =
      "{\"name\":\"Riya\",\"email\":\"" +
      UUID.randomUUID() +
      "@example.test\",\"password\":\"" +
      UUID.randomUUID() +
      "\"}";
    var registration = mvc
      .perform(
        post("/api/auth/register")
          .cookie(csrf)
          .header("X-XSRF-TOKEN", token)
          .contentType("application/json")
          .content(body)
      )
      .andExpect(status().isOk())
      .andReturn()
      .getResponse();
    var access = registration.getCookie("access");
    assertTrue(access.isHttpOnly());
    mvc.perform(get("/api/users/me").cookie(access)).andExpect(status().isOk());
    var next = mvc
      .perform(
        post("/api/auth/refresh")
          .cookie(csrf, registration.getCookie("refresh"))
          .header("X-XSRF-TOKEN", token)
      )
      .andExpect(status().isOk())
      .andReturn()
      .getResponse();
    mvc
      .perform(
        post("/api/auth/logout")
          .cookie(csrf, next.getCookie("refresh"))
          .header("X-XSRF-TOKEN", token)
      )
      .andExpect(status().isOk());
    mvc
      .perform(
        post("/api/auth/login")
          .cookie(csrf)
          .header("X-XSRF-TOKEN", token)
          .contentType("application/json")
          .content(body)
      )
      .andExpect(status().isOk());
  }

  @Autowired
  AuthService auth;

  @Autowired
  GroupService groups;

  @Autowired
  ExpenseService bills;

  @Autowired
  SettlementService settlements;

  @Autowired
  MockMvc mvc;

  Person a, b;
  long id;

  Person create() {
    return auth.register(
      new Credentials(
        UUID.randomUUID() + "@example.test",
        UUID.randomUUID().toString(),
        "Test"
      )
    );
  }

  @BeforeEach
  void init() {
    a = create();
    b = create();
    id = groups.save(a, null, new GroupForm("Test", "", "Trip"));
    groups.join(groups.own(a, id), b);
  }

  Bill bill(int v) {
    return new Bill(
      "Dinner",
      BigDecimal.valueOf(v),
      "Food",
      a.id,
      LocalDate.now(),
      "",
      "Equal",
      Map.of(a.id, BigDecimal.ZERO, b.id, BigDecimal.ZERO)
    );
  }

  Repayment pay(int n) {
    return new Repayment(
      id,
      b.id,
      a.id,
      BigDecimal.valueOf(n),
      "Cash",
      LocalDate.now(),
      "",
      UUID.randomUUID()
    );
  }

  void verifyNet(int v) {
    var net = groups.view(groups.access(a, id, false)).balances();
    assertEquals(0, net.get(a.id).compareTo(BigDecimal.valueOf(v)));
    assertEquals(
      0,
      net.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add).signum()
    );
  }

  @Test
  void partialAndFull() {
    bills.save(a, id, null, bill(200));
    verifyNet(100);
    settlements.record(b, pay(40));
    verifyNet(60);
    settlements.record(a, pay(60));
    verifyNet(0);
  }

  @Test
  void duplicate() {
    bills.save(a, id, null, bill(200));
    var p = pay(10);
    settlements.record(b, p);
    assertThrows(IllegalArgumentException.class, () ->
      settlements.record(b, p)
    );
  }

  @Test
  void excessive() {
    bills.save(a, id, null, bill(20));
    assertThrows(IllegalArgumentException.class, () ->
      settlements.record(a, pay(12))
    );
  }

  @Test
  void editDelete() {
    long eid = bills.save(a, id, null, bill(200));
    bills.save(a, id, eid, bill(100));
    verifyNet(50);
    bills.delete(a, eid);
    verifyNet(0);
  }

  @Test
  void unauthorized() throws Exception {
    mvc.perform(get("/api/groups")).andExpect(status().isUnauthorized());
    assertThrows(
      org.springframework.security.access.AccessDeniedException.class,
      () -> groups.access(create(), id, false)
    );
  }

  @Test
  void validation() throws Exception {
    mvc.perform(post("/api/settlements")).andExpect(status().isForbidden());
    assertFalse(
      jakarta.validation.Validation.buildDefaultValidatorFactory()
        .getValidator()
        .validate(bill(-1))
        .isEmpty()
    );
  }

  @Test
  void removalBlocked() {
    bills.save(a, id, null, bill(30));
    assertThrows(IllegalArgumentException.class, () ->
      groups.remove(a, id, b.id)
    );
  }
}

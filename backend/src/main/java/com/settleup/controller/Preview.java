package com.settleup.controller;

import static com.settleup.mapper.Views.*;
import static com.settleup.util.Check.*;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class Preview {

  final org.springframework.core.env.Environment environment;
  final AuthService auth;

  @GetMapping(value = "/preview", produces = "application/json")
  public org.springframework.core.io.Resource preview(jakarta.servlet.http.HttpServletResponse response) {
    response.setHeader("X-Demo-Enabled",String.valueOf(environment.matchesProfiles("demo")));
    return new org.springframework.core.io.ClassPathResource("preview.json");
  }

  @PostMapping("/demo")
  public void demo(jakarta.servlet.http.HttpServletResponse response) {
    allow(environment.matchesProfiles("demo"));
    auth.issue(
      auth.login(
        new Credentials(
          "arjun@settleup.test",
          environment.getRequiredProperty("DEMO_PASSWORD"),
          null
        )
      ),
      response
    );
  }
}

package com.settleup.security;

import static com.settleup.mapper.Views.*;
import static com.settleup.util.Check.*;

import com.settleup.dto.*;
import com.settleup.dto.Data.*;
import com.settleup.entity.*;
import com.settleup.repository.*;
import com.settleup.service.*;
import jakarta.servlet.http.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.*;
import org.springframework.security.web.csrf.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.cors.*;

@Configuration
public class Security {

  @Bean
  SecurityFilterChain chain(
    HttpSecurity http,
    AuthService auth,
    @Value("${FRONTEND_URL:http://localhost:5173}") String url
  ) throws Exception {
    var config = new CorsConfiguration();
    config.setAllowedOrigins(List.of(url));
    config.setAllowedMethods(
      List.of("GET", "POST", "PUT", "DELETE", "OPTIONS")
    );
    config.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
    config.setAllowCredentials(true);
    var source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    var csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
    csrf.setCookieCustomizer(b -> b.sameSite("Strict"));
    return http
      .cors(c -> c.configurationSource(source))
      .csrf(c ->
        c
          .csrfTokenRepository(csrf)
          .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
      )
      .sessionManagement(c ->
        c.sessionCreationPolicy(
          org.springframework.security.config.http.SessionCreationPolicy.STATELESS
        )
      )
      .authorizeHttpRequests(a ->
        a
          .requestMatchers(
            "/api/auth/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",
            "/error"
          )
          .permitAll()
          .anyRequest()
          .authenticated()
      )
      .exceptionHandling(e ->
        e.authenticationEntryPoint((req, res, x) -> res.setStatus(401))
      )
      .addFilterBefore(
        new org.springframework.web.filter.OncePerRequestFilter() {
          final Map<String, Integer> hits = new HashMap<>();
          long window;

          synchronized boolean limited(String ip) {
            long now = System.currentTimeMillis() / 60000;
            if (now != window) {
              window = now;
              hits.clear();
            }
            return hits.merge(ip, 1, Integer::sum) > 30;
          }

          protected void doFilterInternal(
            HttpServletRequest req,
            HttpServletResponse res,
            jakarta.servlet.FilterChain chain
          ) throws java.io.IOException, jakarta.servlet.ServletException {
            if (
              req.getRequestURI().startsWith("/api/auth/") &&
              req.getMethod().equals("POST") &&
              limited(req.getRemoteAddr())
            ) {
              res.setStatus(429);
              return;
            }
            var s = auth.verify(req, "access");
            if (s != null) SecurityContextHolder.getContext().setAuthentication(
              new UsernamePasswordAuthenticationToken(
                s.user.id.toString(),
                null,
                List.of(
                  new org.springframework.security.core.authority.SimpleGrantedAuthority(
                    "ROLE_USER"
                  )
                )
              )
            );
            chain.doFilter(req, res);
          }
        },
        org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class
      )
      .build();
  }
}

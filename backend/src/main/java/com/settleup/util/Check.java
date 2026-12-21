package com.settleup.util;

public class Check {

  public static void check(boolean ok, String message) {
    if (!ok) throw new IllegalArgumentException(message);
  }

  public static void allow(boolean ok) {
    if (
      !ok
    ) throw new org.springframework.security.access.AccessDeniedException(
      "Access denied"
    );
  }
}

package com.settleup.exception;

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
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class Errors {

  @ExceptionHandler(IllegalArgumentException.class)
  ResponseEntity<?> invalid(IllegalArgumentException e) {
    return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
  }

  @ExceptionHandler(
    org.springframework.security.access.AccessDeniedException.class
  )
  ResponseEntity<?> denied() {
    return ResponseEntity.status(403).body(
      Map.of("message", "Check your credentials or access permissions")
    );
  }

  @ExceptionHandler(NoSuchElementException.class)
  ResponseEntity<?> missing() {
    return ResponseEntity.status(404).body(
      Map.of("message", "Record not found")
    );
  }

  @ExceptionHandler(
    org.springframework.dao.DataIntegrityViolationException.class
  )
  ResponseEntity<?> conflict() {
    return ResponseEntity.status(409).body(
      Map.of("message", "Duplicate or invalid record")
    );
  }

  @ExceptionHandler(
    org.springframework.web.bind.MethodArgumentNotValidException.class
  )
  ResponseEntity<?> validation(
    org.springframework.web.bind.MethodArgumentNotValidException e
  ) {
    var err = e.getBindingResult().getFieldError();
    return ResponseEntity.badRequest().body(
      Map.of("message", err.getField() + " " + err.getDefaultMessage())
    );
  }
}

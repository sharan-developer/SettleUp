package com.settleup.config;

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

@org.springframework.context.annotation.Configuration
public class Money {

  @org.springframework.context.annotation.Bean
  org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer moneyStrings() {
    return b ->
      b.serializerByType(
        BigDecimal.class,
        new com.fasterxml.jackson.databind.ser.std.ToStringSerializer()
      );
  }
}

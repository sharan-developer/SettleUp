package com.settleup.websocket;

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
import org.springframework.messaging.*;
import org.springframework.messaging.simp.*;
import org.springframework.messaging.simp.config.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.socket.config.annotation.*;

@org.springframework.context.annotation.Configuration
@EnableWebSocketMessageBroker
public class Live implements WebSocketMessageBrokerConfigurer {

  @org.springframework.beans.factory.annotation.Value(
    "${FRONTEND_URL:http://localhost:5173}"
  )
  String url;

  public void registerStompEndpoints(StompEndpointRegistry registry) {
    registry.addEndpoint("/ws").setAllowedOrigins(url);
  }

  public void configureMessageBroker(MessageBrokerRegistry r) {
    r.enableSimpleBroker("/queue");
  }

  public void configureClientInboundChannel(ChannelRegistration r) {
    r.interceptors(
      new ChannelInterceptor() {
        public Message<?> preSend(Message<?> msg, MessageChannel ch) {
          var a = StompHeaderAccessor.wrap(msg);
          if (
            a.getCommand() == StompCommand.SEND ||
            (a.getCommand() == StompCommand.SUBSCRIBE &&
              !"/user/queue/updates".equals(a.getDestination()))
          ) return null;
          return msg;
        }
      }
    );
  }

  @org.springframework.stereotype.Component
  @RequiredArgsConstructor
  static class Publisher {

    final SimpMessagingTemplate broker;

    @org.springframework.transaction.event.TransactionalEventListener
    public void notifyUser(NotificationService.Update e) {
      broker.convertAndSendToUser("" + e.user(), "/queue/updates", "reload");
    }
  }
}

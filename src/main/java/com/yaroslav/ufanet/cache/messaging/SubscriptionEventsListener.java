package com.yaroslav.ufanet.cache.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaroslav.ufanet.cache.service.UserCacheService;
import com.yaroslav.ufanet.common.event.EventTypes;
import com.yaroslav.ufanet.common.event.InvoiceCreatedEvent;
import com.yaroslav.ufanet.common.event.SubscriptionActivatedEvent;
import com.yaroslav.ufanet.common.event.SubscriptionDeactivatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionEventsListener {

  private final ObjectMapper objectMapper;
  private final UserCacheService userCacheService;

  @RabbitListener(queues = "${app.rabbitmq.queue}")
  public void handle(String payload, @Header("eventType") String eventType) {
    try {
      switch (eventType) {
        case EventTypes.SUBSCRIPTION_ACTIVATED -> handleSubscriptionActivated(payload);
        case EventTypes.SUBSCRIPTION_DEACTIVATED -> handleSubscriptionDeactivated(payload);
        case EventTypes.INVOICE_CREATED -> handleInvoiceCreated(payload);
        default -> log.warn("Unknown event type received: {}", eventType);
      }
    } catch (JsonProcessingException exception) {
      throw new IllegalArgumentException("Failed to parse event payload", exception);
    }
  }

  private void handleSubscriptionActivated(String payload) throws JsonProcessingException {
    SubscriptionActivatedEvent event = objectMapper.readValue(
        payload,
        SubscriptionActivatedEvent.class
    );

    userCacheService.handleSubscriptionActivated(event);
  }

  private void handleSubscriptionDeactivated(String payload) throws JsonProcessingException {
    SubscriptionDeactivatedEvent event = objectMapper.readValue(
        payload,
        SubscriptionDeactivatedEvent.class
    );

    userCacheService.handleSubscriptionDeactivated(event);
  }

  private void handleInvoiceCreated(String payload) throws JsonProcessingException {
    InvoiceCreatedEvent event = objectMapper.readValue(
        payload,
        InvoiceCreatedEvent.class
    );

    userCacheService.handleInvoiceCreated(event);
  }
}
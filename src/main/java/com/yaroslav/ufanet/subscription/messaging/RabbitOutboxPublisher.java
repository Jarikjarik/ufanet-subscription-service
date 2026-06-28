package com.yaroslav.ufanet.subscription.messaging;

import com.yaroslav.ufanet.subscription.entity.OutboxEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RabbitOutboxPublisher {

  private final RabbitTemplate rabbitTemplate;

  @Value("${app.rabbitmq.exchange}")
  private String exchange;

  @Value("${app.rabbitmq.routing-key}")
  private String routingKey;

  public void publish(OutboxEvent event) {
    rabbitTemplate.convertAndSend(
        exchange,
        routingKey,
        event.getPayload(),
        message -> {
          message.getMessageProperties().setHeader("eventId", event.getId().toString());
          message.getMessageProperties().setHeader("eventType", event.getEventType());
          message.getMessageProperties().setContentType("application/json");
          return message;
        }
    );
  }
}
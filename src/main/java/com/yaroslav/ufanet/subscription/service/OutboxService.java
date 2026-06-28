package com.yaroslav.ufanet.subscription.service;

import com.yaroslav.ufanet.subscription.entity.OutboxEvent;
import com.yaroslav.ufanet.subscription.entity.OutboxEventStatus;
import com.yaroslav.ufanet.subscription.messaging.RabbitOutboxPublisher;
import com.yaroslav.ufanet.subscription.repository.OutboxEventRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxService {

  private final OutboxEventRepository outboxEventRepository;
  private final RabbitOutboxPublisher rabbitOutboxPublisher;

  @Transactional
  public int publishNewEvents() {
    List<OutboxEvent> events = outboxEventRepository
        .findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus.NEW);

    int publishedEvents = 0;

    for (OutboxEvent event : events) {
      try {
        rabbitOutboxPublisher.publish(event);
        event.markSent();
        publishedEvents++;
      } catch (AmqpException exception) {
        event.returnToNew();
        log.warn(
            "RabbitMQ is unavailable. Outbox event {} was not sent. Attempt: {}",
            event.getId(),
            event.getAttempts()
        );
      }
    }

    return publishedEvents;
  }
}
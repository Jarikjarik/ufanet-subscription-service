package com.yaroslav.ufanet.subscription.scheduler;

import com.yaroslav.ufanet.subscription.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxScheduler {

  private final OutboxService outboxService;

  @Scheduled(fixedDelayString = "${app.outbox.publish-delay}")
  public void publishOutboxEvents() {
    int publishedEvents = outboxService.publishNewEvents();

    if (publishedEvents > 0) {
      log.info("Published {} outbox event(s)", publishedEvents);
    }
  }
}
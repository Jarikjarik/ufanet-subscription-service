package com.yaroslav.ufanet.subscription.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaroslav.ufanet.common.event.EventTypes;
import com.yaroslav.ufanet.common.event.SubscriptionActivatedEvent;
import com.yaroslav.ufanet.common.event.SubscriptionDeactivatedEvent;
import com.yaroslav.ufanet.common.exception.BadRequestException;
import com.yaroslav.ufanet.common.exception.ConflictException;
import com.yaroslav.ufanet.common.exception.NotFoundException;
import com.yaroslav.ufanet.subscription.dto.ActivateSubscriptionRequest;
import com.yaroslav.ufanet.subscription.dto.DeactivateSubscriptionRequest;
import com.yaroslav.ufanet.subscription.dto.SubscriptionResponse;
import com.yaroslav.ufanet.subscription.entity.OutboxEvent;
import com.yaroslav.ufanet.subscription.entity.Subscription;
import com.yaroslav.ufanet.subscription.entity.SubscriptionPlan;
import com.yaroslav.ufanet.subscription.entity.SubscriptionStatus;
import com.yaroslav.ufanet.subscription.repository.OutboxEventRepository;
import com.yaroslav.ufanet.subscription.repository.SubscriptionPlanRepository;
import com.yaroslav.ufanet.subscription.repository.SubscriptionRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

  private final SubscriptionRepository subscriptionRepository;
  private final SubscriptionPlanRepository subscriptionPlanRepository;
  private final OutboxEventRepository outboxEventRepository;
  private final ObjectMapper objectMapper;

  @Transactional
  public SubscriptionResponse activate(ActivateSubscriptionRequest request) {
    if (request.activationDate().isBefore(LocalDate.now())) {
      throw new BadRequestException("Activation date cannot be in the past");
    }

    boolean activeSubscriptionExists = subscriptionRepository.existsByUserIdAndStatus(
        request.userId(),
        SubscriptionStatus.ACTIVE
    );

    if (activeSubscriptionExists) {
      throw new ConflictException("User already has an active subscription");
    }

    SubscriptionPlan plan = subscriptionPlanRepository.findByType(request.type())
        .orElseThrow(() -> new NotFoundException("Subscription plan not found"));

    Subscription subscription = new Subscription(
        request.userId(),
        plan,
        request.activationDate()
    );

    Subscription savedSubscription = subscriptionRepository.save(subscription);

    SubscriptionActivatedEvent event = new SubscriptionActivatedEvent(
        savedSubscription.getId(),
        savedSubscription.getUserId(),
        savedSubscription.getPlan().getType(),
        savedSubscription.getPlan().getName(),
        savedSubscription.getPlan().getPrice(),
        savedSubscription.getActivationDate()
    );

    outboxEventRepository.save(
        new OutboxEvent(EventTypes.SUBSCRIPTION_ACTIVATED, toJson(event))
    );

    return toResponse(savedSubscription);
  }

  @Transactional
  public SubscriptionResponse deactivate(DeactivateSubscriptionRequest request) {
    Subscription subscription = subscriptionRepository.findByUserIdAndPlan_TypeAndStatus(
        request.userId(),
        request.type(),
        SubscriptionStatus.ACTIVE
    ).orElseThrow(() -> new NotFoundException("Active subscription not found"));

    LocalDate deactivationDate = LocalDate.now();
    subscription.deactivate(deactivationDate);

    SubscriptionDeactivatedEvent event = new SubscriptionDeactivatedEvent(
        subscription.getId(),
        subscription.getUserId(),
        subscription.getPlan().getType(),
        subscription.getActivationDate(),
        subscription.getDeactivationDate()
    );

    outboxEventRepository.save(
        new OutboxEvent(EventTypes.SUBSCRIPTION_DEACTIVATED, toJson(event))
    );

    return toResponse(subscription);
  }

  private SubscriptionResponse toResponse(Subscription subscription) {
    return new SubscriptionResponse(
        subscription.getId(),
        subscription.getUserId(),
        subscription.getPlan().getType(),
        subscription.getPlan().getName(),
        subscription.getPlan().getPrice(),
        subscription.getStatus(),
        subscription.getActivationDate(),
        subscription.getDeactivationDate(),
        subscription.getNextBillingDate()
    );
  }

  private String toJson(Object event) {
    try {
      return objectMapper.writeValueAsString(event);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Failed to serialize outbox event", exception);
    }
  }
}
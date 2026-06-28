package com.yaroslav.ufanet.subscription.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaroslav.ufanet.common.event.EventTypes;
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
import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import com.yaroslav.ufanet.subscription.repository.OutboxEventRepository;
import com.yaroslav.ufanet.subscription.repository.SubscriptionPlanRepository;
import com.yaroslav.ufanet.subscription.repository.SubscriptionRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

  @Mock
  private SubscriptionRepository subscriptionRepository;

  @Mock
  private SubscriptionPlanRepository subscriptionPlanRepository;

  @Mock
  private OutboxEventRepository outboxEventRepository;

  private SubscriptionService subscriptionService;

  @BeforeEach
  void setUp() {
    ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    subscriptionService = new SubscriptionService(
        subscriptionRepository,
        subscriptionPlanRepository,
        outboxEventRepository,
        objectMapper
    );
  }

  @Test
  void activateShouldCreateSubscriptionAndOutboxEvent() {
    LocalDate activationDate = LocalDate.now();
    SubscriptionPlan plan = createPlan(1L, SubscriptionType.BASIC, "Basic", 100);

    ActivateSubscriptionRequest request = new ActivateSubscriptionRequest(
        1L,
        SubscriptionType.BASIC,
        activationDate
    );

    when(subscriptionRepository.existsByUserIdAndStatus(1L, SubscriptionStatus.ACTIVE))
        .thenReturn(false);
    when(subscriptionPlanRepository.findByType(SubscriptionType.BASIC))
        .thenReturn(Optional.of(plan));
    when(subscriptionRepository.save(any(Subscription.class)))
        .thenAnswer(invocation -> {
          Subscription subscription = invocation.getArgument(0);
          ReflectionTestUtils.setField(subscription, "id", 10L);
          return subscription;
        });

    SubscriptionResponse response = subscriptionService.activate(request);

    assertEquals(10L, response.subscriptionId());
    assertEquals(1L, response.userId());
    assertEquals(SubscriptionType.BASIC, response.type());
    assertEquals("Basic", response.planName());
    assertEquals(100, response.price());
    assertEquals(SubscriptionStatus.ACTIVE, response.status());
    assertEquals(activationDate, response.activationDate());
    assertEquals(activationDate, response.nextBillingDate());

    ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
    verify(outboxEventRepository).save(outboxCaptor.capture());

    assertEquals(EventTypes.SUBSCRIPTION_ACTIVATED, outboxCaptor.getValue().getEventType());
  }

  @Test
  void activateShouldThrowBadRequestWhenActivationDateIsInPast() {
    ActivateSubscriptionRequest request = new ActivateSubscriptionRequest(
        1L,
        SubscriptionType.BASIC,
        LocalDate.now().minusDays(1)
    );

    assertThrows(BadRequestException.class, () -> subscriptionService.activate(request));

    verify(subscriptionRepository, never()).save(any());
    verify(outboxEventRepository, never()).save(any());
  }

  @Test
  void activateShouldThrowConflictWhenUserAlreadyHasActiveSubscription() {
    ActivateSubscriptionRequest request = new ActivateSubscriptionRequest(
        1L,
        SubscriptionType.PRO,
        LocalDate.now()
    );

    when(subscriptionRepository.existsByUserIdAndStatus(1L, SubscriptionStatus.ACTIVE))
        .thenReturn(true);

    assertThrows(ConflictException.class, () -> subscriptionService.activate(request));

    verify(subscriptionPlanRepository, never()).findByType(any());
    verify(subscriptionRepository, never()).save(any());
    verify(outboxEventRepository, never()).save(any());
  }

  @Test
  void deactivateShouldDeactivateSubscriptionAndCreateOutboxEvent() {
    SubscriptionPlan plan = createPlan(1L, SubscriptionType.BASIC, "Basic", 100);
    Subscription subscription = new Subscription(1L, plan, LocalDate.now());
    ReflectionTestUtils.setField(subscription, "id", 10L);

    DeactivateSubscriptionRequest request = new DeactivateSubscriptionRequest(
        1L,
        SubscriptionType.BASIC
    );

    when(subscriptionRepository.findByUserIdAndPlan_TypeAndStatus(
        1L,
        SubscriptionType.BASIC,
        SubscriptionStatus.ACTIVE
    )).thenReturn(Optional.of(subscription));

    SubscriptionResponse response = subscriptionService.deactivate(request);

    assertEquals(10L, response.subscriptionId());
    assertEquals(SubscriptionStatus.DEACTIVATED, response.status());
    assertEquals(LocalDate.now(), response.deactivationDate());

    ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
    verify(outboxEventRepository).save(outboxCaptor.capture());

    assertEquals(EventTypes.SUBSCRIPTION_DEACTIVATED, outboxCaptor.getValue().getEventType());
  }

  @Test
  void deactivateShouldThrowNotFoundWhenActiveSubscriptionDoesNotExist() {
    DeactivateSubscriptionRequest request = new DeactivateSubscriptionRequest(
        1L,
        SubscriptionType.BASIC
    );

    when(subscriptionRepository.findByUserIdAndPlan_TypeAndStatus(
        1L,
        SubscriptionType.BASIC,
        SubscriptionStatus.ACTIVE
    )).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> subscriptionService.deactivate(request));

    verify(outboxEventRepository, never()).save(any());
  }

  private SubscriptionPlan createPlan(
      Long id,
      SubscriptionType type,
      String name,
      Integer price
  ) {
    SubscriptionPlan plan = new SubscriptionPlan();
    ReflectionTestUtils.setField(plan, "id", id);
    ReflectionTestUtils.setField(plan, "type", type);
    ReflectionTestUtils.setField(plan, "name", name);
    ReflectionTestUtils.setField(plan, "price", price);
    return plan;
  }
}
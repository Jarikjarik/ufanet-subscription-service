package com.yaroslav.ufanet.cache.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaroslav.ufanet.cache.dto.UserCacheResponse;
import com.yaroslav.ufanet.cache.model.CachedInvoice;
import com.yaroslav.ufanet.cache.model.CachedSubscription;
import com.yaroslav.ufanet.cache.model.UserCache;
import com.yaroslav.ufanet.common.event.InvoiceCreatedEvent;
import com.yaroslav.ufanet.common.event.SubscriptionActivatedEvent;
import com.yaroslav.ufanet.common.event.SubscriptionDeactivatedEvent;
import com.yaroslav.ufanet.common.exception.CacheUnavailableException;
import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class UserCacheServiceTest {

  @Mock
  private StringRedisTemplate redisTemplate;

  @Mock
  private ValueOperations<String, String> valueOperations;

  private ObjectMapper objectMapper;
  private UserCacheService userCacheService;

  @BeforeEach
  void setUp() {
    objectMapper = new ObjectMapper().findAndRegisterModules();

    when(redisTemplate.opsForValue()).thenReturn(valueOperations);

    userCacheService = new UserCacheService(redisTemplate, objectMapper);
  }

  @Test
  void handleSubscriptionActivatedShouldAddActiveSubscriptionToCache() throws Exception {
    SubscriptionActivatedEvent event = new SubscriptionActivatedEvent(
        10L,
        1L,
        SubscriptionType.BASIC,
        "Basic",
        100,
        LocalDate.now()
    );

    when(valueOperations.get("user-cache:1")).thenReturn(null);

    userCacheService.handleSubscriptionActivated(event);

    ArgumentCaptor<String> valueCaptor = ArgumentCaptor.forClass(String.class);
    org.mockito.Mockito.verify(valueOperations).set(
        org.mockito.Mockito.eq("user-cache:1"),
        valueCaptor.capture()
    );

    UserCache savedCache = objectMapper.readValue(valueCaptor.getValue(), UserCache.class);

    assertEquals(1L, savedCache.userId());
    assertEquals(1, savedCache.activeSubscriptions().size());
    assertEquals(10L, savedCache.activeSubscriptions().getFirst().subscriptionId());
    assertEquals(SubscriptionType.BASIC, savedCache.activeSubscriptions().getFirst().type());
    assertEquals("Basic", savedCache.activeSubscriptions().getFirst().planName());
    assertEquals(100, savedCache.activeSubscriptions().getFirst().price());
  }

  @Test
  void handleSubscriptionDeactivatedShouldRemoveActiveSubscriptionFromCache() throws Exception {
    CachedSubscription subscription = new CachedSubscription(
        10L,
        SubscriptionType.BASIC,
        "Basic",
        100,
        LocalDate.now()
    );

    UserCache existingCache = new UserCache(
        1L,
        new ArrayList<>(List.of(subscription)),
        new ArrayList<>()
    );

    when(valueOperations.get("user-cache:1"))
        .thenReturn(objectMapper.writeValueAsString(existingCache));

    SubscriptionDeactivatedEvent event = new SubscriptionDeactivatedEvent(
        10L,
        1L,
        SubscriptionType.BASIC,
        LocalDate.now(),
        LocalDate.now()
    );

    userCacheService.handleSubscriptionDeactivated(event);

    ArgumentCaptor<String> valueCaptor = ArgumentCaptor.forClass(String.class);
    org.mockito.Mockito.verify(valueOperations).set(
        org.mockito.Mockito.eq("user-cache:1"),
        valueCaptor.capture()
    );

    UserCache savedCache = objectMapper.readValue(valueCaptor.getValue(), UserCache.class);

    assertEquals(1L, savedCache.userId());
    assertEquals(0, savedCache.activeSubscriptions().size());
  }

  @Test
  void handleInvoiceCreatedShouldAddInvoiceToCache() throws Exception {
    UserCache existingCache = UserCache.empty(2L);

    when(valueOperations.get("user-cache:2"))
        .thenReturn(objectMapper.writeValueAsString(existingCache));

    UUID invoiceId = UUID.randomUUID();

    InvoiceCreatedEvent event = new InvoiceCreatedEvent(
        invoiceId,
        2L,
        20L,
        LocalDate.now(),
        "PRO",
        SubscriptionType.PRO,
        200,
        LocalDate.now()
    );

    userCacheService.handleInvoiceCreated(event);

    ArgumentCaptor<String> valueCaptor = ArgumentCaptor.forClass(String.class);
    org.mockito.Mockito.verify(valueOperations).set(
        org.mockito.Mockito.eq("user-cache:2"),
        valueCaptor.capture()
    );

    UserCache savedCache = objectMapper.readValue(valueCaptor.getValue(), UserCache.class);

    assertEquals(2L, savedCache.userId());
    assertEquals(1, savedCache.invoices().size());
    assertEquals(invoiceId, savedCache.invoices().getFirst().invoiceId());
    assertEquals(20L, savedCache.invoices().getFirst().subscriptionId());
    assertEquals("PRO", savedCache.invoices().getFirst().planName());
    assertEquals(200, savedCache.invoices().getFirst().price());
  }

  @Test
  void getUserInfoShouldReturnPaginatedInvoices() throws Exception {
    CachedInvoice oldInvoice = new CachedInvoice(
        UUID.randomUUID(),
        20L,
        LocalDate.now().minusMonths(2),
        "PRO",
        SubscriptionType.PRO,
        200,
        LocalDate.now().minusMonths(2)
    );

    CachedInvoice middleInvoice = new CachedInvoice(
        UUID.randomUUID(),
        20L,
        LocalDate.now().minusMonths(1),
        "PRO",
        SubscriptionType.PRO,
        200,
        LocalDate.now().minusMonths(2)
    );

    CachedInvoice newestInvoice = new CachedInvoice(
        UUID.randomUUID(),
        20L,
        LocalDate.now(),
        "PRO",
        SubscriptionType.PRO,
        200,
        LocalDate.now().minusMonths(2)
    );

    UserCache existingCache = new UserCache(
        2L,
        new ArrayList<>(),
        new ArrayList<>(List.of(oldInvoice, newestInvoice, middleInvoice))
    );

    when(valueOperations.get("user-cache:2"))
        .thenReturn(objectMapper.writeValueAsString(existingCache));

    UserCacheResponse response = userCacheService.getUserInfo(2L, 0, 2);

    assertEquals(2L, response.userId());
    assertEquals(0, response.invoices().page());
    assertEquals(2, response.invoices().size());
    assertEquals(3, response.invoices().totalElements());
    assertEquals(2, response.invoices().totalPages());
    assertEquals(2, response.invoices().content().size());
    assertEquals(newestInvoice.invoiceId(), response.invoices().content().get(0).invoiceId());
    assertEquals(middleInvoice.invoiceId(), response.invoices().content().get(1).invoiceId());
  }

  @Test
  void getUserInfoShouldThrowCacheUnavailableWhenRedisIsDown() {
    when(valueOperations.get("user-cache:2"))
        .thenThrow(new DataAccessResourceFailureException("Redis is down"));

    assertThrows(
        CacheUnavailableException.class,
        () -> userCacheService.getUserInfo(2L, 0, 10)
    );
  }
}
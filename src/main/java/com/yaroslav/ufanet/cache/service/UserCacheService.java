package com.yaroslav.ufanet.cache.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaroslav.ufanet.cache.dto.PageResponse;
import com.yaroslav.ufanet.cache.dto.UserCacheResponse;
import com.yaroslav.ufanet.cache.model.CachedInvoice;
import com.yaroslav.ufanet.cache.model.CachedSubscription;
import com.yaroslav.ufanet.cache.model.UserCache;
import com.yaroslav.ufanet.common.event.InvoiceCreatedEvent;
import com.yaroslav.ufanet.common.event.SubscriptionActivatedEvent;
import com.yaroslav.ufanet.common.event.SubscriptionDeactivatedEvent;
import com.yaroslav.ufanet.common.exception.CacheUnavailableException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class UserCacheService {

  private static final String USER_CACHE_KEY_PREFIX = "user-cache:";

  private final StringRedisTemplate redisTemplate;
  private final ObjectMapper objectMapper;

  public UserCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
    this.redisTemplate = redisTemplate;
    this.objectMapper = objectMapper;
  }

  public void handleSubscriptionActivated(SubscriptionActivatedEvent event) {
    UserCache cache = getOrCreate(event.userId());

    List<CachedSubscription> subscriptions = new ArrayList<>(cache.activeSubscriptions());
    subscriptions.removeIf(subscription -> subscription.subscriptionId().equals(event.subscriptionId()));
    subscriptions.add(new CachedSubscription(
        event.subscriptionId(),
        event.type(),
        event.planName(),
        event.price(),
        event.activationDate()
    ));

    save(new UserCache(cache.userId(), subscriptions, cache.invoices()));
  }

  public void handleSubscriptionDeactivated(SubscriptionDeactivatedEvent event) {
    UserCache cache = getOrCreate(event.userId());

    List<CachedSubscription> subscriptions = new ArrayList<>(cache.activeSubscriptions());
    subscriptions.removeIf(subscription -> subscription.subscriptionId().equals(event.subscriptionId()));

    save(new UserCache(cache.userId(), subscriptions, cache.invoices()));
  }

  public void handleInvoiceCreated(InvoiceCreatedEvent event) {
    UserCache cache = getOrCreate(event.userId());

    List<CachedInvoice> invoices = new ArrayList<>(cache.invoices());

    boolean invoiceAlreadyExists = invoices.stream()
        .anyMatch(invoice -> invoice.invoiceId().equals(event.invoiceId()));

    if (!invoiceAlreadyExists) {
      invoices.add(new CachedInvoice(
          event.invoiceId(),
          event.subscriptionId(),
          event.issueDate(),
          event.planName(),
          event.type(),
          event.price(),
          event.subscriptionActivationDate()
      ));
    }

    invoices.sort(Comparator.comparing(CachedInvoice::issueDate).reversed());

    save(new UserCache(cache.userId(), cache.activeSubscriptions(), invoices));
  }

  public UserCacheResponse getUserInfo(Long userId, int page, int size) {
    UserCache cache = getOrCreate(userId);

    List<CachedInvoice> invoices = cache.invoices().stream()
        .sorted(Comparator.comparing(CachedInvoice::issueDate).reversed())
        .toList();

    int totalElements = invoices.size();
    int fromIndex = Math.min(page * size, totalElements);
    int toIndex = Math.min(fromIndex + size, totalElements);

    List<CachedInvoice> content = invoices.subList(fromIndex, toIndex);
    int totalPages = size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);

    return new UserCacheResponse(
        cache.userId(),
        cache.activeSubscriptions(),
        new PageResponse<>(
            content,
            page,
            size,
            totalElements,
            totalPages
        )
    );
  }

  private UserCache getOrCreate(Long userId) {
    try {
      String value = redisTemplate.opsForValue().get(getKey(userId));

      if (value == null) {
        return UserCache.empty(userId);
      }

      return objectMapper.readValue(value, UserCache.class);
    } catch (DataAccessException exception) {
      throw new CacheUnavailableException("Cache storage is temporarily unavailable", exception);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Failed to deserialize user cache", exception);
    }
  }

  private void save(UserCache cache) {
    try {
      String value = objectMapper.writeValueAsString(cache);
      redisTemplate.opsForValue().set(getKey(cache.userId()), value);
    } catch (DataAccessException exception) {
      throw new CacheUnavailableException("Cache storage is temporarily unavailable", exception);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Failed to serialize user cache", exception);
    }
  }

  private String getKey(Long userId) {
    return USER_CACHE_KEY_PREFIX + userId;
  }
}
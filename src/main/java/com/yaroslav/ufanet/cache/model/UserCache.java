package com.yaroslav.ufanet.cache.model;

import java.util.ArrayList;
import java.util.List;

public record UserCache(
    Long userId,
    List<CachedSubscription> activeSubscriptions,
    List<CachedInvoice> invoices
) {

  public static UserCache empty(Long userId) {
    return new UserCache(userId, new ArrayList<>(), new ArrayList<>());
  }
}
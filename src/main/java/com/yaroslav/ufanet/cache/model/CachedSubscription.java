package com.yaroslav.ufanet.cache.model;

import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;

public record CachedSubscription(
    Long subscriptionId,
    SubscriptionType type,
    String planName,
    Integer price,
    LocalDate activationDate
) {
}
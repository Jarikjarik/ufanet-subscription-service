package com.yaroslav.ufanet.cache.model;

import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;
import java.util.UUID;

public record CachedInvoice(
    UUID invoiceId,
    Long subscriptionId,
    LocalDate issueDate,
    String planName,
    SubscriptionType type,
    Integer price,
    LocalDate subscriptionActivationDate
) {
}
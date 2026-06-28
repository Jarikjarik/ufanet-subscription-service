package com.yaroslav.ufanet.subscription.dto;

import com.yaroslav.ufanet.subscription.entity.SubscriptionStatus;
import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;

public record SubscriptionResponse(
    Long subscriptionId,
    Long userId,
    SubscriptionType type,
    String planName,
    Integer price,
    SubscriptionStatus status,
    LocalDate activationDate,
    LocalDate deactivationDate,
    LocalDate nextBillingDate
) {
}
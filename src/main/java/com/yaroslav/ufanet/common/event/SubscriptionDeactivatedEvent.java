package com.yaroslav.ufanet.common.event;

import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;

public record SubscriptionDeactivatedEvent(
    Long subscriptionId,
    Long userId,
    SubscriptionType type,
    LocalDate activationDate,
    LocalDate deactivationDate
) {
}
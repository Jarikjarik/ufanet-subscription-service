package com.yaroslav.ufanet.common.event;

import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;

public record SubscriptionActivatedEvent(
    Long subscriptionId,
    Long userId,
    SubscriptionType type,
    String planName,
    Integer price,
    LocalDate activationDate
) {
}
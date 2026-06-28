package com.yaroslav.ufanet.subscription.dto;

import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DeactivateSubscriptionRequest(
    @NotNull
    @Positive
    Long userId,

    @NotNull
    SubscriptionType type
) {
}
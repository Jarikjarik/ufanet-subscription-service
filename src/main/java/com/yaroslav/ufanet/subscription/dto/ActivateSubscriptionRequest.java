package com.yaroslav.ufanet.subscription.dto;

import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record ActivateSubscriptionRequest(
    @NotNull
    @Positive
    Long userId,

    @NotNull
    SubscriptionType type,

    @NotNull
    @FutureOrPresent(message = "Activation date cannot be in the past")
    LocalDate activationDate
) {
}
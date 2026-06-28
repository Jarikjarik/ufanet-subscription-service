package com.yaroslav.ufanet.common.event;

import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;
import java.util.UUID;

public record InvoiceCreatedEvent(
    UUID invoiceId,
    Long userId,
    Long subscriptionId,
    LocalDate issueDate,
    String planName,
    SubscriptionType type,
    Integer price,
    LocalDate subscriptionActivationDate
) {
}
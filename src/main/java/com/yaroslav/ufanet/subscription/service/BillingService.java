package com.yaroslav.ufanet.subscription.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaroslav.ufanet.common.event.EventTypes;
import com.yaroslav.ufanet.common.event.InvoiceCreatedEvent;
import com.yaroslav.ufanet.subscription.entity.Invoice;
import com.yaroslav.ufanet.subscription.entity.OutboxEvent;
import com.yaroslav.ufanet.subscription.entity.Subscription;
import com.yaroslav.ufanet.subscription.entity.SubscriptionStatus;
import com.yaroslav.ufanet.subscription.repository.InvoiceRepository;
import com.yaroslav.ufanet.subscription.repository.OutboxEventRepository;
import com.yaroslav.ufanet.subscription.repository.SubscriptionRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BillingService {

  private final SubscriptionRepository subscriptionRepository;
  private final InvoiceRepository invoiceRepository;
  private final OutboxEventRepository outboxEventRepository;
  private final ObjectMapper objectMapper;

  @Transactional
  public int billDueSubscriptions(LocalDate billingDate) {
    List<Subscription> subscriptions = subscriptionRepository
        .findAllByStatusAndNextBillingDateLessThanEqualOrderByNextBillingDateAsc(
            SubscriptionStatus.ACTIVE,
            billingDate
        );

    int createdInvoices = 0;

    for (Subscription subscription : subscriptions) {
      createdInvoices += billSubscription(subscription, billingDate);
    }

    return createdInvoices;
  }

  private int billSubscription(Subscription subscription, LocalDate billingDate) {
    int createdInvoices = 0;

    while (!subscription.getNextBillingDate().isAfter(billingDate)) {
      Invoice invoice = new Invoice(subscription, subscription.getNextBillingDate());
      Invoice savedInvoice = invoiceRepository.save(invoice);

      InvoiceCreatedEvent event = new InvoiceCreatedEvent(
          savedInvoice.getId(),
          savedInvoice.getUserId(),
          subscription.getId(),
          savedInvoice.getIssueDate(),
          savedInvoice.getPlanName(),
          subscription.getPlan().getType(),
          savedInvoice.getPrice(),
          savedInvoice.getSubscriptionActivationDate()
      );

      outboxEventRepository.save(
          new OutboxEvent(EventTypes.INVOICE_CREATED, toJson(event))
      );

      subscription.moveNextBillingDate();
      createdInvoices++;
    }

    return createdInvoices;
  }

  private String toJson(Object event) {
    try {
      return objectMapper.writeValueAsString(event);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Failed to serialize outbox event", exception);
    }
  }
}
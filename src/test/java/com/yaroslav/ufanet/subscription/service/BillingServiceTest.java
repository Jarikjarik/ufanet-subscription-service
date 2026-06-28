package com.yaroslav.ufanet.subscription.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaroslav.ufanet.common.event.EventTypes;
import com.yaroslav.ufanet.subscription.entity.Invoice;
import com.yaroslav.ufanet.subscription.entity.OutboxEvent;
import com.yaroslav.ufanet.subscription.entity.Subscription;
import com.yaroslav.ufanet.subscription.entity.SubscriptionPlan;
import com.yaroslav.ufanet.subscription.entity.SubscriptionStatus;
import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import com.yaroslav.ufanet.subscription.repository.InvoiceRepository;
import com.yaroslav.ufanet.subscription.repository.OutboxEventRepository;
import com.yaroslav.ufanet.subscription.repository.SubscriptionRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

  @Mock
  private SubscriptionRepository subscriptionRepository;

  @Mock
  private InvoiceRepository invoiceRepository;

  @Mock
  private OutboxEventRepository outboxEventRepository;

  private BillingService billingService;

  @BeforeEach
  void setUp() {
    ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    billingService = new BillingService(
        subscriptionRepository,
        invoiceRepository,
        outboxEventRepository,
        objectMapper
    );
  }

  @Test
  void billDueSubscriptionsShouldCreateInvoiceAndOutboxEvent() {
    LocalDate billingDate = LocalDate.now();

    SubscriptionPlan plan = createPlan(1L, SubscriptionType.PRO, "PRO", 200);
    Subscription subscription = new Subscription(2L, plan, billingDate);
    ReflectionTestUtils.setField(subscription, "id", 20L);

    when(subscriptionRepository
        .findAllByStatusAndNextBillingDateLessThanEqualOrderByNextBillingDateAsc(
            SubscriptionStatus.ACTIVE,
            billingDate
        ))
        .thenReturn(List.of(subscription));

    UUID invoiceId = UUID.randomUUID();

    when(invoiceRepository.save(any(Invoice.class)))
        .thenAnswer(invocation -> {
          Invoice invoice = invocation.getArgument(0);
          ReflectionTestUtils.setField(invoice, "id", invoiceId);
          return invoice;
        });

    int createdInvoices = billingService.billDueSubscriptions(billingDate);

    assertEquals(1, createdInvoices);
    assertEquals(billingDate.plusMonths(1), subscription.getNextBillingDate());

    ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
    verify(invoiceRepository).save(invoiceCaptor.capture());

    Invoice invoice = invoiceCaptor.getValue();

    assertEquals(2L, invoice.getUserId());
    assertEquals(billingDate, invoice.getIssueDate());
    assertEquals("PRO", invoice.getPlanName());
    assertEquals(200, invoice.getPrice());
    assertEquals(billingDate, invoice.getSubscriptionActivationDate());

    ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
    verify(outboxEventRepository).save(outboxCaptor.capture());

    assertEquals(EventTypes.INVOICE_CREATED, outboxCaptor.getValue().getEventType());
  }

  @Test
  void billDueSubscriptionsShouldReturnZeroWhenNoSubscriptionsAreDue() {
    LocalDate billingDate = LocalDate.now();

    when(subscriptionRepository
        .findAllByStatusAndNextBillingDateLessThanEqualOrderByNextBillingDateAsc(
            SubscriptionStatus.ACTIVE,
            billingDate
        ))
        .thenReturn(List.of());

    int createdInvoices = billingService.billDueSubscriptions(billingDate);

    assertEquals(0, createdInvoices);
  }

  private SubscriptionPlan createPlan(
      Long id,
      SubscriptionType type,
      String name,
      Integer price
  ) {
    SubscriptionPlan plan = new SubscriptionPlan();
    ReflectionTestUtils.setField(plan, "id", id);
    ReflectionTestUtils.setField(plan, "type", type);
    ReflectionTestUtils.setField(plan, "name", name);
    ReflectionTestUtils.setField(plan, "price", price);
    return plan;
  }
}
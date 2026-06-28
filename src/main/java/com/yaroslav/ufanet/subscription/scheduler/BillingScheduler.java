package com.yaroslav.ufanet.subscription.scheduler;

import com.yaroslav.ufanet.subscription.service.BillingService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BillingScheduler {

  private final BillingService billingService;

  @Scheduled(cron = "${app.billing.cron}")
  public void billDueSubscriptions() {
    int createdInvoices = billingService.billDueSubscriptions(LocalDate.now());

    if (createdInvoices > 0) {
      log.info("Created {} invoice(s)", createdInvoices);
    }
  }
}
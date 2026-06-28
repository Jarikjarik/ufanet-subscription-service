package com.yaroslav.ufanet.subscription.controller;

import com.yaroslav.ufanet.subscription.dto.ActivateSubscriptionRequest;
import com.yaroslav.ufanet.subscription.dto.DeactivateSubscriptionRequest;
import com.yaroslav.ufanet.subscription.dto.SubscriptionResponse;
import com.yaroslav.ufanet.subscription.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

  private final SubscriptionService subscriptionService;

  @PostMapping("/activate")
  @ResponseStatus(HttpStatus.CREATED)
  public SubscriptionResponse activate(@Valid @RequestBody ActivateSubscriptionRequest request) {
    return subscriptionService.activate(request);
  }

  @PostMapping("/deactivate")
  public SubscriptionResponse deactivate(@Valid @RequestBody DeactivateSubscriptionRequest request) {
    return subscriptionService.deactivate(request);
  }
}
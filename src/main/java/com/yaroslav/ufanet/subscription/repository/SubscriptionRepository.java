package com.yaroslav.ufanet.subscription.repository;

import com.yaroslav.ufanet.subscription.entity.Subscription;
import com.yaroslav.ufanet.subscription.entity.SubscriptionStatus;
import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

  boolean existsByUserIdAndStatus(Long userId, SubscriptionStatus status);

  Optional<Subscription> findByUserIdAndPlan_TypeAndStatus(
      Long userId,
      SubscriptionType type,
      SubscriptionStatus status
  );

  List<Subscription> findAllByStatusAndNextBillingDateLessThanEqualOrderByNextBillingDateAsc(
      SubscriptionStatus status,
      LocalDate billingDate
  );
}
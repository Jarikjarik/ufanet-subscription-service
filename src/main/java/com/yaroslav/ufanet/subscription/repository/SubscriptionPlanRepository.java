package com.yaroslav.ufanet.subscription.repository;

import com.yaroslav.ufanet.subscription.entity.SubscriptionPlan;
import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {

  Optional<SubscriptionPlan> findByType(SubscriptionType type);
}
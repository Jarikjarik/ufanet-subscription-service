package com.yaroslav.ufanet.subscription.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "subscriptions")
@NoArgsConstructor
public class Subscription {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "plan_id", nullable = false)
  private SubscriptionPlan plan;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private SubscriptionStatus status;

  @Column(name = "activation_date", nullable = false)
  private LocalDate activationDate;

  @Column(name = "deactivation_date")
  private LocalDate deactivationDate;

  @Column(name = "next_billing_date", nullable = false)
  private LocalDate nextBillingDate;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public Subscription(Long userId, SubscriptionPlan plan, LocalDate activationDate) {
    this.userId = userId;
    this.plan = plan;
    this.status = SubscriptionStatus.ACTIVE;
    this.activationDate = activationDate;
    this.nextBillingDate = activationDate;
  }

  public void deactivate(LocalDate deactivationDate) {
    this.status = SubscriptionStatus.DEACTIVATED;
    this.deactivationDate = deactivationDate;
  }

  public void moveNextBillingDate() {
    this.nextBillingDate = this.nextBillingDate.plusMonths(1);
  }

  @PrePersist
  void onCreate() {
    LocalDateTime now = LocalDateTime.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  void onUpdate() {
    this.updatedAt = LocalDateTime.now();
  }
}
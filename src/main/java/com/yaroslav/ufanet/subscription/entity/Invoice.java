package com.yaroslav.ufanet.subscription.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "invoices")
@NoArgsConstructor
public class Invoice {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "subscription_id", nullable = false)
  private Subscription subscription;

  @Column(name = "issue_date", nullable = false)
  private LocalDate issueDate;

  @Column(name = "plan_name", nullable = false, length = 100)
  private String planName;

  @Column(nullable = false)
  private Integer price;

  @Column(name = "subscription_activation_date", nullable = false)
  private LocalDate subscriptionActivationDate;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  public Invoice(Subscription subscription, LocalDate issueDate) {
    this.userId = subscription.getUserId();
    this.subscription = subscription;
    this.issueDate = issueDate;
    this.planName = subscription.getPlan().getName();
    this.price = subscription.getPlan().getPrice();
    this.subscriptionActivationDate = subscription.getActivationDate();
  }

  @PrePersist
  void onCreate() {
    this.createdAt = LocalDateTime.now();
  }
}
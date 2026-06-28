package com.yaroslav.ufanet.subscription.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "outbox_events")
@NoArgsConstructor
public class OutboxEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "event_type", nullable = false, length = 100)
  private String eventType;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String payload;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private OutboxEventStatus status;

  @Column(nullable = false)
  private Integer attempts = 0;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "sent_at")
  private LocalDateTime sentAt;

  public OutboxEvent(String eventType, String payload) {
    this.eventType = eventType;
    this.payload = payload;
    this.status = OutboxEventStatus.NEW;
    this.attempts = 0;
  }

  public void markSent() {
    this.status = OutboxEventStatus.SENT;
    this.sentAt = LocalDateTime.now();
  }

  public void markFailed() {
    this.status = OutboxEventStatus.FAILED;
    this.attempts++;
  }

  public void returnToNew() {
    this.status = OutboxEventStatus.NEW;
    this.attempts++;
  }

  @PrePersist
  void onCreate() {
    this.createdAt = LocalDateTime.now();
  }
}
package com.yaroslav.ufanet.subscription.repository;

import com.yaroslav.ufanet.subscription.entity.OutboxEvent;
import com.yaroslav.ufanet.subscription.entity.OutboxEventStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

  List<OutboxEvent> findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus status);
}
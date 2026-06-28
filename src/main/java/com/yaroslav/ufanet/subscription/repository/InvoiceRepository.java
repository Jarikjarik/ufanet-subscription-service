package com.yaroslav.ufanet.subscription.repository;

import com.yaroslav.ufanet.subscription.entity.Invoice;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
}
package com.yaroslav.ufanet.cache.dto;

import com.yaroslav.ufanet.cache.model.CachedInvoice;
import com.yaroslav.ufanet.cache.model.CachedSubscription;
import java.util.List;

public record UserCacheResponse(
    Long userId,
    List<CachedSubscription> activeSubscriptions,
    PageResponse<CachedInvoice> invoices
) {
}
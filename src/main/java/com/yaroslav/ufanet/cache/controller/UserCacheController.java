package com.yaroslav.ufanet.cache.controller;

import com.yaroslav.ufanet.cache.dto.UserCacheResponse;
import com.yaroslav.ufanet.cache.service.UserCacheService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/cache/users")
@RequiredArgsConstructor
public class UserCacheController {

  private final UserCacheService userCacheService;

  @GetMapping("/{userId}")
  public UserCacheResponse getUserInfo(
      @PathVariable @Positive Long userId,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
  ) {
    return userCacheService.getUserInfo(userId, page, size);
  }
}
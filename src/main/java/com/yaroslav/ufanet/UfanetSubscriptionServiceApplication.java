package com.yaroslav.ufanet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class UfanetSubscriptionServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(UfanetSubscriptionServiceApplication.class, args);
  }

}

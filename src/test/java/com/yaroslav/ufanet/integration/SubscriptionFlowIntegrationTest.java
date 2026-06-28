package com.yaroslav.ufanet.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.yaroslav.ufanet.subscription.dto.ActivateSubscriptionRequest;
import com.yaroslav.ufanet.subscription.dto.DeactivateSubscriptionRequest;
import com.yaroslav.ufanet.subscription.dto.SubscriptionResponse;
import com.yaroslav.ufanet.subscription.entity.SubscriptionStatus;
import com.yaroslav.ufanet.subscription.entity.SubscriptionType;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.junit.jupiter.api.Tag;

@Tag("integration")
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SubscriptionFlowIntegrationTest {

  @Container
  static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
      .withDatabaseName("subscriptions_db")
      .withUsername("postgres")
      .withPassword("postgres");

  @Container
  static final RabbitMQContainer rabbitmq = new RabbitMQContainer("rabbitmq:3-management")
      .withUser("guest", "guest");

  @Container
  static final GenericContainer<?> redis = new GenericContainer<>("redis:7")
      .withExposedPorts(6379);

  @LocalServerPort
  private int port;

  @Autowired
  private TestRestTemplate restTemplate;

  @DynamicPropertySource
  static void registerProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);

    registry.add("spring.rabbitmq.host", rabbitmq::getHost);
    registry.add("spring.rabbitmq.port", rabbitmq::getAmqpPort);
    registry.add("spring.rabbitmq.username", () -> "guest");
    registry.add("spring.rabbitmq.password", () -> "guest");

    registry.add("spring.data.redis.host", redis::getHost);
    registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));

    registry.add("app.billing.cron", () -> "0 0 0 1 1 *");
    registry.add("app.outbox.publish-delay", () -> "60000");
  }

  @Test
  void shouldActivateRejectDuplicateAndDeactivateSubscription() {
    ActivateSubscriptionRequest activateRequest = new ActivateSubscriptionRequest(
        100L,
        SubscriptionType.PRO,
        LocalDate.now()
    );

    ResponseEntity<SubscriptionResponse> activateResponse = restTemplate.postForEntity(
        getUrl("/api/subscriptions/activate"),
        activateRequest,
        SubscriptionResponse.class
    );

    assertEquals(HttpStatus.CREATED, activateResponse.getStatusCode());
    assertNotNull(activateResponse.getBody());
    assertNotNull(activateResponse.getBody().subscriptionId());
    assertEquals(100L, activateResponse.getBody().userId());
    assertEquals(SubscriptionType.PRO, activateResponse.getBody().type());
    assertEquals(SubscriptionStatus.ACTIVE, activateResponse.getBody().status());

    ResponseEntity<String> duplicateResponse = restTemplate.postForEntity(
        getUrl("/api/subscriptions/activate"),
        activateRequest,
        String.class
    );

    assertEquals(HttpStatus.CONFLICT, duplicateResponse.getStatusCode());

    DeactivateSubscriptionRequest deactivateRequest = new DeactivateSubscriptionRequest(
        100L,
        SubscriptionType.PRO
    );

    ResponseEntity<SubscriptionResponse> deactivateResponse = restTemplate.postForEntity(
        getUrl("/api/subscriptions/deactivate"),
        deactivateRequest,
        SubscriptionResponse.class
    );

    assertEquals(HttpStatus.OK, deactivateResponse.getStatusCode());
    assertNotNull(deactivateResponse.getBody());
    assertEquals(SubscriptionStatus.DEACTIVATED, deactivateResponse.getBody().status());
  }

  private String getUrl(String path) {
    return "http://localhost:" + port + path;
  }
}
package com.yaroslav.ufanet.common.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@EnableRabbit
@Configuration
public class RabbitMqConfig {

  @Bean
  public DirectExchange subscriptionEventsExchange(
      @Value("${app.rabbitmq.exchange}") String exchangeName
  ) {
    return new DirectExchange(exchangeName, true, false);
  }

  @Bean
  public Queue subscriptionEventsQueue(
      @Value("${app.rabbitmq.queue}") String queueName
  ) {
    return new Queue(queueName, true);
  }

  @Bean
  public Binding subscriptionEventsBinding(
      Queue subscriptionEventsQueue,
      DirectExchange subscriptionEventsExchange,
      @Value("${app.rabbitmq.routing-key}") String routingKey
  ) {
    return BindingBuilder
        .bind(subscriptionEventsQueue)
        .to(subscriptionEventsExchange)
        .with(routingKey);
  }
}
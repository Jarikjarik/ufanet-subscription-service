# Ufanet Subscription Service

![Java](https://img.shields.io/badge/Java-21-blue) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.6-brightgreen) ![Gradle](https://img.shields.io/badge/Gradle-Kotlin%20DSL-02303A) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791) ![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3--management-FF6600) ![Redis](https://img.shields.io/badge/Redis-7-DC382D) ![Flyway](https://img.shields.io/badge/Flyway-enabled-CC0200) ![JUnit 5](https://img.shields.io/badge/JUnit-5-25A162) ![Mockito](https://img.shields.io/badge/Mockito-unit%20tests-78A641) ![Testcontainers](https://img.shields.io/badge/Testcontainers-integration%20tests-2496ED)

Тестовое задание: сервис управления подписками и кэш-сервис получения информации о пользователе.

Проект реализован как одно Spring Boot приложение, внутри которого логически разделены два сервиса:

* сервис управления подписками;
* кэш-сервис пользовательской информации.

Разделение выполнено по пакетам, чтобы сохранить простоту запуска и при этом показать границы ответственности.

## Стек

* Java 21
* Spring Boot 3.5.6
* Gradle Kotlin DSL
* PostgreSQL
* Flyway
* RabbitMQ
* Redis
* Spring Data JPA
* Spring AMQP
* JUnit 5
* Mockito
* Testcontainers
* Docker Compose

## Основная функциональность

Сервис управления подписками:

* активация подписки пользователя;
* деактивация подписки пользователя;
* запрет нескольких активных подписок у одного пользователя;
* проверка, что дата активации не находится в прошлом;
* ежемесячное выставление счетов;
* запись счетов в PostgreSQL;
* отправка событий в RabbitMQ через transactional outbox.

Кэш-сервис:

* слушает события из RabbitMQ;
* актуализирует данные пользователя в Redis;
* отдает информацию о пользователе через REST API;
* поддерживает пагинацию счетов;
* обрабатывает ситуацию недоступности Redis.

## Типы подписок

| Тип   | Название | Стоимость |
| ----- | -------: | --------: |
| BASIC |    Basic |       100 |
| PRO   |      PRO |       200 |

## Архитектура

Проект разделен на основные пакеты:

```text
com.yaroslav.ufanet
├── common
│   ├── config
│   ├── event
│   └── exception
├── subscription
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── messaging
│   ├── repository
│   ├── scheduler
│   └── service
└── cache
    ├── controller
    ├── dto
    ├── messaging
    ├── model
    └── service
```

## Работа с событиями

Для надежной отправки событий используется подход transactional outbox.

Событие не отправляется напрямую в RabbitMQ из бизнес-операции. Вместо этого оно сначала сохраняется в таблицу `outbox_events` в одной транзакции с изменением бизнес-данных.

После этого отдельный scheduler читает новые события из `outbox_events` и отправляет их в RabbitMQ.

Такой подход нужен, чтобы не потерять событие, если брокер сообщений временно недоступен.

Используемые события:

* `SUBSCRIPTION_ACTIVATED`
* `SUBSCRIPTION_DEACTIVATED`
* `INVOICE_CREATED`

## База данных

Схема создается через Flyway.

Основные таблицы:

* `subscription_plans` — справочник тарифов;
* `subscriptions` — подписки пользователей;
* `invoices` — выставленные счета;
* `outbox_events` — события для отправки в RabbitMQ.

В PostgreSQL добавлены ограничения:

* пользователь не может иметь больше одной активной подписки;
* нельзя создать два счета на одну подписку за одну дату.

## Запуск проекта

### 1. Запуск инфраструктуры

В корне проекта выполнить:

```powershell
docker compose up -d
```

Поднимаются:

* PostgreSQL;
* RabbitMQ;
* Redis.

PostgreSQL проброшен на внешний порт `15433`, чтобы не конфликтовать с локальным PostgreSQL.

### 2. Проверка контейнеров

```powershell
docker ps
```

Должны быть запущены контейнеры:

```text
ufanet-postgres
ufanet-rabbitmq
ufanet-redis
```

### 3. Запуск приложения

```powershell
.\gradlew.bat bootRun
```

Приложение запускается на порту:

```text
http://localhost:8080
```

RabbitMQ Management UI:

```text
http://localhost:15672
```

Логин и пароль:

```text
guest / guest
```

## Конфигурация

Основные настройки находятся в `application.yml`.

PostgreSQL:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:15433/subscriptions_db
    username: postgres
    password: postgres
```

RabbitMQ:

```yaml
spring:
  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest
```

Redis:

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
```

Scheduler выставления счетов для локальной проверки запускается раз в минуту:

```yaml
app:
  billing:
    cron: "0 */1 * * * *"
```

## REST API

### Активация подписки

```http
POST /api/subscriptions/activate
```

Пример запроса:

```json
{
  "userId": 1,
  "type": "BASIC",
  "activationDate": "2026-06-28"
}
```

Пример PowerShell:

```powershell
$body = @{
  userId = 1
  type = "BASIC"
  activationDate = (Get-Date).ToString("yyyy-MM-dd")
} | ConvertTo-Json

Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8080/api/subscriptions/activate" `
  -ContentType "application/json" `
  -Body $body
```

Пример ответа:

```json
{
  "subscriptionId": 1,
  "userId": 1,
  "type": "BASIC",
  "planName": "Basic",
  "price": 100,
  "status": "ACTIVE",
  "activationDate": "2026-06-28",
  "deactivationDate": null,
  "nextBillingDate": "2026-06-28"
}
```

Если у пользователя уже есть активная подписка, сервис вернет `409 Conflict`.

### Деактивация подписки

```http
POST /api/subscriptions/deactivate
```

Пример запроса:

```json
{
  "userId": 1,
  "type": "BASIC"
}
```

Пример PowerShell:

```powershell
$body = @{
  userId = 1
  type = "BASIC"
} | ConvertTo-Json

Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8080/api/subscriptions/deactivate" `
  -ContentType "application/json" `
  -Body $body
```

### Получение информации о пользователе из кэша

```http
GET /api/cache/users/{userId}?page=0&size=10
```

Пример:

```powershell
Invoke-RestMethod `
  -Method Get `
  -Uri "http://localhost:8080/api/cache/users/1?page=0&size=10" |
ConvertTo-Json -Depth 10
```

Пример ответа:

```json
{
  "userId": 1,
  "activeSubscriptions": [
    {
      "subscriptionId": 1,
      "type": "BASIC",
      "planName": "Basic",
      "price": 100,
      "activationDate": "2026-06-28"
    }
  ],
  "invoices": {
    "content": [
      {
        "invoiceId": "2f0cbb9d-8326-4a23-a2f3-01c239a129c2",
        "subscriptionId": 1,
        "issueDate": "2026-06-28",
        "planName": "Basic",
        "type": "BASIC",
        "price": 100,
        "subscriptionActivationDate": "2026-06-28"
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

## Проверка RabbitMQ

После активации подписки, выставления счета и обработки outbox-событий можно открыть RabbitMQ Management UI:

```text
http://localhost:15672
```

Очередь:

```text
subscription.events.queue
```

Если listener работает, у очереди будет активный consumer, а сообщения будут обработаны и перенесены в Redis.

## Проверка Redis

Посмотреть ключи:

```powershell
docker exec -it ufanet-redis redis-cli keys "*"
```

Пример ключа:

```text
user-cache:1
```

Посмотреть значение:

```powershell
docker exec -it ufanet-redis redis-cli get "user-cache:1"
```

## Тесты

Unit-тесты запускаются командой:

```powershell
.\gradlew.bat clean test
```

Интеграционные тесты с Testcontainers запускаются отдельно:

```powershell
.\gradlew.bat integrationTest
```

Полная сборка проекта:

```powershell
.\gradlew.bat clean build
```

Интеграционные тесты вынесены в отдельную Gradle-задачу, потому что требуют доступного Docker-окружения.

## Почему не используется WireMock

В рамках задания сервис не обращается к внешним HTTP API. Поэтому WireMock не добавлялся, чтобы не усложнять проект искусственной интеграцией.

Для проверки работы с инфраструктурой используется Testcontainers.

## Обработка отказов

### RabbitMQ недоступен

События сначала сохраняются в таблицу `outbox_events`. Если RabbitMQ временно недоступен, событие остается в базе и будет отправлено при следующей попытке scheduler'а.

### Redis недоступен

Если Redis недоступен при запросе пользовательской информации, API возвращает `503 Service Unavailable`.

Если Redis недоступен во время обработки события из RabbitMQ, сообщение не считается успешно обработанным и может быть переотправлено позже.

## Что можно улучшить

В рамках тестового задания проект оставлен достаточно компактным. Возможные улучшения:

* добавить авторизацию;
* добавить отдельную таблицу пользователей;
* добавить Dead Letter Queue для RabbitMQ;
* добавить метрики и health checks;
* добавить больше интеграционных тестов;
* вынести сервис подписок и кэш-сервис в разные приложения;
* добавить OpenAPI/Swagger;
* добавить CI pipeline.

CREATE TABLE subscription_plans (
                                    id BIGSERIAL PRIMARY KEY,
                                    type VARCHAR(20) NOT NULL UNIQUE,
                                    name VARCHAR(100) NOT NULL,
                                    price INTEGER NOT NULL CHECK (price > 0)
);

CREATE TABLE subscriptions (
                               id BIGSERIAL PRIMARY KEY,
                               user_id BIGINT NOT NULL,
                               plan_id BIGINT NOT NULL REFERENCES subscription_plans(id),
                               status VARCHAR(20) NOT NULL,
                               activation_date DATE NOT NULL,
                               deactivation_date DATE,
                               next_billing_date DATE NOT NULL,
                               created_at TIMESTAMP NOT NULL DEFAULT now(),
                               updated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_user_active_subscription
    ON subscriptions(user_id)
    WHERE status = 'ACTIVE';

CREATE INDEX ix_subscriptions_next_billing_date
    ON subscriptions(next_billing_date)
    WHERE status = 'ACTIVE';

CREATE TABLE invoices (
                          id UUID PRIMARY KEY,
                          user_id BIGINT NOT NULL,
                          subscription_id BIGINT NOT NULL REFERENCES subscriptions(id),
                          issue_date DATE NOT NULL,
                          plan_name VARCHAR(100) NOT NULL,
                          price INTEGER NOT NULL CHECK (price > 0),
                          subscription_activation_date DATE NOT NULL,
                          created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_invoice_subscription_issue_date
    ON invoices(subscription_id, issue_date);

CREATE TABLE outbox_events (
                               id UUID PRIMARY KEY,
                               event_type VARCHAR(100) NOT NULL,
                               payload TEXT NOT NULL,
                               status VARCHAR(20) NOT NULL,
                               attempts INTEGER NOT NULL DEFAULT 0,
                               created_at TIMESTAMP NOT NULL DEFAULT now(),
                               sent_at TIMESTAMP
);

CREATE INDEX ix_outbox_events_status_created_at
    ON outbox_events(status, created_at);

INSERT INTO subscription_plans (type, name, price)
VALUES
    ('BASIC', 'Basic', 100),
    ('PRO', 'PRO', 200);
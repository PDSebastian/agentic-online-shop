DELETE FROM cart_items;
DELETE FROM carts;

ALTER TABLE carts DROP FOREIGN KEY fk_carts_user;
ALTER TABLE carts DROP INDEX uk_carts_user;
ALTER TABLE carts DROP COLUMN user_id;
ALTER TABLE carts ADD COLUMN customer_id VARCHAR(36) NOT NULL;
ALTER TABLE carts ADD CONSTRAINT uk_carts_customer UNIQUE (customer_id);

ALTER TABLE orders
    ADD COLUMN customer_id    VARCHAR(36)  NULL,
    ADD COLUMN customer_email VARCHAR(160) NULL,
    ADD COLUMN customer_name  VARCHAR(120) NULL;

UPDATE orders o
    JOIN users u ON u.id = o.user_id
SET o.customer_id    = CONCAT('legacy-', o.user_id),
    o.customer_email = LEFT(u.email, 160),
    o.customer_name  = u.full_name;

ALTER TABLE orders
    MODIFY customer_id    VARCHAR(36)  NOT NULL,
    MODIFY customer_email VARCHAR(160) NOT NULL,
    MODIFY customer_name  VARCHAR(120) NOT NULL;

ALTER TABLE orders DROP FOREIGN KEY fk_orders_user;
ALTER TABLE orders DROP INDEX idx_orders_user_created;
ALTER TABLE orders DROP COLUMN user_id;
ALTER TABLE orders ADD INDEX idx_orders_customer_created (customer_id, created_at);

DROP TABLE users;

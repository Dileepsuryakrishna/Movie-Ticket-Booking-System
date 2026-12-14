ALTER TABLE payment
    ADD COLUMN refunded_amount numeric(10,2) NOT NULL DEFAULT 0
    CHECK (refunded_amount >= 0 AND refunded_amount <= amount);

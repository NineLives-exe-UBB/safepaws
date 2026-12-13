-- A reward for a lost pet, in lei, and the end of a paid boost. Both stay empty when not used.
-- The backend allows a reward only on LOST announcements, as a whole number from 1 to 10000.
ALTER TABLE announcement ADD COLUMN reward NUMERIC(10, 2);
ALTER TABLE announcement ADD COLUMN boosted_until TIMESTAMP;

ALTER TABLE announcement ADD CONSTRAINT ck_announcement_reward CHECK (reward > 0);

-- Test cards for the demo payment service. Nothing is paid for real: a payment only lowers the
-- balance of one of these cards. The CVC is stored in plain text because these cards are public test data.
-- Columns are VARCHAR, not CHAR, so they map to a Java String with ddl-auto=validate.
CREATE TABLE demo_card (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    card_number     VARCHAR(16)    NOT NULL,
    holder_name     VARCHAR(100)   NOT NULL,
    exp_month       INTEGER        NOT NULL,
    exp_year        INTEGER        NOT NULL,
    cvc             VARCHAR(3)     NOT NULL,
    balance         NUMERIC(10, 2) NOT NULL,
    -- A card the bank always refuses, whatever the amount
    always_declined BOOLEAN        NOT NULL DEFAULT FALSE,

    CONSTRAINT uq_demo_card_number UNIQUE (card_number),
    CONSTRAINT ck_demo_card_number CHECK (card_number ~ '^[0-9]{16}$'),
    CONSTRAINT ck_demo_card_exp_month CHECK (exp_month BETWEEN 1 AND 12),
    CONSTRAINT ck_demo_card_exp_year CHECK (exp_year BETWEEN 2000 AND 2099),
    CONSTRAINT ck_demo_card_cvc CHECK (cvc ~ '^[0-9]{3}$'),
    CONSTRAINT ck_demo_card_balance CHECK (balance >= 0)
);

-- A SafePaws Tag order. Prices are calculated by the backend and saved as they were when ordering.
CREATE SEQUENCE tag_order_number_seq;

CREATE TABLE tag_order (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- SP-<year>-<number>, for example SP-2026-0001. Filled in by the database when left out.
    -- The number gets leading zeros up to 4 digits; from 10000 on it simply grows (lpad would cut it).
    order_number   VARCHAR(20)    NOT NULL DEFAULT (
        'SP-' || to_char(CURRENT_DATE, 'YYYY') || '-'
        || regexp_replace('000' || nextval('tag_order_number_seq'), '^0*([0-9]{4,})$', '\1')),
    user_id        BIGINT         NOT NULL,
    pet_name       VARCHAR(12)    NOT NULL,
    shape          VARCHAR(10)    NOT NULL,
    color          VARCHAR(10)    NOT NULL,
    quantity       INTEGER        NOT NULL,
    full_name      VARCHAR(100)   NOT NULL,
    -- Only for the confirmation email
    email          VARCHAR(255),
    phone          VARCHAR(10)    NOT NULL,
    address        VARCHAR(200)   NOT NULL,
    city           VARCHAR(100)   NOT NULL,
    county         VARCHAR(50)    NOT NULL,
    postal_code    VARCHAR(6)     NOT NULL,
    payment_method VARCHAR(20)    NOT NULL,
    unit_price     NUMERIC(10, 2) NOT NULL,
    subtotal       NUMERIC(10, 2) NOT NULL,
    shipping       NUMERIC(10, 2) NOT NULL,
    cod_fee        NUMERIC(10, 2) NOT NULL DEFAULT 0,
    total          NUMERIC(10, 2) NOT NULL,
    status         VARCHAR(10)    NOT NULL DEFAULT 'PLACED',
    created_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_tag_order_number UNIQUE (order_number),
    CONSTRAINT fk_tag_order_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_tag_order_number CHECK (order_number ~ '^SP-[0-9]{4}-[0-9]{4,}$'),
    CONSTRAINT ck_tag_order_pet_name CHECK (btrim(pet_name) <> ''),
    CONSTRAINT ck_tag_order_shape CHECK (shape IN ('ROUND', 'BONE', 'HEART')),
    CONSTRAINT ck_tag_order_color CHECK (color IN ('SILVER', 'GOLD', 'PINK', 'TURQUOISE')),
    CONSTRAINT ck_tag_order_quantity CHECK (quantity BETWEEN 1 AND 5),
    CONSTRAINT ck_tag_order_phone CHECK (phone ~ '^07[0-9]{8}$'),
    CONSTRAINT ck_tag_order_postal_code CHECK (postal_code ~ '^[0-9]{6}$'),
    CONSTRAINT ck_tag_order_payment_method CHECK (payment_method IN ('CARD', 'CASH_ON_DELIVERY')),
    CONSTRAINT ck_tag_order_status CHECK (status IN ('PLACED')),
    -- The money adds up, and only cash on delivery has a fee
    CONSTRAINT ck_tag_order_prices CHECK (
        unit_price > 0 AND shipping >= 0 AND cod_fee >= 0
        AND subtotal = unit_price * quantity
        AND total = subtotal + shipping + cod_fee),
    CONSTRAINT ck_tag_order_cod_fee CHECK (payment_method = 'CASH_ON_DELIVERY' OR cod_fee = 0)
);

CREATE INDEX idx_tag_order_user_id ON tag_order (user_id);

-- A demo card payment, for a boost (announcement_id) or a tag order (tag_order_id).
-- Only the last 4 digits of the card are kept, never the full number or the CVC.
CREATE TABLE payment (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT         NOT NULL,
    announcement_id BIGINT,
    tag_order_id    BIGINT,
    amount          NUMERIC(10, 2) NOT NULL,
    card_last4      VARCHAR(4)     NOT NULL,
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_payment_user FOREIGN KEY (user_id) REFERENCES users (id),
    -- The payment stays when the boosted announcement is deleted
    CONSTRAINT fk_payment_announcement FOREIGN KEY (announcement_id)
        REFERENCES announcement (id) ON DELETE SET NULL,
    CONSTRAINT fk_payment_tag_order FOREIGN KEY (tag_order_id) REFERENCES tag_order (id),
    CONSTRAINT ck_payment_one_purpose CHECK (announcement_id IS NULL OR tag_order_id IS NULL),
    CONSTRAINT ck_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_payment_card_last4 CHECK (card_last4 ~ '^[0-9]{4}$')
);

CREATE INDEX idx_payment_user_id ON payment (user_id);
CREATE INDEX idx_payment_announcement_id ON payment (announcement_id);
CREATE INDEX idx_payment_tag_order_id ON payment (tag_order_id);

-- Demo data: the 4 test cards, also listed on the checkout pages
INSERT INTO demo_card (card_number, holder_name, exp_month, exp_year, cvc, balance, always_declined)
VALUES ('4242424242424242', 'SafePaws Demo', 12, 2030, '123', 1000, FALSE),  -- valid
       ('4000000000000002', 'SafePaws Demo', 12, 2030, '123', 1000, TRUE),   -- always declined
       ('4000000000009995', 'SafePaws Demo', 12, 2030, '123', 5, FALSE),     -- insufficient funds
       ('4000000000000069', 'SafePaws Demo', 12, 2025, '123', 1000, FALSE);  -- expired

-- Demo data: every lost pet has a reward, the found ones have none
UPDATE announcement a
SET reward = r.reward
FROM (VALUES
    ('0700000001', 200),  -- Mitzi
    ('0700000002', 300),  -- Rex
    ('0700000005', 100),  -- Kiwi
    ('0700000006', 150),  -- Luna
    ('0700000008', 250),  -- Bobi
    ('0700000010', 100),  -- Bunny
    ('0700000011', 150),  -- Tom
    ('0700000013', 500),  -- Max
    ('0700000015', 200),  -- Pufi
    ('0700000017', 400),  -- Rocky
    ('0700000019', 300),  -- Coco
    ('0700000021', 150)   -- Mia
) AS r (contact_phone, reward)
WHERE a.contact_phone = r.contact_phone AND a.type = 'LOST';

-- Demo data: Rocky is back home, so there are 5 resolved announcements for the statistics
UPDATE announcement SET status = 'RESOLVED' WHERE contact_phone = '0700000017';

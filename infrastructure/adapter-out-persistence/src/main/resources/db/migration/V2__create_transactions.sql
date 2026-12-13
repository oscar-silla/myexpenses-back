CREATE TABLE transactions (
    id                UUID          PRIMARY KEY,
    type              VARCHAR(16)   NOT NULL CHECK (type IN ('INCOME','EXPENSE')),
    amount            NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    currency          CHAR(3)       NOT NULL DEFAULT 'EUR',
    category_code     VARCHAR(32)   NOT NULL,
    description       VARCHAR(60)   NOT NULL,
    transaction_date  DATE          NOT NULL,
    created_at        TIMESTAMPTZ   NOT NULL,
    -- FK compuesta hacia la PK (code, type), reutilizando la columna type de la transaccion
    CONSTRAINT fk_transactions_category
        FOREIGN KEY (category_code, type) REFERENCES categories (code, type)
);
CREATE INDEX idx_transactions_date      ON transactions (transaction_date DESC, created_at DESC);
CREATE INDEX idx_transactions_type_date ON transactions (type, transaction_date DESC, created_at DESC);
CREATE INDEX idx_transactions_category  ON transactions (category_code, type);

CREATE TABLE categories (
    code        VARCHAR(32)  NOT NULL,
    type        VARCHAR(16)  NOT NULL CHECK (type IN ('INCOME','EXPENSE')),
    name        VARCHAR(60)  NOT NULL,
    color       CHAR(7)      NOT NULL CHECK (color ~ '^#[0-9A-F]{6}$'),
    sort_order  SMALLINT     NOT NULL,
    CONSTRAINT pk_categories PRIMARY KEY (code, type),
    CONSTRAINT uq_categories_type_name UNIQUE (type, name)
);

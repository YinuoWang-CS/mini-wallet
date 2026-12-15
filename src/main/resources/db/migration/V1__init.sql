-- 4 张表：用户、账户、交易、分录（复式记账）
-- 金额一律 DECIMAL(19,2)，绝不用 FLOAT / DOUBLE

CREATE TABLE users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

-- account_type: USER = 用户钱包；SYSTEM = 系统账户（代表"钱包外面的世界"，充值的钱从这里来，提现的钱回到这里）
CREATE TABLE accounts (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT        NULL,
    account_type VARCHAR(10)   NOT NULL,
    currency     CHAR(3)       NOT NULL,
    balance      DECIMAL(19,2) NOT NULL,
    created_at   DATETIME(6)   NOT NULL,
    CONSTRAINT fk_accounts_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE INDEX idx_accounts_user ON accounts (user_id);

-- 每一次存款 / 取款 / 转账 = 一行
-- (user_id, idempotency_key) 唯一：同一个请求重复提交，数据库层面也只能成功一次
CREATE TABLE transactions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT        NOT NULL,
    idempotency_key VARCHAR(64)   NOT NULL,
    tx_type         VARCHAR(10)   NOT NULL,
    from_account_id BIGINT        NULL,
    to_account_id   BIGINT        NULL,
    amount          DECIMAL(19,2) NOT NULL,
    created_at      DATETIME(6)   NOT NULL,
    CONSTRAINT uk_tx_user_key UNIQUE (user_id, idempotency_key),
    CONSTRAINT fk_tx_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_tx_from FOREIGN KEY (from_account_id) REFERENCES accounts (id),
    CONSTRAINT fk_tx_to   FOREIGN KEY (to_account_id) REFERENCES accounts (id)
);
CREATE INDEX idx_tx_from ON transactions (from_account_id);
CREATE INDEX idx_tx_to   ON transactions (to_account_id);

-- 复式记账：每笔交易正好两行，一行 DEBIT（钱出），一行 CREDIT（钱进），金额相等
CREATE TABLE ledger_entries (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id BIGINT        NOT NULL,
    account_id     BIGINT        NOT NULL,
    direction      VARCHAR(6)    NOT NULL,
    amount         DECIMAL(19,2) NOT NULL,
    created_at     DATETIME(6)   NOT NULL,
    CONSTRAINT fk_le_tx      FOREIGN KEY (transaction_id) REFERENCES transactions (id),
    CONSTRAINT fk_le_account FOREIGN KEY (account_id) REFERENCES accounts (id)
);
CREATE INDEX idx_le_account ON ledger_entries (account_id);

-- 系统账户只有一个
INSERT INTO accounts (user_id, account_type, currency, balance, created_at)
VALUES (NULL, 'SYSTEM', 'MYR', 0.00, CURRENT_TIMESTAMP(6));

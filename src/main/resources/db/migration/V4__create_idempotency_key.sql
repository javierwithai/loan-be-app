-- Request keys (LOAN_APP-8): the keys of the operations that were done, so that a retry does not do one twice. A key is
-- kept for ever and stored alone: neither the answer nor who sent it.
CREATE TABLE idempotency_key (
    -- Whatever the caller sent, up to 64 characters. Binary, so that capitals, accents and trailing spaces all count:
    -- order-1, ORDER-1 and "order-1 " are three keys.
    key_value VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    PRIMARY KEY (key_value)
);

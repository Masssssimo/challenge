CREATE TABLE bank_account (
  account_number VARCHAR(255) PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  account_type VARCHAR(50) NOT NULL,
  sort_code VARCHAR(20),
  balance NUMERIC(19, 2),
  currency VARCHAR(10),
  user_id VARCHAR(255) NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id)
);

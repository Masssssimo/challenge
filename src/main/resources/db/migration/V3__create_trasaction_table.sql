CREATE TABLE transaction (
  id VARCHAR(255) PRIMARY KEY,
  account_number VARCHAR(255) NOT NULL,
  user_id VARCHAR(255) NOT NULL,
  amount NUMERIC(19, 2),
  currency VARCHAR(10),
  type VARCHAR(50),
  reference VARCHAR(255),
  FOREIGN KEY (account_number) REFERENCES bank_account(account_number),
  FOREIGN KEY (user_id) REFERENCES users(id)
);

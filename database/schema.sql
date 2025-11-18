-- E-Wallet Database Schema
-- PostgreSQL Database

-- Create main database (run this first as postgres user)
-- CREATE DATABASE ewallet_db;
-- CREATE DATABASE ewallet_test_db;

-- Connect to ewallet_db
-- \c ewallet_db;

-- Drop tables if exists (for clean installation)
DROP TABLE IF EXISTS trx_transactions CASCADE;
DROP TABLE IF EXISTS m_users CASCADE;

-- Create users table
CREATE TABLE m_users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    balance DECIMAL(15, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT DEFAULT 0
);

-- Create transactions table
CREATE TABLE trx_transactions (
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES m_users(id) ON DELETE CASCADE,
    amount DECIMAL(15, 2) NOT NULL,
    type VARCHAR(10) NOT NULL CHECK (type IN ('CREDIT', 'DEBIT')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for performance
CREATE INDEX idx_transactions_user_id ON trx_transactions(user_id);
CREATE INDEX idx_transactions_created_at ON trx_transactions(created_at);
CREATE INDEX idx_users_username ON m_users(username);

-- Add comments for documentation
COMMENT ON TABLE m_users IS 'User master table storing user information and balance';
COMMENT ON TABLE trx_transactions IS 'Transaction table storing all credit and debit transactions';

COMMENT ON COLUMN m_users.version IS 'Version field for optimistic locking';
COMMENT ON COLUMN trx_transactions.type IS 'Transaction type: CREDIT for deposit, DEBIT for withdrawal';

-- Display table structures
\d m_users;
\d trx_transactions;

-- Display indexes
\di;

-- Success message
SELECT 'Database schema created successfully!' AS status;

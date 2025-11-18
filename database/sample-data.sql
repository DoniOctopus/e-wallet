-- Sample Data for E-Wallet System
-- Run this after schema.sql

-- Connect to database
-- \c ewallet_db;

-- Insert sample users
INSERT INTO m_users (username, balance) VALUES
    ('john_doe', 5000000.00),
    ('jane_smith', 3000000.00),
    ('bob_wilson', 1500000.00),
    ('alice_johnson', 2500000.00),
    ('charlie_brown', 1000000.00);

-- Insert sample transactions for john_doe (user_id = 1)
INSERT INTO trx_transactions (user_id, amount, type) VALUES
    (1, 1000000.00, 'CREDIT'),
    (1, 500000.00, 'CREDIT'),
    (1, 2000000.00, 'CREDIT'),
    (1, 300000.00, 'DEBIT'),
    (1, 200000.00, 'DEBIT'),
    (1, 3000000.00, 'CREDIT');

-- Insert sample transactions for jane_smith (user_id = 2)
INSERT INTO trx_transactions (user_id, amount, type) VALUES
    (2, 2000000.00, 'CREDIT'),
    (2, 1500000.00, 'CREDIT'),
    (2, 500000.00, 'DEBIT');

-- Insert sample transactions for bob_wilson (user_id = 3)
INSERT INTO trx_transactions (user_id, amount, type) VALUES
    (3, 2000000.00, 'CREDIT'),
    (3, 500000.00, 'DEBIT');

-- Insert sample transactions for alice_johnson (user_id = 4)
INSERT INTO trx_transactions (user_id, amount, type) VALUES
    (4, 3000000.00, 'CREDIT'),
    (4, 500000.00, 'DEBIT');

-- Insert sample transactions for charlie_brown (user_id = 5)
INSERT INTO trx_transactions (user_id, amount, type) VALUES
    (5, 1500000.00, 'CREDIT'),
    (5, 500000.00, 'DEBIT');

-- Verify data
SELECT 'Sample data inserted successfully!' AS status;

-- Display users
SELECT * FROM m_users ORDER BY id;

-- Display transaction summary
SELECT
    u.username,
    u.balance,
    COUNT(t.id) AS total_transactions,
    SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount ELSE 0 END) AS total_credit,
    SUM(CASE WHEN t.type = 'DEBIT' THEN t.amount ELSE 0 END) AS total_debit
FROM m_users u
LEFT JOIN trx_transactions t ON u.id = t.user_id
GROUP BY u.id, u.username, u.balance
ORDER BY u.id;

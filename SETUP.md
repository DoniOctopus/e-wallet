# Quick Setup Guide - E-Wallet System


## Database Setup

### 1. Create Databases

```bash
# Login to PostgreSQL
psql -U postgres

# Create databases
CREATE DATABASE ewallet_db;
CREATE DATABASE ewallet_test_db;

# Exit
\q
```

### 2. Run Schema Script

```bash
# Navigate to project directory
cd C:\Users\donio\IdeaProjects\e-wallet

# Run schema
psql -U postgres -d ewallet_db -f database/schema.sql

# For test database
psql -U postgres -d ewallet_test_db -f database/schema.sql
```

### 3. (Optional) Insert Sample Data

```bash
psql -U postgres -d ewallet_db -f database/sample-data.sql
```
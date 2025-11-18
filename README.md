# E-Wallet System - Concurrent Transaction Management

Sistem e-wallet yang mampu menangani transaksi kredit (deposit) dan debit (penarikan) secara konkuren dengan volume tinggi menggunakan Spring Boot dan PostgreSQL.

## 📋 Table of Contents

- [Teknologi Stack](#teknologi-stack)
- [Arsitektur Aplikasi](#arsitektur-aplikasi)
- [Database Schema](#database-schema)
- [API Endpoints](#api-endpoints)
- [Setup & Installation](#setup--installation)
- [Running Tests](#running-tests)
- [Pertanyaan Tambahan](#pertanyaan-tambahan)
  - [1. Atomicity dalam Operasi Credit dan Debit](#1-atomicity-dalam-operasi-credit-dan-debit)
  - [2. Race Condition dan Solusinya](#2-race-condition-dan-solusinya)
  - [3. Rollback Mechanism](#3-rollback-mechanism)

---

## 🛠 Teknologi Stack

### Bahasa Pemrograman & Framework
- **Java 17**
- **Spring Boot 3.5.7**
- **Spring Data JPA**
- **Spring Web**

### Database
- **PostgreSQL** - Database relasional yang mendukung ACID properties dan advanced locking mechanisms

### Build Tool
- **Maven**

### Libraries
- **Lombok** - Mengurangi boilerplate code
- **Hibernate** - ORM framework
- **JUnit 5** - Testing framework
- **SLF4J + Logback** - Logging

### Alasan Pemilihan Teknologi

**Spring Boot + PostgreSQL dipilih karena:**

1. **ACID Compliance** - PostgreSQL mendukung transaksi ACID yang sangat penting untuk sistem finansial
2. **Advanced Locking** - PostgreSQL memiliki dukungan excellent untuk pessimistic dan optimistic locking
3. **Mature Ecosystem** - Spring Boot memiliki ekosistem yang mature dengan banyak fitur out-of-the-box
4. **Transaction Management** - Spring's declarative transaction management mempermudah handling concurrent transactions
5. **Production Ready** - Kedua teknologi ini battle-tested dan digunakan secara luas di production environment

---

## 🏗 Arsitektur Aplikasi

Aplikasi menggunakan **Layered Architecture** untuk separation of concerns:

```
┌─────────────────────────────────────────┐
│         Controller Layer                │
│  - TransactionController                │
│  (HTTP Request/Response Handling)       │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│         Service Layer                   │
│  - EWalletService (Interface)           │
│  - EWalletServiceImpl                   │
│  (Business Logic & Transaction Mgmt)    │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│         Repository Layer                │
│  - UserRepository                       │
│  - TransactionRepository                │
│  (Database Access with Locking)         │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│         Database Layer                  │
│  - PostgreSQL                           │
│  (Data Persistence)                     │
└─────────────────────────────────────────┘
```

### Design Principles

- **Single Responsibility Principle** - Setiap layer memiliki tanggung jawab yang jelas
- **Dependency Injection** - Menggunakan constructor injection untuk loose coupling
- **Clean Code** - Self-documenting code tanpa excessive comments

---

## 💾 Database Schema

### Users Table

```sql
CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    balance DECIMAL(15, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT
);
```

**Field `version`** ditambahkan untuk mendukung **Optimistic Locking**.

### Transactions Table

```sql
CREATE TABLE transactions (
    id SERIAL PRIMARY KEY,
    user_id INTEGER REFERENCES users(id),
    amount DECIMAL(15, 2) NOT NULL,
    type VARCHAR(10) NOT NULL CHECK (type IN ('CREDIT', 'DEBIT')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_transactions_user_id ON transactions(user_id);
```

**Index pada `user_id`** untuk meningkatkan performa query transaksi per user.

---

## 🚀 API Endpoints

### Base URL
```
http://localhost:8080/api/transactions
```

### 1. Credit (Deposit)

**Endpoint:** `POST /api/transactions/credit`

**Request Body:**
```json
{
  "userId": 123,
  "amount": 100.00
}
```

**Response (Success):**
```json
{
  "status": "success",
  "transactionId": 456,
  "newBalance": 500.00,
  "message": null
}
```

**Response (Error):**
```json
{
  "status": "error",
  "transactionId": null,
  "newBalance": null,
  "message": "Invalid amount"
}
```

### 2. Debit (Withdrawal)

**Endpoint:** `POST /api/transactions/debit`

**Request Body:**
```json
{
  "userId": 123,
  "amount": 50.00
}
```

**Response (Success):**
```json
{
  "status": "success",
  "transactionId": 457,
  "newBalance": 450.00,
  "message": null
}
```

**Response (Error):**
```json
{
  "status": "error",
  "transactionId": null,
  "newBalance": null,
  "message": "Insufficient funds"
}
```

### Error Scenarios

| Error Message | Cause |
|--------------|-------|
| `Invalid amount` | Amount <= 0 |
| `Insufficient funds` | Balance < withdrawal amount |
| `User not found` | User ID tidak ada di database |

---

## ⚙️ Setup & Installation

### Prerequisites

- **Java 17** atau lebih tinggi
- **Maven 3.6+**
- **PostgreSQL 12+**

### 1. Clone Repository

```bash
git clone <repository-url>
cd e-wallet
```

### 2. Setup Database

```sql
-- Create main database
CREATE DATABASE ewallet_db;

-- Create test database
CREATE DATABASE ewallet_test_db;
```

### 3. Configure Database Connection

Edit file `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/ewallet_db
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD
```

Edit file `src/test/resources/application-test.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/ewallet_test_db
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD
```

### 4. Build Project

```bash
mvn clean install
```

### 5. Run Application

```bash
mvn spring-boot:run
```

Aplikasi akan berjalan di `http://localhost:8080`

---

## 🧪 Running Tests

### Run All Tests

```bash
mvn test
```

### Run Specific Test

```bash
mvn test -Dtest=EWalletServiceConcurrencyTest
```

### Concurrency Test Details

Test `testConcurrentCreditTransactions()` mensimulasikan:

- **100 threads** berjalan secara bersamaan
- Setiap thread melakukan **100 transaksi kredit**
- Setiap transaksi bernilai **Rp 1.000**
- User dimulai dengan saldo **Rp 0**
- **Expected Result:** Saldo akhir = **Rp 10.000.000**

Test memverifikasi:
- ✅ Tidak ada race condition
- ✅ Tidak ada lost update
- ✅ Semua transaksi tercatat di database
- ✅ Saldo akhir akurat 100%

---

## 📖 Pertanyaan Tambahan

### 1. Atomicity dalam Operasi Credit dan Debit

**Atomicity** adalah properti yang memastikan bahwa operasi database terjadi secara "all-or-nothing". Jika ada bagian dari transaksi yang gagal, seluruh transaksi akan di-rollback.

#### Implementasi di Sistem Ini:

**a. Spring `@Transactional` Annotation**

```java
@Override
@Transactional(isolation = Isolation.READ_COMMITTED)
public TransactionResponse credit(TransactionRequest request) {
    // All database operations in single transaction
}
```

- Semua operasi database dalam satu method dibungkus dalam **single transaction**
- Jika ada exception, Spring otomatis melakukan **rollback**
- Jika sukses, Spring melakukan **commit**

**b. Database-Level ACID Properties**

PostgreSQL mendukung ACID (Atomicity, Consistency, Isolation, Durability):

- **Atomicity:** Transaction commit or rollback as a whole
- **Consistency:** Database constraints enforced
- **Isolation:** Transaction isolation level (READ_COMMITTED)
- **Durability:** Committed data persisted to disk

**c. Operasi dalam Single Transaction**

Setiap transaksi credit/debit melakukan:

1. Lock user record (SELECT FOR UPDATE)
2. Validate amount
3. Update balance
4. Insert transaction record

Semua langkah ini **atomic** - jika salah satu gagal, semuanya di-rollback.

#### Contoh Skenario:

```
Thread 1: Credit Rp 1000
├── Lock user (balance: 5000)
├── Calculate new balance: 6000
├── Update user balance
├── Insert transaction record
└── Commit → Balance = 6000 ✅

Thread 2: Credit Rp 1000 (waiting for lock)
└── Setelah Thread 1 commit, baru bisa akses
    ├── Lock user (balance: 6000)
    └── ... process
```

---

### 2. Race Condition dan Solusinya

**Race Condition** terjadi ketika 2 atau lebih threads mengakses shared resource secara bersamaan, dan hasil akhirnya bergantung pada timing/urutan eksekusi.

#### Potensi Race Condition:

**Scenario: Lost Update Problem**

Tanpa locking mechanism:

```
Time | Thread A              | Thread B              | Balance
-----|----------------------|----------------------|--------
T0   |                      |                      | 1000
T1   | Read balance: 1000   |                      | 1000
T2   |                      | Read balance: 1000   | 1000
T3   | Add 500 → 1500       |                      | 1000
T4   |                      | Add 300 → 1300       | 1000
T5   | Write 1500           |                      | 1500
T6   |                      | Write 1300           | 1300 ❌
```

**Expected:** 1000 + 500 + 300 = **1800**
**Actual:** **1300** (500 hilang!)

#### Solusi yang Diimplementasikan:

**a. Pessimistic Locking**

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT u FROM User u WHERE u.id = :id")
Optional<User> findByIdWithLock(@Param("id") Long id);
```

- Menggunakan **SELECT FOR UPDATE** di database level
- Thread yang mengakses user record akan **lock** row tersebut
- Thread lain harus **menunggu** sampai lock di-release
- Mencegah **dirty read** dan **lost update**

**b. Transaction Isolation Level**

```java
@Transactional(isolation = Isolation.READ_COMMITTED)
```

- **READ_COMMITTED:** Thread hanya bisa membaca data yang sudah di-commit
- Mencegah **dirty read**
- Balance antara consistency dan performance

**c. Optimistic Locking (Additional Safety)**

```java
@Version
private Long version;
```

- JPA otomatis increment version setiap update
- Jika version berubah saat update, akan throw **OptimisticLockException**
- Backup mechanism jika pessimistic lock gagal

#### Dengan Locking:

```
Time | Thread A                    | Thread B                    | Balance
-----|----------------------------|----------------------------|--------
T0   |                            |                            | 1000
T1   | Lock + Read: 1000          |                            | 1000
T2   |                            | Try Lock (WAITING...)      | 1000
T3   | Add 500 → 1500             |                            | 1000
T4   | Write 1500                 |                            | 1500
T5   | Commit + Unlock            |                            | 1500
T6   |                            | Lock + Read: 1500          | 1500
T7   |                            | Add 300 → 1800             | 1500
T8   |                            | Write 1800                 | 1800
T9   |                            | Commit + Unlock            | 1800 ✅
```

**Result:** 1000 + 500 + 300 = **1800** ✅

#### Jenis Race Condition yang Diatasi:

| Race Condition | Solusi |
|---------------|--------|
| Lost Update | Pessimistic Lock |
| Dirty Read | Transaction Isolation |
| Non-Repeatable Read | Pessimistic Lock |
| Phantom Read | Transaction + Index |

---

### 3. Rollback Mechanism

**Rollback** adalah mekanisme untuk membatalkan semua perubahan dalam transaksi jika terjadi kegagalan.

#### Implementasi Rollback:

**a. Automatic Rollback by Spring**

Spring secara otomatis rollback transaksi jika:

1. **RuntimeException** atau **Error** thrown
2. **Checked Exception** dengan `@Transactional(rollbackFor = Exception.class)`

```java
@Transactional(isolation = Isolation.READ_COMMITTED)
public TransactionResponse credit(TransactionRequest request) {
    try {
        // 1. Lock user
        User user = userRepository.findByIdWithLock(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // 2. Update balance
        user.setBalance(newBalance);
        userRepository.save(user);

        // 3. Insert transaction
        Transaction transaction = new Transaction();
        transactionRepository.save(transaction);

        // If success → COMMIT
        return TransactionResponse.success(...);

    } catch (Exception e) {
        // If exception → AUTOMATIC ROLLBACK
        return TransactionResponse.error(e.getMessage());
    }
}
```

**b. Rollback Scenarios**

| Scenario | Action | Result |
|----------|--------|--------|
| User not found | Throw RuntimeException | Rollback - no changes |
| Insufficient funds | Return error response | No update attempted |
| Database constraint violation | SQLException thrown | Rollback - all changes |
| Network timeout | Exception thrown | Rollback - all changes |

**c. Database-Level Rollback**

PostgreSQL mendukung rollback dengan:

```sql
BEGIN;
    UPDATE users SET balance = 1500 WHERE id = 1;
    INSERT INTO transactions (...) VALUES (...);
    -- If error occurs
ROLLBACK;  -- All changes undone
```

Spring JPA menggunakan mekanisme ini di belakang layar.

#### Contoh Rollback Flow:

**Scenario: Transaction Insert Gagal**

```
Step 1: BEGIN TRANSACTION
Step 2: SELECT FOR UPDATE users WHERE id = 1 (balance: 1000)
Step 3: UPDATE users SET balance = 1500 WHERE id = 1
Step 4: INSERT INTO transactions (...) → DATABASE ERROR! ❌
Step 5: ROLLBACK TRANSACTION
Result: Balance masih 1000 (tidak ada perubahan) ✅
```

#### Manual Rollback (Jika Diperlukan)

Untuk kasus kompleks, bisa menggunakan `TransactionStatus`:

```java
@Autowired
private PlatformTransactionManager transactionManager;

public void complexOperation() {
    TransactionStatus status = transactionManager.getTransaction(
        new DefaultTransactionDefinition()
    );

    try {
        // Complex operations
        transactionManager.commit(status);
    } catch (Exception e) {
        transactionManager.rollback(status);
        throw e;
    }
}
```

#### Logging untuk Debugging

Sistem ini menggunakan comprehensive logging:

```java
log.info("Credit transaction completed - User: {}, Amount: {}, New Balance: {}", ...);
log.error("Error processing credit transaction: {}", e.getMessage(), e);
```

Memudahkan tracking jika terjadi rollback atau inkonsistensi.


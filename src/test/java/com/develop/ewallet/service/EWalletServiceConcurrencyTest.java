package com.develop.ewallet.service;

import com.develop.ewallet.dto.TransactionRequest;
import com.develop.ewallet.dto.TransactionResponse;
import com.develop.ewallet.entity.Transaction;
import com.develop.ewallet.entity.User;
import com.develop.ewallet.repository.TransactionRepository;
import com.develop.ewallet.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Slf4j
@ActiveProfiles("test")
public class EWalletServiceConcurrencyTest {

    @Autowired
    private EWalletService eWalletService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private User testUser;

    @BeforeEach
    public void setUp() {
        log.info("Setting up test data...");

        transactionRepository.deleteAll();
        userRepository.deleteAll();

        testUser = new User();
        testUser.setUsername("testuser_" + System.currentTimeMillis());
        testUser.setBalance(BigDecimal.ZERO);
        testUser = userRepository.save(testUser);

        log.info("Test user created with ID: {} and initial balance: {}",
            testUser.getId(), testUser.getBalance());
    }

    @Test
    public void testConcurrentCreditTransactions() throws InterruptedException {
        log.info("========================================");
        log.info("Starting Concurrent Credit Test");
        log.info("========================================");

        final int NUMBER_OF_THREADS = 100;
        final int TRANSACTIONS_PER_THREAD = 100;
        final BigDecimal AMOUNT_PER_TRANSACTION = new BigDecimal("1000");
        final BigDecimal EXPECTED_FINAL_BALANCE = new BigDecimal("10000000");

        log.info("Test Configuration:");
        log.info("- Number of threads: {}", NUMBER_OF_THREADS);
        log.info("- Transactions per thread: {}", TRANSACTIONS_PER_THREAD);
        log.info("- Amount per transaction: {}", AMOUNT_PER_TRANSACTION);
        log.info("- Expected final balance: {}", EXPECTED_FINAL_BALANCE);

        ExecutorService executorService = Executors.newFixedThreadPool(NUMBER_OF_THREADS);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(NUMBER_OF_THREADS);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < NUMBER_OF_THREADS; i++) {
            final int threadNumber = i;

            executorService.submit(() -> {
                try {
                    startLatch.await();

                    log.debug("Thread-{} started", threadNumber);

                    for (int j = 0; j < TRANSACTIONS_PER_THREAD; j++) {
                        TransactionRequest request = new TransactionRequest();
                        request.setUserId(testUser.getId());
                        request.setAmount(AMOUNT_PER_TRANSACTION);

                        TransactionResponse response = eWalletService.credit(request);

                        if ("success".equals(response.getStatus())) {
                            successCount.incrementAndGet();
                            log.trace("Thread-{} Transaction-{} SUCCESS - New Balance: {}",
                                threadNumber, j, response.getNewBalance());
                        } else {
                            failureCount.incrementAndGet();
                            log.error("Thread-{} Transaction-{} FAILED - Message: {}",
                                threadNumber, j, response.getMessage());
                        }
                    }

                    log.debug("Thread-{} completed all transactions", threadNumber);

                } catch (Exception e) {
                    log.error("Thread-{} encountered error: {}", threadNumber, e.getMessage(), e);
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        log.info("All threads submitted. Starting execution...");

        startLatch.countDown();

        boolean completed = completionLatch.await(5, TimeUnit.MINUTES);

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        executorService.shutdown();
        executorService.awaitTermination(1, TimeUnit.MINUTES);

        log.info("========================================");
        log.info("Test Execution Completed");
        log.info("========================================");
        log.info("Execution time: {} ms ({} seconds)", duration, duration / 1000.0);
        log.info("Successful transactions: {}", successCount.get());
        log.info("Failed transactions: {}", failureCount.get());
        log.info("Total transactions attempted: {}", NUMBER_OF_THREADS * TRANSACTIONS_PER_THREAD);

        assertTrue(completed, "All threads should complete within timeout");

        User updatedUser = userRepository.findById(testUser.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        log.info("========================================");
        log.info("Final Results:");
        log.info("========================================");
        log.info("Expected final balance: {}", EXPECTED_FINAL_BALANCE);
        log.info("Actual final balance: {}", updatedUser.getBalance());
        log.info("Difference: {}", EXPECTED_FINAL_BALANCE.subtract(updatedUser.getBalance()));

        List<Transaction> allTransactions = transactionRepository.findByUserId(testUser.getId());
        log.info("Total transactions in DB: {}", allTransactions.size());

        long creditCount = allTransactions.stream()
                .filter(t -> t.getType() == Transaction.TransactionType.CREDIT)
                .count();
        log.info("Credit transactions in DB: {}", creditCount);

        assertEquals(NUMBER_OF_THREADS * TRANSACTIONS_PER_THREAD, successCount.get(),
            "All transactions should succeed");
        assertEquals(0, failureCount.get(),
            "No transactions should fail");
        assertEquals(EXPECTED_FINAL_BALANCE, updatedUser.getBalance(),
            "Final balance should be exactly 10,000,000");
        assertEquals(NUMBER_OF_THREADS * TRANSACTIONS_PER_THREAD, allTransactions.size(),
            "Should have exactly 10,000 transaction records");
        assertEquals(NUMBER_OF_THREADS * TRANSACTIONS_PER_THREAD, creditCount,
            "All transactions should be CREDIT type");

        log.info("========================================");
        log.info("TEST PASSED - All assertions successful!");
        log.info("========================================");
    }

    @Test
    public void testConcurrentMixedTransactions() throws InterruptedException {
        log.info("========================================");
        log.info("Starting Concurrent Mixed Transactions Test");
        log.info("========================================");

        testUser.setBalance(new BigDecimal("20000000"));
        testUser = userRepository.save(testUser);

        final int NUMBER_OF_THREADS = 50;
        final int TRANSACTIONS_PER_THREAD = 100;
        final BigDecimal AMOUNT_PER_TRANSACTION = new BigDecimal("1000");

        ExecutorService executorService = Executors.newFixedThreadPool(NUMBER_OF_THREADS * 2);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(NUMBER_OF_THREADS * 2);

        AtomicInteger creditSuccessCount = new AtomicInteger(0);
        AtomicInteger debitSuccessCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < NUMBER_OF_THREADS; i++) {
            final int threadNumber = i;
            executorService.submit(() -> {
                try {
                    startLatch.await();
                    for (int j = 0; j < TRANSACTIONS_PER_THREAD; j++) {
                        TransactionRequest request = new TransactionRequest();
                        request.setUserId(testUser.getId());
                        request.setAmount(AMOUNT_PER_TRANSACTION);

                        TransactionResponse response = eWalletService.credit(request);
                        if ("success".equals(response.getStatus())) {
                            creditSuccessCount.incrementAndGet();
                        } else {
                            failureCount.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    log.error("Credit thread-{} error: {}", threadNumber, e.getMessage());
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        for (int i = 0; i < NUMBER_OF_THREADS; i++) {
            final int threadNumber = i;
            executorService.submit(() -> {
                try {
                    startLatch.await();
                    for (int j = 0; j < TRANSACTIONS_PER_THREAD; j++) {
                        TransactionRequest request = new TransactionRequest();
                        request.setUserId(testUser.getId());
                        request.setAmount(AMOUNT_PER_TRANSACTION);

                        TransactionResponse response = eWalletService.debit(request);
                        if ("success".equals(response.getStatus())) {
                            debitSuccessCount.incrementAndGet();
                        } else {
                            failureCount.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    log.error("Debit thread-{} error: {}", threadNumber, e.getMessage());
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        boolean completed = completionLatch.await(5, TimeUnit.MINUTES);

        executorService.shutdown();
        executorService.awaitTermination(1, TimeUnit.MINUTES);

        User updatedUser = userRepository.findById(testUser.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        log.info("========================================");
        log.info("Mixed Transactions Test Results:");
        log.info("========================================");
        log.info("Successful credit transactions: {}", creditSuccessCount.get());
        log.info("Successful debit transactions: {}", debitSuccessCount.get());
        log.info("Failed transactions: {}", failureCount.get());
        log.info("Final balance: {}", updatedUser.getBalance());

        BigDecimal expectedBalance = new BigDecimal("20000000");

        assertTrue(completed, "All threads should complete");
        assertEquals(expectedBalance, updatedUser.getBalance(),
            "Balance should remain same after equal credits and debits");

        log.info("========================================");
        log.info("MIXED TEST PASSED!");
        log.info("========================================");
    }
}

package com.develop.ewallet.service.impl;

import com.develop.ewallet.dto.TransactionRequest;
import com.develop.ewallet.dto.TransactionResponse;
import com.develop.ewallet.entity.Transaction;
import com.develop.ewallet.entity.User;
import com.develop.ewallet.repository.TransactionRepository;
import com.develop.ewallet.repository.UserRepository;
import com.develop.ewallet.service.EWalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class EWalletServiceImpl implements EWalletService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse credit(TransactionRequest request) {
        try {
            log.debug("Processing credit transaction for user: {}, amount: {}",
                request.getUserId(), request.getAmount());

            if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                log.warn("Invalid amount: {}", request.getAmount());
                return TransactionResponse.error("Invalid amount");
            }

            User user = userRepository.findByIdWithLock(request.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            log.debug("Current balance for user {}: {}", user.getId(), user.getBalance());

            BigDecimal newBalance = user.getBalance().add(request.getAmount());
            user.setBalance(newBalance);
            userRepository.save(user);

            Transaction transaction = new Transaction();
            transaction.setUser(user);
            transaction.setAmount(request.getAmount());
            transaction.setType(Transaction.TransactionType.CREDIT);
            Transaction savedTransaction = transactionRepository.save(transaction);

            log.info("Credit transaction completed - User: {}, TransactionId: {}, Amount: {}, New Balance: {}",
                user.getId(), savedTransaction.getId(), request.getAmount(), newBalance);

            return TransactionResponse.success(savedTransaction.getId(), newBalance);

        } catch (Exception e) {
            log.error("Error processing credit transaction: {}", e.getMessage(), e);
            return TransactionResponse.error(e.getMessage());
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse debit(TransactionRequest request) {
        try {
            log.debug("Processing debit transaction for user: {}, amount: {}",
                request.getUserId(), request.getAmount());

            if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                log.warn("Invalid amount: {}", request.getAmount());
                return TransactionResponse.error("Invalid amount");
            }

            User user = userRepository.findByIdWithLock(request.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            log.debug("Current balance for user {}: {}", user.getId(), user.getBalance());

            if (user.getBalance().compareTo(request.getAmount()) < 0) {
                log.warn("Insufficient funds for user: {}. Current balance: {}, Requested: {}",
                    user.getId(), user.getBalance(), request.getAmount());
                return TransactionResponse.error("Insufficient funds");
            }

            BigDecimal newBalance = user.getBalance().subtract(request.getAmount());
            user.setBalance(newBalance);
            userRepository.save(user);

            Transaction transaction = new Transaction();
            transaction.setUser(user);
            transaction.setAmount(request.getAmount());
            transaction.setType(Transaction.TransactionType.DEBIT);
            Transaction savedTransaction = transactionRepository.save(transaction);

            log.info("Debit transaction completed - User: {}, TransactionId: {}, Amount: {}, New Balance: {}",
                user.getId(), savedTransaction.getId(), request.getAmount(), newBalance);

            return TransactionResponse.success(savedTransaction.getId(), newBalance);

        } catch (Exception e) {
            log.error("Error processing debit transaction: {}", e.getMessage(), e);
            return TransactionResponse.error(e.getMessage());
        }
    }
}

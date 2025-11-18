package com.develop.ewallet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionResponse {

    private String status;
    private Long transactionId;
    private BigDecimal newBalance;
    private String message;

    public static TransactionResponse success(Long transactionId, BigDecimal newBalance) {
        return TransactionResponse.builder()
                .status("success")
                .transactionId(transactionId)
                .newBalance(newBalance)
                .build();
    }

    public static TransactionResponse error(String message) {
        return TransactionResponse.builder()
                .status("Invalid amount")
                .message(message)
                .build();
    }
}

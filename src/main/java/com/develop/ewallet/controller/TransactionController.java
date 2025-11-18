package com.develop.ewallet.controller;

import com.develop.ewallet.dto.TransactionRequest;
import com.develop.ewallet.dto.TransactionResponse;
import com.develop.ewallet.service.EWalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final EWalletService eWalletService;

    @PostMapping("/credit")
    public ResponseEntity<TransactionResponse> credit(@Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.ok(eWalletService.credit(request));
    }

    @PostMapping("/debit")
    public ResponseEntity<TransactionResponse> debit(@Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.ok(eWalletService.debit(request));
    }
}

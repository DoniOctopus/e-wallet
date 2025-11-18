package com.develop.ewallet.service;

import com.develop.ewallet.dto.TransactionRequest;
import com.develop.ewallet.dto.TransactionResponse;

public interface EWalletService {

    TransactionResponse credit(TransactionRequest request);

    TransactionResponse debit(TransactionRequest request);
}

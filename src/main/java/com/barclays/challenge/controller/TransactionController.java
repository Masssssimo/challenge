package com.barclays.challenge.controller;

import com.barclays.challenge.model.TransactionRequest;
import com.barclays.challenge.model.TransactionResponse;
import com.barclays.challenge.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/v1/accounts/{accountNumber}/transactions")
@RequiredArgsConstructor
@Slf4j
public class TransactionController {
    private final TransactionService transactionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse createTransaction(@PathVariable String accountNumber,
                                                 @Valid @RequestBody TransactionRequest request,
                                                 Principal principal) {
        return transactionService.createTransaction(
                accountNumber,
                request.amount(),
                request.currency(),
                request.type(),
                request.reference(),
                principal.getName());
    }

    @GetMapping
    public List<TransactionResponse> listTransactions(@PathVariable String accountNumber, Principal principal) {
        return transactionService.listTransactions(accountNumber, principal.getName());
    }

    @GetMapping("/{transactionId}")
    public TransactionResponse getTransaction(@PathVariable String accountNumber,
                                              @PathVariable String transactionId,
                                              Principal principal) {
        return transactionService.getTransaction(accountNumber, transactionId, principal.getName());
    }
}

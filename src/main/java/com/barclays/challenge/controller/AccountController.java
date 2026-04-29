package com.barclays.challenge.controller;

import com.barclays.challenge.model.AccountRequest;
import com.barclays.challenge.model.AccountResponse;
import com.barclays.challenge.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/v1/accounts")
@RequiredArgsConstructor
@Slf4j
public class AccountController {
    private final AccountService accountService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(@Valid @RequestBody AccountRequest request, Principal principal) {
        return accountService.createAccount(principal.getName(), request.name(), request.accountType());
    }

    @GetMapping
    public List<AccountResponse> listAccounts(Principal principal) {
        return accountService.listAccounts(principal.getName());
    }

    @GetMapping("/{accountNumber}")
    public AccountResponse getAccount(@PathVariable String accountNumber, Principal principal) {
        return accountService.getAccount(accountNumber, principal.getName());
    }

    @PatchMapping("/{accountNumber}")
    public AccountResponse updateAccount(@PathVariable String accountNumber,
                                         @Valid @RequestBody AccountRequest request,
                                         Principal principal) {
        return accountService.updateAccount(accountNumber, request.name(), request.accountType(), principal.getName());
    }

    @DeleteMapping("/{accountNumber}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(@PathVariable String accountNumber, Principal principal) {
        accountService.deleteAccount(accountNumber, principal.getName());
    }
}

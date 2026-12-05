package com.banking;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/accounts")
@ConditionalOnProperty(name = "banking.service.account-enabled", havingValue = "true", matchIfMissing = true)
public class AccountController {
    private final AccountRepository accounts;

    public AccountController(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @PostMapping
    public ResponseEntity<Account> create(@RequestBody CreateAccountRequest request) {
        if (request == null || request.accountNumber() == null || request.accountNumber().isBlank()
                || request.accountNumber().length() > 32 || request.ownerName() == null
                || request.ownerName().isBlank() || request.ownerName().length() > 120
                || request.balance() == null || request.balance().signum() < 0
                || request.balance().scale() > 2 || request.balance().precision() > 19) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid account data");
        }
        Account saved = accounts.saveAndFlush(new Account(
                request.accountNumber().trim(), request.ownerName().trim(), request.balance()));
        return ResponseEntity.created(URI.create("/api/accounts/" + saved.getId())).body(saved);
    }

    @GetMapping("/{id}")
    public Account get(@PathVariable Long id) {
        return accounts.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDuplicate() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "Account number already exists"));
    }

    public record CreateAccountRequest(String accountNumber, String ownerName, BigDecimal balance) {
    }
}

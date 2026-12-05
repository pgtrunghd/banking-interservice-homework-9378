package com.banking;

import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/transfers")
@ConditionalOnProperty(name = "banking.service.transaction-enabled", havingValue = "true")
public class TransactionController {
    private static final Logger log = LoggerFactory.getLogger(TransactionController.class);

    private final RestTemplate restTemplate;
    private final String accountServiceUrl;

    public TransactionController(RestTemplate restTemplate,
            @Value("${account.service.url:http://account-service:8080}") String accountServiceUrl) {
        this.restTemplate = restTemplate;
        this.accountServiceUrl = accountServiceUrl;
    }

    @PostMapping
    public ResponseEntity<?> transfer(@RequestBody TransferRequest request) {
        if (request == null || request.sourceAccountId() == null || request.sourceAccountId() <= 0
                || request.destinationAccountNumber() == null
                || request.destinationAccountNumber().isBlank()
                || request.amount() == null || request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid transfer data");
        }

        String accountUri = accountServiceUrl + "/api/accounts/" + request.sourceAccountId();
        log.info("Checking source account {} through account-service at {}",
                request.sourceAccountId(), accountUri);
        try {
            AccountResponse source = restTemplate.getForObject(accountUri, AccountResponse.class);
            if (source == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "account-service returned an empty response");
            }
            log.info("account-service confirmed source account {} ({})",
                    source.id(), source.accountNumber());
            log.info("Transfer request accepted: source={}, destination={}, amount={}",
                    source.accountNumber(), request.destinationAccountNumber(), request.amount());
            return ResponseEntity.ok(new TransferResponse("ACCEPTED", source.id(),
                    source.accountNumber(), request.destinationAccountNumber(), request.amount(),
                    "Source account verified by account-service"));
        } catch (HttpClientErrorException.NotFound e) {
            log.warn("Source account {} was not found by account-service", request.sourceAccountId());
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Source account not found");
        } catch (RestClientException e) {
            log.error("Could not communicate with account-service at {}", accountUri, e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not communicate with account-service");
        }
    }

    public record TransferRequest(Long sourceAccountId, String destinationAccountNumber,
            BigDecimal amount) { }
    public record AccountResponse(Long id, String accountNumber, String ownerName,
            BigDecimal balance) { }
    public record TransferResponse(String status, Long sourceAccountId, String sourceAccountNumber,
            String destinationAccountNumber, BigDecimal amount, String message) { }
}

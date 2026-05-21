package com.bank.account.service;

import com.bank.account.client.CustomerClient;
import com.bank.account.dto.AccountRequest;
import com.bank.account.entity.Account;
import com.bank.account.repository.AccountRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Random;

@Service
public class AccountService {

    private final AccountRepository repository;
    private final CustomerClient customerClient;
    private final Random random = new Random();

    public AccountService(AccountRepository repository, CustomerClient customerClient) {
        this.repository = repository;
        this.customerClient = customerClient;
    }

    public Account createAccount(AccountRequest request) {
        if (request.getCustomerId() == null) {
            throw new IllegalArgumentException("customerId is required");
        }

        try {
            if (customerClient.getCustomer(request.getCustomerId()) == null) {
                throw new IllegalStateException("Customer not found");
            }
        } catch (Exception e) {
            throw new IllegalStateException("Customer not found", e);
        }

        Account account = new Account();
        account.setCustomerId(request.getCustomerId());
        account.setAccountType(request.getAccountType());
        account.setBalance(request.getBalance() != null ? request.getBalance() : BigDecimal.ZERO);
        account.setAccountNumber(generateAccountNumber());

        return repository.save(account);
    }

    public Optional<Account> getAccount(Long accountId) {
        return repository.findById(accountId);
    }

    private String generateAccountNumber() {
        long value = 100000000000L + Math.abs(random.nextLong() % 900000000000L);
        return String.valueOf(value);
    }
}

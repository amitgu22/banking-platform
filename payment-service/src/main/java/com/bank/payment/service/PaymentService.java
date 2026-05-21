package com.bank.payment.service;

import com.bank.payment.client.AccountClient;
import com.bank.payment.dto.AccountResponse;
import com.bank.payment.dto.PaymentEvent;
import com.bank.payment.dto.PaymentRequest;
import com.bank.payment.entity.PaymentTransaction;
import com.bank.payment.repository.PaymentTransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentTransactionRepository repository;
    private final AccountClient accountClient;
    private final PaymentProducer paymentProducer;

    public PaymentService(PaymentTransactionRepository repository,
                          AccountClient accountClient,
                          PaymentProducer paymentProducer) {
        this.repository = repository;
        this.accountClient = accountClient;
        this.paymentProducer = paymentProducer;
    }

    public PaymentTransaction transfer(PaymentRequest request, String idempotencyKey) {
        if (request.getFromAccountId() == null || request.getToAccountId() == null || request.getAmount() == null) {
            throw new IllegalArgumentException("fromAccountId, toAccountId and amount are required");
        }

        if (idempotencyKey != null) {
            Optional<PaymentTransaction> existing = repository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        AccountResponse fromAccount = accountClient.getAccount(request.getFromAccountId());
        AccountResponse toAccount = accountClient.getAccount(request.getToAccountId());

        if (fromAccount == null || toAccount == null) {
            throw new IllegalStateException("Source or destination account not found");
        }

        if (fromAccount.getBalance() == null || fromAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new IllegalStateException("Insufficient funds");
        }

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setFromAccountId(request.getFromAccountId());
        transaction.setToAccountId(request.getToAccountId());
        transaction.setAmount(request.getAmount());
        transaction.setStatus("COMPLETED");
        transaction.setTransactionId("TXN-" + UUID.randomUUID());
        transaction.setIdempotencyKey(idempotencyKey);

        PaymentTransaction saved = repository.save(transaction);

        PaymentEvent event = new PaymentEvent();
        event.setTransactionId(saved.getTransactionId());
        event.setFromAccountId(saved.getFromAccountId());
        event.setToAccountId(saved.getToAccountId());
        event.setAmount(saved.getAmount());
        event.setStatus(saved.getStatus());

        paymentProducer.publish(event);

        return saved;
    }

    public Optional<PaymentTransaction> getByTransactionId(String transactionId) {
        return repository.findByTransactionId(transactionId);
    }
}

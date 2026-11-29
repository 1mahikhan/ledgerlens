package com.ledgerlens.transaction;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ledgerlens.account.Account;
import com.ledgerlens.account.AccountRepository;
import com.ledgerlens.common.NotFoundException;

@Service
public class TransactionService {

    private final TransactionRepository transactions;
    private final AccountRepository accounts;

    public TransactionService(TransactionRepository transactions, AccountRepository accounts) {
        this.transactions = transactions;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> listForAccount(Long userId, Long accountId) {
        findAccount(userId, accountId);
        return transactions.findByAccountIdOrderByDateDesc(accountId).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional
    public TransactionResponse create(Long userId, Long accountId, TransactionRequest request) {
        Account account = findAccount(userId, accountId);
        Category category = request.category() != null ? request.category() : Category.OTHER;

        Transaction saved = transactions.save(new Transaction(account, request.date(),
                request.description(), request.merchant(), request.amount(), category));
        return TransactionResponse.from(saved);
    }

    @Transactional
    public TransactionResponse update(Long userId, Long id, TransactionRequest request) {
        Transaction t = findTransaction(userId, id);
        t.setDate(request.date());
        t.setDescription(request.description());
        t.setMerchant(request.merchant());
        t.setAmount(request.amount());
        if (request.category() != null) {
            t.setCategory(request.category());
        }
        return TransactionResponse.from(t);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        transactions.delete(findTransaction(userId, id));
    }

    private Account findAccount(Long userId, Long id) {
        return accounts.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new NotFoundException("Account " + id + " not found"));
    }

    private Transaction findTransaction(Long userId, Long id) {
        return transactions.findByIdAndAccountOwnerId(id, userId)
                .orElseThrow(() -> new NotFoundException("Transaction " + id + " not found"));
    }
}

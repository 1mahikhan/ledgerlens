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
    public List<TransactionResponse> listForAccount(Long accountId) {
        findAccount(accountId);
        return transactions.findByAccountIdOrderByDateDesc(accountId).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional
    public TransactionResponse create(Long accountId, TransactionRequest request) {
        Account account = findAccount(accountId);
        Category category = request.category() != null ? request.category() : Category.OTHER;

        Transaction saved = transactions.save(new Transaction(account, request.date(),
                request.description(), request.merchant(), request.amount(), category));
        return TransactionResponse.from(saved);
    }

    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction t = findTransaction(id);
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
    public void delete(Long id) {
        transactions.delete(findTransaction(id));
    }

    private Account findAccount(Long id) {
        return accounts.findById(id)
                .orElseThrow(() -> new NotFoundException("Account " + id + " not found"));
    }

    private Transaction findTransaction(Long id) {
        return transactions.findById(id)
                .orElseThrow(() -> new NotFoundException("Transaction " + id + " not found"));
    }
}

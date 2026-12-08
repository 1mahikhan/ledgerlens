package com.ledgerlens.transaction;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccountIdOrderByDateDesc(Long accountId);

    Optional<Transaction> findByIdAndAccountOwnerId(Long id, Long ownerId);

    List<Transaction> findByAccountOwnerIdAndDateBetween(Long ownerId, LocalDate start, LocalDate end);

    List<Transaction> findByAccountOwnerId(Long ownerId);
}

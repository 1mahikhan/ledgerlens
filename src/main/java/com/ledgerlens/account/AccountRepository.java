package com.ledgerlens.account;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findByOwnerIdOrderByIdAsc(Long ownerId);

    Optional<Account> findByIdAndOwnerId(Long id, Long ownerId);
}

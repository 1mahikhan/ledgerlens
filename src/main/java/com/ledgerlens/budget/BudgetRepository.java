package com.ledgerlens.budget;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ledgerlens.transaction.Category;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findByOwnerIdAndMonth(Long ownerId, String month);

    Optional<Budget> findByOwnerIdAndCategoryAndMonth(Long ownerId, Category category, String month);

    Optional<Budget> findByIdAndOwnerId(Long id, Long ownerId);
}

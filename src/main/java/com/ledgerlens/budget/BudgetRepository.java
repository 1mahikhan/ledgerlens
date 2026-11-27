package com.ledgerlens.budget;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ledgerlens.transaction.Category;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findByMonth(String month);

    Optional<Budget> findByCategoryAndMonth(Category category, String month);
}

package com.ledgerlens.report;

import java.math.BigDecimal;

import com.ledgerlens.budget.Budget;
import com.ledgerlens.transaction.Category;

// remaining goes negative once you're over budget
public record BudgetVsActual(
        Long budgetId,
        Category category,
        BigDecimal budget,
        BigDecimal spent,
        BigDecimal remaining,
        boolean overBudget) {

    public static BudgetVsActual from(Budget budget, BigDecimal spent) {
        BigDecimal remaining = budget.getLimit().subtract(spent);
        return new BudgetVsActual(budget.getId(), budget.getCategory(), budget.getLimit(), spent, remaining,
                remaining.signum() < 0);
    }
}

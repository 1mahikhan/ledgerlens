package com.ledgerlens.budget;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ledgerlens.common.NotFoundException;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetRepository budgets;

    public BudgetController(BudgetRepository budgets) {
        this.budgets = budgets;
    }

    @GetMapping
    public List<Budget> list(@RequestParam String month) {
        return budgets.findByMonth(month);
    }

    // PUT so setting a budget twice just updates the limit instead of making a duplicate
    @PutMapping
    public Budget set(@Valid @RequestBody BudgetRequest request) {
        Budget budget = budgets.findByCategoryAndMonth(request.category(), request.month())
                .orElse(new Budget(request.category(), request.month(), request.limit()));
        budget.setLimit(request.limit());
        return budgets.save(budget);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        Budget budget = budgets.findById(id)
                .orElseThrow(() -> new NotFoundException("Budget " + id + " not found"));
        budgets.delete(budget);
    }
}

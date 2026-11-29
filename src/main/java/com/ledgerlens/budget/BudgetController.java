package com.ledgerlens.budget;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
import com.ledgerlens.user.UserRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetRepository budgets;
    private final UserRepository users;

    public BudgetController(BudgetRepository budgets, UserRepository users) {
        this.budgets = budgets;
        this.users = users;
    }

    @GetMapping
    public List<Budget> list(@AuthenticationPrincipal Jwt jwt, @RequestParam String month) {
        return budgets.findByOwnerIdAndMonth(userId(jwt), month);
    }

    // PUT so setting a budget twice just updates the limit instead of making a duplicate
    @PutMapping
    public Budget set(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BudgetRequest request) {
        Long userId = userId(jwt);
        Budget budget = budgets.findByOwnerIdAndCategoryAndMonth(userId, request.category(), request.month())
                .orElse(new Budget(users.getReferenceById(userId), request.category(), request.month(),
                        request.limit()));
        budget.setLimit(request.limit());
        return budgets.save(budget);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Budget budget = budgets.findByIdAndOwnerId(id, userId(jwt))
                .orElseThrow(() -> new NotFoundException("Budget " + id + " not found"));
        budgets.delete(budget);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}

package com.ledgerlens.report;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public List<CategorySpending> spendingByCategory(@AuthenticationPrincipal Jwt jwt,
            @RequestParam String month) {
        return service.spendingByCategory(userId(jwt), month);
    }

    @GetMapping("/monthly")
    public List<MonthlySpending> spendingByMonth(@AuthenticationPrincipal Jwt jwt, @RequestParam String from,
            @RequestParam String to) {
        return service.spendingByMonth(userId(jwt), from, to);
    }

    @GetMapping("/budgets")
    public List<BudgetVsActual> budgetVsActual(@AuthenticationPrincipal Jwt jwt, @RequestParam String month) {
        return service.budgetVsActual(userId(jwt), month);
    }

    @GetMapping("/unusual")
    public List<UnusualCharge> unusualCharges(@AuthenticationPrincipal Jwt jwt) {
        return service.unusualCharges(userId(jwt));
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}

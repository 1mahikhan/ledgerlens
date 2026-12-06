package com.ledgerlens;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BudgetReportApiTests {

    @Autowired
    MockMvc mvc;

    String auth;

    Long accountId;

    @BeforeEach
    void setUp() throws Exception {
        auth = TestUsers.register(mvc, "budgets@example.com");
        accountId = TestUsers.createAccount(mvc, auth, "Checking");
    }

    @Test
    void comparesEachBudgetWithWhatWasSpent() throws Exception {
        setBudget(auth, "GROCERIES", "2026-11", "100");
        setBudget(auth, "DINING", "2026-11", "150");
        setBudget(auth, "HEALTH", "2026-11", "50");
        setBudget(auth, "DINING", "2026-10", "10");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-02", "-80.25", "GROCERIES");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-09", "-40.00", "GROCERIES");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-05", "-25.50", "DINING");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-12", "-30.00", "DINING");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-20", "-12.00", "SHOPPING");

        mvc.perform(get("/api/reports/budgets").param("month", "2026-11").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].category").value("GROCERIES"))
                .andExpect(jsonPath("$[0].budget").value(100))
                .andExpect(jsonPath("$[0].spent").value(120.25))
                .andExpect(jsonPath("$[0].remaining").value(-20.25))
                .andExpect(jsonPath("$[0].overBudget").value(true))
                .andExpect(jsonPath("$[1].category").value("DINING"))
                .andExpect(jsonPath("$[1].spent").value(55.50))
                .andExpect(jsonPath("$[1].remaining").value(94.50))
                .andExpect(jsonPath("$[1].overBudget").value(false))
                .andExpect(jsonPath("$[2].category").value("HEALTH"))
                .andExpect(jsonPath("$[2].spent").value(0))
                .andExpect(jsonPath("$[2].remaining").value(50))
                .andExpect(jsonPath("$[2].overBudget").value(false));
    }

    @Test
    void onlyUsesYourOwnBudgetsAndSpending() throws Exception {
        String bob = TestUsers.register(mvc, "bob.budgets@example.com");
        Long bobAccountId = TestUsers.createAccount(mvc, bob, "Bob Checking");
        setBudget(auth, "DINING", "2026-11", "150");
        setBudget(bob, "DINING", "2026-11", "20");
        setBudget(bob, "RENT", "2026-11", "1000");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-05", "-25.50", "DINING");
        TestUsers.addTransaction(mvc, bob, bobAccountId, "2026-11-06", "-99.00", "DINING");

        mvc.perform(get("/api/reports/budgets").param("month", "2026-11").header("Authorization", auth))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].budget").value(150))
                .andExpect(jsonPath("$[0].spent").value(25.50))
                .andExpect(jsonPath("$[0].overBudget").value(false));
        mvc.perform(get("/api/reports/budgets").param("month", "2026-11").header("Authorization", bob))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].category").value("DINING"))
                .andExpect(jsonPath("$[0].spent").value(99.00))
                .andExpect(jsonPath("$[0].overBudget").value(true));
    }

    @Test
    void badMonthIs400() throws Exception {
        mvc.perform(get("/api/reports/budgets").param("month", "2026-00").header("Authorization", auth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    private void setBudget(String user, String category, String month, String limit) throws Exception {
        String body = """
                {"category": "%s", "month": "%s", "limit": %s}
                """.formatted(category, month, limit);

        mvc.perform(put("/api/budgets").header("Authorization", user)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }
}

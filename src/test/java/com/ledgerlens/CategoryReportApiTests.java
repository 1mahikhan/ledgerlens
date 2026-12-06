package com.ledgerlens;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CategoryReportApiTests {

    @Autowired
    MockMvc mvc;

    String auth;

    Long accountId;

    @BeforeEach
    void setUp() throws Exception {
        auth = TestUsers.register(mvc, "categories@example.com");
        accountId = TestUsers.createAccount(mvc, auth, "Checking");
    }

    @Test
    void addsUpSpendingPerCategoryBiggestFirst() throws Exception {
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-02", "-42.17", "GROCERIES");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-20", "-10.00", "GROCERIES");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-05", "-25.50", "DINING");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-15", "1200.00", "INCOME");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-16", "-500.00", "TRANSFER");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-10-31", "-99.00", "GROCERIES");

        mvc.perform(get("/api/reports/categories").param("month", "2026-11").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].category").value("GROCERIES"))
                .andExpect(jsonPath("$[0].spent").value(52.17))
                .andExpect(jsonPath("$[1].category").value("DINING"))
                .andExpect(jsonPath("$[1].spent").value(25.50));
    }

    @Test
    void onlyCountsYourOwnTransactions() throws Exception {
        String bob = TestUsers.register(mvc, "bob.categories@example.com");
        Long bobAccountId = TestUsers.createAccount(mvc, bob, "Bob Checking");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-02", "-40.00", "GROCERIES");
        TestUsers.addTransaction(mvc, bob, bobAccountId, "2026-11-03", "-300.00", "GROCERIES");

        mvc.perform(get("/api/reports/categories").param("month", "2026-11").header("Authorization", auth))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].spent").value(40.00));
        mvc.perform(get("/api/reports/categories").param("month", "2026-11").header("Authorization", bob))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].spent").value(300.00));
    }

    @Test
    void badMonthIs400() throws Exception {
        mvc.perform(get("/api/reports/categories").param("month", "2026-13").header("Authorization", auth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        mvc.perform(get("/api/reports/categories").param("month", "November").header("Authorization", auth))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/reports/categories").header("Authorization", auth))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportsNeedToken() throws Exception {
        mvc.perform(get("/api/reports/categories").param("month", "2026-11"))
                .andExpect(status().isUnauthorized());
    }
}

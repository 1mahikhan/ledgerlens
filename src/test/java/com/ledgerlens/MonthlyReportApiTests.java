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
class MonthlyReportApiTests {

    @Autowired
    MockMvc mvc;

    String auth;

    Long accountId;

    @BeforeEach
    void setUp() throws Exception {
        auth = TestUsers.register(mvc, "monthly@example.com");
        accountId = TestUsers.createAccount(mvc, auth, "Checking");
    }

    @Test
    void totalsEveryMonthInTheRange() throws Exception {
        TestUsers.addTransaction(mvc, auth, accountId, "2026-07-31", "-70.00", "DINING");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-08-01", "-20.00", "DINING");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-08-31", "-15.25", "GROCERIES");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-10-10", "-100.00", "RENT");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-10-15", "900.00", "INCOME");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-30", "-5.00", "OTHER");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-12-01", "-60.00", "DINING");

        mvc.perform(get("/api/reports/monthly").param("from", "2026-08").param("to", "2026-11")
                .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].month").value("2026-08"))
                .andExpect(jsonPath("$[0].spent").value(35.25))
                .andExpect(jsonPath("$[1].month").value("2026-09"))
                .andExpect(jsonPath("$[1].spent").value(0))
                .andExpect(jsonPath("$[2].spent").value(100.00))
                .andExpect(jsonPath("$[3].month").value("2026-11"))
                .andExpect(jsonPath("$[3].spent").value(5.00));
    }

    @Test
    void onlyCountsYourOwnTransactions() throws Exception {
        String bob = TestUsers.register(mvc, "bob.monthly@example.com");
        Long bobAccountId = TestUsers.createAccount(mvc, bob, "Bob Checking");
        TestUsers.addTransaction(mvc, auth, accountId, "2026-11-02", "-40.00", "GROCERIES");
        TestUsers.addTransaction(mvc, bob, bobAccountId, "2026-11-03", "-300.00", "GROCERIES");

        mvc.perform(get("/api/reports/monthly").param("from", "2026-11").param("to", "2026-11")
                .header("Authorization", auth))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].spent").value(40.00));
    }

    @Test
    void backwardsOrHugeRangeIs400() throws Exception {
        mvc.perform(get("/api/reports/monthly").param("from", "2026-11").param("to", "2026-10")
                .header("Authorization", auth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        mvc.perform(get("/api/reports/monthly").param("from", "2024-01").param("to", "2026-01")
                .header("Authorization", auth))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/reports/monthly").param("from", "2024-02").param("to", "2026-01")
                .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(24)));
        mvc.perform(get("/api/reports/monthly").param("from", "2026-1").param("to", "2026-11")
                .header("Authorization", auth))
                .andExpect(status().isBadRequest());
    }
}

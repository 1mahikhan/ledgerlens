package com.ledgerlens;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class TransactionApiTests {

    @Autowired
    MockMvc mvc;

    String auth;

    Long accountId;

    @BeforeEach
    void setUp() throws Exception {
        auth = TestUsers.register(mvc, "transactions@example.com");
        accountId = TestUsers.createAccount(mvc, auth, "Test Checking");
    }

    @Test
    void addTransactionAndListNewestFirst() throws Exception {
        addTransaction("2026-11-01", "Trader Joe's", "-42.17", "GROCERIES");
        addTransaction("2026-11-15", "Paycheck", "1200.00", "INCOME");

        mvc.perform(get("/api/accounts/" + accountId + "/transactions").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].description").value("Paycheck"))
                .andExpect(jsonPath("$[1].amount").value(-42.17));
    }

    @Test
    void categoryDefaultsToOther() throws Exception {
        String body = """
                {"date": "2026-11-03", "description": "Mystery charge", "amount": -9.99}
                """;

        mvc.perform(post("/api/accounts/" + accountId + "/transactions").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("OTHER"));
    }

    @Test
    void transactionForMissingAccountIs404() throws Exception {
        String body = """
                {"date": "2026-11-03", "description": "Coffee", "amount": -4.50}
                """;

        mvc.perform(post("/api/accounts/9999/transactions").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    void budgetPutTwiceUpdatesInsteadOfDuplicating() throws Exception {
        String body = """
                {"category": "DINING", "month": "2026-11", "limit": 150}
                """;
        String updated = """
                {"category": "DINING", "month": "2026-11", "limit": 200}
                """;

        mvc.perform(put("/api/budgets").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(put("/api/budgets").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(updated))
                .andExpect(status().isOk());

        mvc.perform(get("/api/budgets").param("month", "2026-11").header("Authorization", auth))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].limit").value(200));
    }

    private void addTransaction(String date, String description, String amount, String category) throws Exception {
        String body = """
                {"date": "%s", "description": "%s", "amount": %s, "category": "%s"}
                """.formatted(date, description, amount, category);

        mvc.perform(post("/api/accounts/" + accountId + "/transactions").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }
}

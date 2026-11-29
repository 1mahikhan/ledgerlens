package com.ledgerlens;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OwnershipApiTests {

    @Autowired
    MockMvc mvc;

    String alice;

    String bob;

    Long aliceAccountId;

    @BeforeEach
    void setUp() throws Exception {
        alice = TestUsers.register(mvc, "alice@example.com");
        bob = TestUsers.register(mvc, "bob@example.com");
        aliceAccountId = TestUsers.createAccount(mvc, alice, "Alice Checking");
    }

    @Test
    void listOnlyShowsYourOwnAccounts() throws Exception {
        TestUsers.createAccount(mvc, bob, "Bob Savings");

        mvc.perform(get("/api/accounts").header("Authorization", alice))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Alice Checking"));
    }

    @Test
    void cannotReadOrChangeSomeoneElsesAccount() throws Exception {
        String body = """
                {"name": "Mine now", "type": "CHECKING"}
                """;

        mvc.perform(get("/api/accounts/" + aliceAccountId).header("Authorization", bob))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/accounts/" + aliceAccountId).header("Authorization", bob)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/accounts/" + aliceAccountId).header("Authorization", bob))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/accounts/" + aliceAccountId).header("Authorization", alice))
                .andExpect(jsonPath("$.name").value("Alice Checking"));
    }

    @Test
    void cannotTouchSomeoneElsesTransactions() throws Exception {
        String body = """
                {"date": "2026-11-03", "description": "Coffee", "amount": -4.50}
                """;

        MvcResult result = mvc.perform(post("/api/accounts/" + aliceAccountId + "/transactions")
                .header("Authorization", alice)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        Number transactionId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/accounts/" + aliceAccountId + "/transactions").header("Authorization", bob))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/accounts/" + aliceAccountId + "/transactions").header("Authorization", bob)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/transactions/" + transactionId).header("Authorization", bob))
                .andExpect(status().isNotFound());
    }

    @Test
    void budgetsAreSeparatePerUser() throws Exception {
        String aliceBudget = """
                {"category": "DINING", "month": "2026-11", "limit": 150}
                """;
        String bobBudget = """
                {"category": "DINING", "month": "2026-11", "limit": 80}
                """;

        mvc.perform(put("/api/budgets").header("Authorization", alice)
                .contentType(MediaType.APPLICATION_JSON).content(aliceBudget))
                .andExpect(status().isOk());
        mvc.perform(put("/api/budgets").header("Authorization", bob)
                .contentType(MediaType.APPLICATION_JSON).content(bobBudget))
                .andExpect(status().isOk());

        mvc.perform(get("/api/budgets").param("month", "2026-11").header("Authorization", alice))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].limit").value(150));
    }
}

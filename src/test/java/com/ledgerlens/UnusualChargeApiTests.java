package com.ledgerlens;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class UnusualChargeApiTests {

    @Autowired
    MockMvc mvc;

    String auth;

    Long accountId;

    @BeforeEach
    void setUp() throws Exception {
        auth = TestUsers.register(mvc, "unusual@example.com");
        accountId = TestUsers.createAccount(mvc, auth, "Card");
    }

    @Test
    void flagsBigChargeAndDuplicateWithReasons() throws Exception {
        addUsualDining(auth, accountId);
        addCharge(auth, accountId, "2026-11-05", "Steakhouse", "-60.00", "DINING");
        addCharge(auth, accountId, "2026-11-10", "Netflix", "-15.49", "ENTERTAINMENT");
        addCharge(auth, accountId, "2026-11-11", "Netflix", "-15.49", "ENTERTAINMENT");

        mvc.perform(get("/api/reports/unusual").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].merchant").value("Netflix"))
                .andExpect(jsonPath("$[0].date").value("2026-11-11"))
                .andExpect(jsonPath("$[0].type").value("POSSIBLE_DUPLICATE"))
                .andExpect(jsonPath("$[0].reason").value("Same merchant and amount as a charge on 2026-11-10 (1 day earlier)"))
                .andExpect(jsonPath("$[1].merchant").value("Steakhouse"))
                .andExpect(jsonPath("$[1].amount").value(60.00))
                .andExpect(jsonPath("$[1].type").value("HIGH_FOR_CATEGORY"))
                .andExpect(jsonPath("$[1].transactionId").exists());
    }

    @Test
    void onlyUsesYourOwnTransactions() throws Exception {
        String bob = TestUsers.register(mvc, "bob.unusual@example.com");
        Long bobAccountId = TestUsers.createAccount(mvc, bob, "Bob Card");

        addUsualDining(auth, accountId);
        addCharge(auth, accountId, "2026-11-05", "Steakhouse", "-60.00", "DINING");
        addCharge(auth, accountId, "2026-11-10", "Netflix", "-15.49", "ENTERTAINMENT");
        for (int day = 1; day <= 5; day++) {
            addCharge(bob, bobAccountId, "2026-10-0" + day, "Fancy Place " + day, "-200.00", "DINING");
        }
        addCharge(bob, bobAccountId, "2026-11-11", "Netflix", "-15.49", "ENTERTAINMENT");

        mvc.perform(get("/api/reports/unusual").header("Authorization", auth))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].merchant").value("Steakhouse"))
                .andExpect(jsonPath("$[0].reason").value(
                        "$60.00 is 9.6 standard deviations above your average DINING charge of $24.00"));
        mvc.perform(get("/api/reports/unusual").header("Authorization", bob))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unusualNeedsToken() throws Exception {
        mvc.perform(get("/api/reports/unusual"))
                .andExpect(status().isUnauthorized());
    }

    private void addUsualDining(String user, Long account) throws Exception {
        addCharge(user, account, "2026-10-01", "Chipotle", "-20.00", "DINING");
        addCharge(user, account, "2026-10-08", "Sweetgreen", "-25.00", "DINING");
        addCharge(user, account, "2026-10-15", "Joes Pizza", "-30.00", "DINING");
        addCharge(user, account, "2026-10-22", "Chipotle", "-20.00", "DINING");
        addCharge(user, account, "2026-10-29", "Sweetgreen", "-25.00", "DINING");
    }

    private void addCharge(String user, Long account, String date, String merchant, String amount,
            String category) throws Exception {
        String body = """
                {"date": "%s", "description": "%s", "merchant": "%s", "amount": %s, "category": "%s"}
                """.formatted(date, merchant, merchant, amount, category);

        mvc.perform(post("/api/accounts/" + account + "/transactions").header("Authorization", user)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }
}

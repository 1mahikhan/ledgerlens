package com.ledgerlens;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

// registers a user through the real API and hands back the "Bearer ..." header value
class TestUsers {

    static String register(MockMvc mvc, String email) throws Exception {
        String body = """
                {"email": "%s", "password": "password123"}
                """.formatted(email);

        MvcResult result = mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
        return "Bearer " + token;
    }

    static Long createAccount(MockMvc mvc, String auth, String name) throws Exception {
        String body = """
                {"name": "%s", "type": "CHECKING"}
                """.formatted(name);

        MvcResult result = mvc.perform(post("/api/accounts").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    static void addTransaction(MockMvc mvc, String auth, Long accountId, String date, String amount,
            String category) throws Exception {
        String body = """
                {"date": "%s", "description": "Test %s", "amount": %s, "category": "%s"}
                """.formatted(date, category, amount, category);

        mvc.perform(post("/api/accounts/" + accountId + "/transactions").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }
}

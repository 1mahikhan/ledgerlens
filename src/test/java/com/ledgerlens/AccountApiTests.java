package com.ledgerlens;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
class AccountApiTests {

    @Autowired
    MockMvc mvc;

    String auth;

    @BeforeEach
    void setUp() throws Exception {
        auth = TestUsers.register(mvc, "accounts@example.com");
    }

    @Test
    void createAndFetchAccount() throws Exception {
        String body = """
                {"name": "Chase Checking", "type": "CHECKING"}
                """;

        mvc.perform(post("/api/accounts").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Chase Checking"));

        mvc.perform(get("/api/accounts").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("CHECKING"));
    }

    @Test
    void rejectsBlankName() throws Exception {
        String body = """
                {"name": "", "type": "SAVINGS"}
                """;

        mvc.perform(post("/api/accounts").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").exists());
    }

    @Test
    void missingAccountIs404() throws Exception {
        mvc.perform(get("/api/accounts/9999").header("Authorization", auth))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Account 9999 not found"));

        mvc.perform(delete("/api/accounts/9999").header("Authorization", auth))
                .andExpect(status().isNotFound());
    }
}

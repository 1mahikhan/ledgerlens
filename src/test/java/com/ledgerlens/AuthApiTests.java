package com.ledgerlens;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class AuthApiTests {

    @Autowired
    MockMvc mvc;

    @Test
    void registerThenLogin() throws Exception {
        String auth = TestUsers.register(mvc, "maya@example.com");

        mvc.perform(get("/api/accounts").header("Authorization", auth))
                .andExpect(status().isOk());

        String body = """
                {"email": "Maya@Example.com", "password": "password123"}
                """;
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString());
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        TestUsers.register(mvc, "sam@example.com");

        String body = """
                {"email": "sam@example.com", "password": "not-my-password"}
                """;
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Wrong email or password"));
    }

    @Test
    void unknownEmailIs401() throws Exception {
        String body = """
                {"email": "nobody@example.com", "password": "password123"}
                """;
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sameEmailTwiceIs409() throws Exception {
        TestUsers.register(mvc, "lee@example.com");

        String body = """
                {"email": "lee@example.com", "password": "password456"}
                """;
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void shortPasswordIs400() throws Exception {
        String body = """
                {"email": "kim@example.com", "password": "short"}
                """;
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").exists());
    }

    @Test
    void noTokenIs401() throws Exception {
        mvc.perform(get("/api/accounts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void badTokenIs401() throws Exception {
        mvc.perform(get("/api/accounts").header("Authorization", "Bearer not.a.real.token"))
                .andExpect(status().isUnauthorized());
    }
}

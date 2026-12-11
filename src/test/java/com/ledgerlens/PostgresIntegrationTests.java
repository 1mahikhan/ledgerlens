package com.ledgerlens;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

// the other tests use H2, this one runs the demo flow against the same Postgres version as production.
// it needs Docker, so it is skipped on a machine without it and always runs in GitHub Actions
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class PostgresIntegrationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    MockMvc mvc;

    @Test
    void demoStatementWorksOnPostgres() throws Exception {
        String auth = TestUsers.register(mvc, "postgres@example.com");
        Long accountId = TestUsers.createAccount(mvc, auth, "Chase card");
        MockMultipartFile file = new MockMultipartFile("file", "chase-demo.csv", "text/csv",
                Files.readAllBytes(Path.of("demo", "chase-demo.csv")));

        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(file).header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(19));

        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(file).header("Authorization", auth))
                .andExpect(jsonPath("$.imported").value(0))
                .andExpect(jsonPath("$.skippedDuplicates").value(19));

        mvc.perform(get("/api/reports/unusual").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].type", hasItems("HIGH_FOR_CATEGORY", "POSSIBLE_DUPLICATE")));

        mvc.perform(get("/api/reports/monthly").param("from", "2026-09").param("to", "2026-11")
                .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].spent").value(63.60))
                .andExpect(jsonPath("$[1].spent").value(130.54))
                .andExpect(jsonPath("$[2].month").value("2026-11"))
                .andExpect(jsonPath("$[2].spent").value(713.44));
    }
}

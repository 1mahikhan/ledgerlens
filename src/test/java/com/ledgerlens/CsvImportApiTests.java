package com.ledgerlens;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.InputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CsvImportApiTests {

    @Autowired
    MockMvc mvc;

    String auth;

    Long accountId;

    @BeforeEach
    void setUp() throws Exception {
        auth = TestUsers.register(mvc, "importer@example.com");
        accountId = TestUsers.createAccount(mvc, auth, "Chase Freedom");
    }

    @Test
    void importsChaseFile() throws Exception {
        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(csvFile("/csv/chase-card.csv"))
                .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.format").value("CHASE_CARD"))
                .andExpect(jsonPath("$.imported").value(6))
                .andExpect(jsonPath("$.skippedDuplicates").value(0));

        mvc.perform(get("/api/accounts/" + accountId + "/transactions").header("Authorization", auth))
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[0].amount").value(250.0))
                .andExpect(jsonPath("$[5].merchant").value("Trader Joe's"))
                .andExpect(jsonPath("$[5].category").value("OTHER"));
    }

    @Test
    void importingSameFileTwiceSkipsDuplicates() throws Exception {
        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(csvFile("/csv/bofa-checking.csv"))
                .header("Authorization", auth))
                .andExpect(jsonPath("$.imported").value(5));

        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(csvFile("/csv/bofa-checking.csv"))
                .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(0))
                .andExpect(jsonPath("$.skippedDuplicates").value(5));
    }

    @Test
    void unknownFormatIs400() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "random.csv", "text/csv",
                "a,b,c\n1,2,3\n".getBytes());

        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(file).header("Authorization", auth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void cannotImportIntoSomeoneElsesAccount() throws Exception {
        String other = TestUsers.register(mvc, "other@example.com");

        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(csvFile("/csv/chase-card.csv"))
                .header("Authorization", other))
                .andExpect(status().isNotFound());
    }

    @Test
    void importNeedsToken() throws Exception {
        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(csvFile("/csv/chase-card.csv")))
                .andExpect(status().isUnauthorized());
    }

    private MockMultipartFile csvFile(String path) throws Exception {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            return new MockMultipartFile("file", "statement.csv", "text/csv", in.readAllBytes());
        }
    }
}

package com.ledgerlens;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.InputStream;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ledgerlens.importing.CategoryClassifier;
import com.ledgerlens.transaction.Category;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassifiedImportApiTests {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    CategoryClassifier classifier;

    String auth;

    Long accountId;

    @BeforeEach
    void setUp() throws Exception {
        auth = TestUsers.register(mvc, "classified@example.com");
        accountId = TestUsers.createAccount(mvc, auth, "BofA Checking");
    }

    @Test
    void importedRowsGetTheClassifiersCategories() throws Exception {
        when(classifier.classify(anyList())).thenReturn(List.of(Category.DINING, Category.INCOME, Category.HEALTH,
                Category.UTILITIES, Category.RENT));

        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(csvFile("/csv/bofa-checking.csv"))
                .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(5));

        mvc.perform(get("/api/accounts/" + accountId + "/transactions").header("Authorization", auth))
                .andExpect(jsonPath("$[0].category").value("RENT"))
                .andExpect(jsonPath("$[1].category").value("UTILITIES"))
                .andExpect(jsonPath("$[2].category").value("HEALTH"))
                .andExpect(jsonPath("$[3].category").value("INCOME"))
                .andExpect(jsonPath("$[4].category").value("DINING"));
    }

    @Test
    void onlyNewRowsAreSentToTheClassifier() throws Exception {
        when(classifier.classify(anyList())).thenAnswer(call -> {
            List<String> descriptions = call.getArgument(0);
            return descriptions.stream().map(d -> Category.OTHER).toList();
        });

        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(csvFile("/csv/bofa-checking.csv"))
                .header("Authorization", auth));
        mvc.perform(multipart("/api/accounts/" + accountId + "/import").file(csvFile("/csv/bofa-checking.csv"))
                .header("Authorization", auth))
                .andExpect(jsonPath("$.imported").value(0));

        verify(classifier).classify(List.of());
    }

    private MockMultipartFile csvFile(String path) throws Exception {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            return new MockMultipartFile("file", "statement.csv", "text/csv", in.readAllBytes());
        }
    }
}

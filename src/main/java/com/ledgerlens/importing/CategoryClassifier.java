package com.ledgerlens.importing;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.ledgerlens.transaction.Category;

// calls the Python classifier in classifier/, an empty url turns it off
@Component
public class CategoryClassifier {

    private static final Logger log = LoggerFactory.getLogger(CategoryClassifier.class);

    // the Python side accepts at most 1000 descriptions per request
    private static final int BATCH_SIZE = 500;

    private final RestClient client;
    private final double minConfidence;

    public CategoryClassifier(@Value("${ledgerlens.classifier.url:}") String url,
            @Value("${ledgerlens.classifier.min-confidence:0.6}") double minConfidence,
            @Value("${ledgerlens.classifier.timeout-ms:2000}") long timeoutMs) {
        this.minConfidence = minConfidence;
        if (url.isBlank()) {
            this.client = null;
        } else {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
            factory.setReadTimeout(Duration.ofMillis(timeoutMs));
            this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        }
    }

    // never throws: if the service is off, down, slow or unsure, the row gets OTHER like before
    public List<Category> classify(List<String> descriptions) {
        List<Category> categories = new ArrayList<>(Collections.nCopies(descriptions.size(), Category.OTHER));
        if (client == null) {
            return categories;
        }

        try {
            for (int start = 0; start < descriptions.size(); start += BATCH_SIZE) {
                List<String> batch = descriptions.subList(start, Math.min(start + BATCH_SIZE, descriptions.size()));
                PredictResponse response = client.post()
                        .uri("/predict")
                        .body(new PredictRequest(batch))
                        .retrieve()
                        .body(PredictResponse.class);
                for (int i = 0; i < batch.size(); i++) {
                    categories.set(start + i, pick(response.predictions().get(i)));
                }
            }
        } catch (RuntimeException e) {
            log.warn("Classifier failed, using OTHER for the rest: {}", e.getMessage());
        }
        return categories;
    }

    private Category pick(Prediction prediction) {
        if (prediction.category() == null || prediction.confidence() < minConfidence) {
            return Category.OTHER;
        }
        try {
            return Category.valueOf(prediction.category());
        } catch (IllegalArgumentException e) {
            return Category.OTHER;
        }
    }

    record PredictRequest(List<String> descriptions) {
    }

    record PredictResponse(List<Prediction> predictions) {
    }

    record Prediction(String category, double confidence) {
    }
}

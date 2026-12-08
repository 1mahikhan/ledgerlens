package com.ledgerlens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.ledgerlens.importing.CategoryClassifier;
import com.ledgerlens.transaction.Category;
import com.sun.net.httpserver.HttpServer;

// runs a tiny fake classifier on a random port instead of the real Python service
class CategoryClassifierTests {

    HttpServer server;

    List<String> requests = new ArrayList<>();

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void emptyUrlMeansEverythingIsOther() {
        CategoryClassifier classifier = new CategoryClassifier("", 0.6, 2000);

        assertEquals(List.of(Category.OTHER, Category.OTHER), classifier.classify(List.of("NETFLIX.COM", "UBER")));
    }

    @Test
    void usesConfidentPredictionsOnly() throws IOException {
        String url = startServer(200, """
                {"predictions": [
                  {"category": "ENTERTAINMENT", "confidence": 0.93},
                  {"category": "TRANSPORT", "confidence": 0.41},
                  {"category": "PETS", "confidence": 0.99}
                ]}""", 0);
        CategoryClassifier classifier = new CategoryClassifier(url, 0.6, 2000);

        List<Category> categories = classifier.classify(List.of("NETFLIX.COM", "UBER   *TRIP", "PETCO"));

        assertEquals(List.of(Category.ENTERTAINMENT, Category.OTHER, Category.OTHER), categories);
        assertEquals(1, requests.size());
        assertEquals("{\"descriptions\":[\"NETFLIX.COM\",\"UBER   *TRIP\",\"PETCO\"]}", requests.get(0));
    }

    @Test
    void sendsBigImportsInBatches() throws IOException {
        String prediction = "{\"category\": \"DINING\", \"confidence\": 0.9}";
        String url = startServer(200, "{\"predictions\": [" + String.join(",", Collections.nCopies(500, prediction))
                + "]}", 0);
        CategoryClassifier classifier = new CategoryClassifier(url, 0.6, 2000);

        List<Category> categories = classifier.classify(Collections.nCopies(1000, "CHIPOTLE"));

        assertEquals(2, requests.size());
        assertEquals(Collections.nCopies(1000, Category.DINING), categories);
    }

    @Test
    void serverErrorFallsBackToOther() throws IOException {
        String url = startServer(500, "{\"detail\": \"boom\"}", 0);
        CategoryClassifier classifier = new CategoryClassifier(url, 0.6, 2000);

        assertEquals(List.of(Category.OTHER), classifier.classify(List.of("NETFLIX.COM")));
    }

    @Test
    void slowServerTimesOutAndFallsBackToOther() throws IOException {
        String url = startServer(200, "{\"predictions\": [{\"category\": \"ENTERTAINMENT\", \"confidence\": 0.9}]}",
                1000);
        CategoryClassifier classifier = new CategoryClassifier(url, 0.6, 200);

        assertTimeout(Duration.ofMillis(800),
                () -> assertEquals(List.of(Category.OTHER), classifier.classify(List.of("NETFLIX.COM"))));
    }

    @Test
    void stoppedServerFallsBackToOther() throws IOException {
        String url = startServer(200, "{}", 0);
        server.stop(0);
        server = null;
        CategoryClassifier classifier = new CategoryClassifier(url, 0.6, 2000);

        assertEquals(List.of(Category.OTHER), classifier.classify(List.of("NETFLIX.COM")));
    }

    private String startServer(int status, String body, long delayMs) throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/predict", exchange -> {
            requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        return "http://localhost:" + server.getAddress().getPort();
    }
}

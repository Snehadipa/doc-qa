package com.example.docqa;

import io.micrometer.core.annotation.Timed;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
public class QaController {
    record Doc(String name, String text) {}
    record Question(String question) {}
    record Answer(String answer, List<Rag.Chunk> sources) {}

    private static final Logger log = LoggerFactory.getLogger(QaController.class);
    private final Rag rag = new Rag();
    private final RestClient http = RestClient.create("https://generativelanguage.googleapis.com");
    @Value("${gemini.key:}") private String key;
    @Value("${gemini.model}") private String model;

    @PostMapping("/documents")
    Map<String, Integer> add(@RequestBody Doc d) {
        if (d.name() == null || d.text() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return Map.of("chunks", rag.add(d.name(), d.text()));
    }

    @Timed("qa.ask")
    @PostMapping("/ask")
    Answer ask(@RequestBody Question q) {
        if (q.question() == null || q.question().isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var context = rag.retrieve(q.question(), 3);
        if (context.isEmpty()) return new Answer("I don't know.", context);
        String text = generate(Rag.prompt(q.question(), context));
        boolean ok = Rag.valid(text, context.size());
        log.info("ask sources={} valid={}", context.size(), ok);
        return new Answer(ok ? text : "I don't know.", context);
    }

    private String generate(String prompt) {
        var body = Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
        var res = http.post().uri("/v1beta/models/{m}:generateContent", model)
                .header("x-goog-api-key", key).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(com.fasterxml.jackson.databind.JsonNode.class);
        return res.at("/candidates/0/content/parts/0/text").asText("");
    }
}

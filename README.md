# doc-qa
Spring Boot question answering over your documents: keyword retrieval, Gemini, citation validation, latency metrics.

    export GEMINI_API_KEY=...
    mvn spring-boot:run
    curl -X POST localhost:8080/documents -H 'Content-Type: application/json' -d '{"name":"m","text":"Tyres are checked weekly."}'
    curl -X POST localhost:8080/ask -H 'Content-Type: application/json' -d '{"question":"When are tyres checked?"}'
    curl localhost:8080/actuator/metrics/qa.ask

Documents are held in memory. No authentication, so run it locally only.

package com.example.docqa;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RagTest {
    @Test void retrievesTheRightParagraph() {
        var rag = new Rag();
        rag.add("manual", "Engine oil is checked daily.\n\nTyre pressure is checked weekly.");
        assertTrue(rag.retrieve("When is tyre pressure checked?", 1).get(0).text().contains("weekly"));
    }
    @Test void rejectsInventedCitations() {
        assertTrue(Rag.valid("Weekly [1]", 1));
        assertFalse(Rag.valid("Weekly [4]", 1));
        assertFalse(Rag.valid("Weekly", 1));
    }
}

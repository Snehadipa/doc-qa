package com.example.docqa;

import java.util.*;

/** Retrieval, prompt building and response validation. No framework code. */
public class Rag {
    public record Chunk(String doc, int index, String text) {}
    private final List<Chunk> chunks = new ArrayList<>();

    public synchronized int add(String doc, String text) {
        int n = 0;
        for (String para : text.split("\\n\\s*\\n")) {
            if (!para.isBlank()) chunks.add(new Chunk(doc, n++, para.strip()));
        }
        return n;
    }

    static Set<String> words(String s) {
        Set<String> out = new HashSet<>();
        for (String w : s.toLowerCase(Locale.ROOT).split("\\W+"))
            if (w.length() > 2 && !Set.of("the", "and", "what", "how", "are", "for").contains(w)) out.add(w);
        return out;
    }

    /** Keyword-overlap retrieval: top k chunks sharing at least one word. */
    public synchronized List<Chunk> retrieve(String question, int k) {
        Set<String> q = words(question);
        return chunks.stream()
                .filter(c -> overlap(q, c) > 0)
                .sorted(Comparator.comparingLong((Chunk c) -> overlap(q, c)).reversed())
                .limit(k).toList();
    }

    private static long overlap(Set<String> q, Chunk c) {
        Set<String> w = words(c.text());
        return q.stream().filter(w::contains).count();
    }

    public static String prompt(String question, List<Chunk> context) {
        StringBuilder b = new StringBuilder("Answer only from the numbered context. Cite it like [1]. "
                + "If the answer is not there, reply: I don't know.\n\n");
        for (int i = 0; i < context.size(); i++)
            b.append('[').append(i + 1).append("] ").append(context.get(i).text()).append('\n');
        return b.append("\nQuestion: ").append(question).toString();
    }

    /** Valid if it admits ignorance, or cites only sources that exist. */
    public static boolean valid(String answer, int sources) {
        if (answer.contains("I don't know")) return true;
        var m = java.util.regex.Pattern.compile("\\[(\\d{1,3})\\]").matcher(answer);
        boolean cited = false;
        while (m.find()) {
            int i = Integer.parseInt(m.group(1));
            if (i < 1 || i > sources) return false;
            cited = true;
        }
        return cited;
    }
}

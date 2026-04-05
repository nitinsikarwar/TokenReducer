package huffman;

import java.util.*;

/**
 * TokenCounter
 *
 * Estimates token count for a given string.
 * Uses a simple BPE-approximation — splits on whitespace and punctuation,
 * then estimates subword tokens based on character length.
 *
 * Not exact (real tokenizers use trained vocabularies) but accurate enough
 * for compression ratio comparisons.
 */
public class TokenCounter {

    /**
     * Estimates token count for a given input string.
     *
     * Rules (approximating GPT-style BPE tokenization):
     * - Common short words (1-3 chars)     → 1 token
     * - Medium words (4-6 chars)            → 1 token
     * - Long words (7-10 chars)             → 1-2 tokens
     * - Very long words (11+ chars)         → ceil(length / 4) tokens
     * - Numbers                             → 1 token each
     * - Punctuation/symbols                 → 1 token each
     * - Spaces between words                → included in word token
     */
    public static int count(String input) {
        if (input == null || input.isBlank()) return 0;

        // Split into words and punctuation tokens
        String[] parts = input.split("(?<=\\w)(?=\\W)|(?<=\\W)(?=\\w)|\\s+");

        int tokens = 0;
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;

            // Pure whitespace
            if (trimmed.isBlank()) continue;

            int len = trimmed.length();

            if (len <= 6) {
                tokens += 1;
            } else if (len <= 10) {
                tokens += 2;
            } else {
                tokens += (int) Math.ceil(len / 4.0);
            }
        }

        return tokens;
    }

    /**
     * Counts tokens for a list of strings and returns total.
     */
    public static int countAll(List<String> inputs) {
        return inputs.stream().mapToInt(TokenCounter::count).sum();
    }

    /**
     * Prints a detailed breakdown of token counts per word.
     */
    public static void breakdown(String input) {
        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.println("║         TOKEN COUNT BREAKDOWN            ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.printf("  Input: \"%s\"%n", input);
        System.out.println("─".repeat(50));

        String[] parts = input.split("(?<=\\w)(?=\\W)|(?<=\\W)(?=\\w)|\\s+");
        int total = 0;

        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty() || trimmed.isBlank()) continue;

            int len    = trimmed.length();
            int tokens;

            if (len <= 6)       tokens = 1;
            else if (len <= 10) tokens = 2;
            else                tokens = (int) Math.ceil(len / 4.0);

            total += tokens;
            System.out.printf("  %-30s → %d token(s)%n", trimmed, tokens);
        }

        System.out.println("─".repeat(50));
        System.out.printf("  Total estimated tokens: %d%n", total);
    }

    // ── Standalone demo ───────────────────────────────────────────────────
    public static void main(String[] args) {
        // Test with sample function names
        String[] samples = {
            "getUserById",
            "processPayment",
            "validateSession",
            "generateReport",
            "sendNotification",
            "0",       // Huffman code for getUserById
            "10",      // Huffman code for processPayment
            "110",     // Huffman code for validateSession
        };

        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.println("║    TOKEN COUNTER — SAMPLE COMPARISON     ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.printf("%-30s %10s%n", "String", "Tokens");
        System.out.println("─".repeat(42));

        for (String s : samples) {
            System.out.printf("%-30s %10d%n", s, count(s));
        }

        // Full breakdown for one string
        breakdown("getUserById processPayment validateSession");
    }
}

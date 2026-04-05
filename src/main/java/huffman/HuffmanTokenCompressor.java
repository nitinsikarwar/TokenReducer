package huffman;

import java.util.*;

/**
 * HuffmanTokenCompressor
 *
 * Applies Huffman coding to LLM function calls to minimize token consumption.
 * Uses TokenCounter for accurate token estimation.
 * Most frequent calls get shortest codes — maximizes compression.
 */
public class HuffmanTokenCompressor {

    // ── Node ──────────────────────────────────────────────────────────────
    static class Node implements Comparable<Node> {
        String name;
        int    freq;
        Node   left, right;

        Node(String name, int freq) {
            this.name = name;
            this.freq = freq;
        }

        @Override
        public int compareTo(Node other) {
            return Integer.compare(this.freq, other.freq);
        }

        boolean isLeaf() {
            return left == null && right == null;
        }
    }

    // ── State ─────────────────────────────────────────────────────────────
    private final Map<String, Integer> frequency = new LinkedHashMap<>();
    private final Map<String, String>  codes     = new LinkedHashMap<>();
    private final Map<String, String>  reverse   = new LinkedHashMap<>();
    private Node root;

    // ── Record / seed frequencies ─────────────────────────────────────────
    public void recordCall(String functionName) {
        frequency.merge(functionName, 1, Integer::sum);
    }

    public void setFrequency(String functionName, int count) {
        frequency.put(functionName, count);
    }

    // ── Build tree ────────────────────────────────────────────────────────
    public void build() {
        if (frequency.isEmpty()) {
            System.out.println("No functions recorded.");
            return;
        }

        PriorityQueue<Node> queue = new PriorityQueue<>();
        frequency.forEach((name, freq) -> queue.offer(new Node(name, freq)));

        while (queue.size() > 1) {
            Node left   = queue.poll();
            Node right  = queue.poll();
            Node parent = new Node(null, left.freq + right.freq);
            parent.left  = left;
            parent.right = right;
            queue.offer(parent);
        }

        root = queue.poll();
        generateCodes(root, "");
    }

    private void generateCodes(Node node, String code) {
        if (node == null) return;
        if (node.isLeaf()) {
            String c = code.isEmpty() ? "0" : code;
            codes.put(node.name, c);
            reverse.put(c, node.name);
            return;
        }
        generateCodes(node.left,  code + "0");
        generateCodes(node.right, code + "1");
    }

    // ── Encode / decode ───────────────────────────────────────────────────
    public String encode(String functionName) {
        return codes.getOrDefault(functionName, functionName);
    }

    public String decode(String code) {
        return reverse.getOrDefault(code, "UNKNOWN");
    }

    public String encodeSequence(String... functionNames) {
        StringBuilder sb = new StringBuilder();
        for (String fn : functionNames) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(encode(fn));
        }
        return sb.toString();
    }

    // ── Stats using TokenCounter ──────────────────────────────────────────
    public void printStats() {
        System.out.println("\n╔══════════════════════════════════════════════════╗");
        System.out.println("║         HUFFMAN COMPRESSION STATISTICS          ║");
        System.out.println("╚══════════════════════════════════════════════════╝");

        int  totalCalls       = frequency.values().stream().mapToInt(Integer::intValue).sum();
        long totalOrigTokens  = 0;
        long totalCompTokens  = 0;

        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(frequency.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());

        System.out.printf("%-25s %8s %8s %12s %12s%n",
                "Function", "Freq", "Code", "OrigTokens", "CompTokens");
        System.out.println("─".repeat(70));

        for (Map.Entry<String, Integer> entry : sorted) {
            String fn   = entry.getKey();
            int    freq = entry.getValue();
            String code = codes.getOrDefault(fn, "?");

            // TokenCounter gives accurate token estimate for each string
            int origTok = TokenCounter.count(fn);
            int compTok = TokenCounter.count(code);

            totalOrigTokens += (long) origTok * freq;
            totalCompTokens += (long) compTok * freq;

            System.out.printf("%-25s %8d %8s %12d %12d%n",
                    fn, freq, code,
                    (long) origTok * freq,
                    (long) compTok * freq);
        }

        System.out.println("─".repeat(70));
        double ratio  = (1.0 - (double) totalCompTokens / totalOrigTokens) * 100;
        double avgLen = (double) totalCompTokens / totalCalls;

        System.out.printf("%-25s %8d%n",    "Total calls",       totalCalls);
        System.out.printf("%-25s %8d%n",    "Original tokens",   totalOrigTokens);
        System.out.printf("%-25s %8d%n",    "Compressed tokens", totalCompTokens);
        System.out.printf("%-25s %7.1f%%%n","Token reduction",   ratio);
        System.out.printf("%-25s %8.2f%n",  "Avg code tokens",   avgLen);
    }

    // ── Tree visualization ────────────────────────────────────────────────
    public void visualizeTree() {
        System.out.println("\n╔══════════════════════════════════════════════════╗");
        System.out.println("║              HUFFMAN TREE                       ║");
        System.out.println("║   Left = 0   |   Right = 1                     ║");
        System.out.println("╚══════════════════════════════════════════════════╝\n");

        if (root == null) {
            System.out.println("Tree not built. Call build() first.");
            return;
        }
        printTree(root, "", false);
    }

    private void printTree(Node node, String prefix, boolean isLeft) {
        if (node == null) return;
        System.out.print(prefix);
        System.out.print(isLeft ? "├── 0: " : "└── 1: ");
        if (node.isLeaf()) {
            System.out.printf("[%s] freq:%d code:%s tokens:%d→%d%n",
                    node.name, node.freq,
                    codes.getOrDefault(node.name, "?"),
                    TokenCounter.count(node.name),
                    TokenCounter.count(codes.getOrDefault(node.name, "?")));
        } else {
            System.out.printf("(freq:%d)%n", node.freq);
            String childPrefix = prefix + (isLeft ? "│       " : "        ");
            printTree(node.left,  childPrefix, true);
            printTree(node.right, childPrefix, false);
        }
    }

    // ── Encoding visualization ────────────────────────────────────────────
    public void visualizeEncoding(String... functionNames) {
        System.out.println("\n╔══════════════════════════════════════════════════╗");
        System.out.println("║           ENCODING VISUALIZATION                ║");
        System.out.println("╚══════════════════════════════════════════════════╝");

        int totalOrig = 0;
        int totalComp = 0;

        for (String fn : functionNames) {
            String code    = encode(fn);
            int origTokens = TokenCounter.count(fn);
            int compTokens = TokenCounter.count(code);

            totalOrig += origTokens;
            totalComp += compTokens;

            System.out.printf("  %-25s → %-8s (%d tokens → %d token)%n",
                    fn, code, origTokens, compTokens);
        }

        System.out.println("─".repeat(55));
        System.out.printf("  Original tokens  : %d%n", totalOrig);
        System.out.printf("  Compressed tokens: %d%n", totalComp);
        System.out.printf("  Reduction        : %.1f%%%n",
                (1.0 - (double) totalComp / totalOrig) * 100);
    }

    // ── Input string analyzer ─────────────────────────────────────────────
    public void analyzeInputString(String input) {
        System.out.println("\n╔══════════════════════════════════════════════════╗");
        System.out.println("║           INPUT STRING ANALYSIS                 ║");
        System.out.println("╚══════════════════════════════════════════════════╝");

        // Count tokens in original string
        int originalTokens = TokenCounter.count(input);
        System.out.printf("  Input string  : \"%s\"%n", input);
        System.out.printf("  Token count   : %d%n", originalTokens);

        // Extract function names from the string and encode them
        String[] words = input.split("\\s+|,|;");
        int encodedTokens = 0;
        StringBuilder encodedOutput = new StringBuilder();

        System.out.println("\n  Word-by-word encoding:");
        System.out.println("  " + "─".repeat(50));

        for (String word : words) {
            String trimmed = word.trim();
            if (trimmed.isEmpty()) continue;

            String encoded     = encode(trimmed);
            int    wordTokens  = TokenCounter.count(trimmed);
            int    encTokens   = TokenCounter.count(encoded);
            encodedTokens     += encTokens;

            if (encodedOutput.length() > 0) encodedOutput.append(" ");
            encodedOutput.append(encoded);

            System.out.printf("  %-25s → %-8s (%d→%d tokens)%n",
                    trimmed, encoded, wordTokens, encTokens);
        }

        System.out.println("  " + "─".repeat(50));
        System.out.printf("  Encoded output : \"%s\"%n", encodedOutput);
        System.out.printf("  Total tokens   : %d → %d (%.1f%% reduction)%n",
                originalTokens, encodedTokens,
                (1.0 - (double) encodedTokens / originalTokens) * 100);

        // Also show TokenCounter breakdown
        TokenCounter.breakdown(input);
    }

    // ── DEMO ──────────────────────────────────────────────────────────────
    public static void main(String[] args) {

        HuffmanTokenCompressor compressor = new HuffmanTokenCompressor();

        // Seed frequencies
        compressor.setFrequency("getUserById",        1000);
        compressor.setFrequency("processPayment",      800);
        compressor.setFrequency("validateSession",     600);
        compressor.setFrequency("generateReport",      200);
        compressor.setFrequency("sendNotification",    150);
        compressor.setFrequency("updateUserProfile",    80);
        compressor.setFrequency("deleteRecord",         50);
        compressor.setFrequency("exportToCsv",          20);
        compressor.setFrequency("archiveOldRecords",    10);
        compressor.setFrequency("runDiagnostics",        5);

        // Build
        compressor.build();

        // Visualize tree
        compressor.visualizeTree();

        // Stats with TokenCounter
        compressor.printStats();

        // Encoding visualization
        compressor.visualizeEncoding(
                "getUserById",
                "validateSession",
                "processPayment",
                "getUserById",
                "generateReport",
                "sendNotification",
                "getUserById"
        );

        // Analyze a full input string — the key integration with TokenCounter
        compressor.analyzeInputString(
                "getUserById processPayment validateSession generateReport getUserById"
        );
    }
}

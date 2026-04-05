package huffman;
import java.util.*;
import java.util.stream.Collectors;

/**
 * SemanticAliasCompressor
 *
 * Steps:
 * 1. Accept input string
 * 2. Count word frequency
 * 3. Sort by frequency
 * 4. Assign shortest aliases
 * 5. Compress prompt
 * 6. Decompress prompt
 */

public class SemanticAliasCompressor {

    private final Map<String,Integer> frequency = new HashMap<>();
    private final Map<String,String> encodeMap = new HashMap<>();
    private final Map<String,String> decodeMap = new HashMap<>();

    private final String alphabet =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    // -----------------------------------------
    // Step 1: Count frequency
    // -----------------------------------------
    public void countFrequency(String input){

        String[] words = input.split("\\s+|,|;|\\(|\\)|=|:");

        for(String w : words){

            String word = w.trim();

            if(word.isEmpty()) continue;

            frequency.merge(word,1,Integer::sum);
        }
    }

    // -----------------------------------------
    // Step 2: Build dictionary
    // -----------------------------------------
    public void buildAliases(){

        List<Map.Entry<String,Integer>> list =
                new ArrayList<>(frequency.entrySet());

        list.sort((a,b)->b.getValue()-a.getValue());

        int index = 0;

        for(Map.Entry<String,Integer> entry : list){

            String phrase = entry.getKey();

            String alias = generateAlias(index++);

            encodeMap.put(phrase,alias);
            decodeMap.put(alias,phrase);
        }
    }

    // -----------------------------------------
    // Step 3: Alias generator (base-62)
    // -----------------------------------------
    private String generateAlias(int index){

        int base = alphabet.length();

        StringBuilder sb = new StringBuilder();

        do{

            sb.append(alphabet.charAt(index % base));

            index /= base;

        }while(index > 0);

        return sb.toString();
    }

    // -----------------------------------------
    // Step 4: Compress
    // -----------------------------------------
    public String compress(String input){

        String result = input;

        for(Map.Entry<String,String> e : encodeMap.entrySet()){

            result = result.replace(e.getKey(),e.getValue());
        }

        return result;
    }

    // -----------------------------------------
    // Step 5: Decompress
    // -----------------------------------------
    public String decompress(String input){

        String result = input;

        for(Map.Entry<String,String> e : decodeMap.entrySet()){

            result = result.replace(e.getKey(),e.getValue());
        }

        return result;
    }

    // -----------------------------------------
    // Utility: Print Frequency
    // -----------------------------------------
    public void printFrequency(){

        System.out.println("\nFrequency Table");

        frequency.entrySet()
                .stream()
                .sorted((a,b)->b.getValue()-a.getValue())
                .forEach(e ->
                        System.out.println(e.getKey()+" -> "+e.getValue())
                );
    }

    // -----------------------------------------
    // Utility: Print Alias Map
    // -----------------------------------------
    public void printAliases(){

        System.out.println("\nAlias Mapping");

        encodeMap.forEach((k,v)->
                System.out.println(v + " -> " + k)
        );
    }

    // -----------------------------------------
    // Demo
    // -----------------------------------------
    public static void main(String[] args){

        String input =
                "String input =\r\n"
                + "\"systemInstruction You are an AI assistant responsible for processing financial transactions and user account requests. \" +\r\n"
                + "\"systemInstruction Always validateSession before executing any operation. \" +\r\n"
                + "\"systemInstruction Log every transaction using auditLogger. \" +\r\n"
                + "\r\n"
                + "\"getUserById userId=1001 validateSession sessionId=abc123 \" +\r\n"
                + "\"getUserProfile userId=1001 getAccountBalance accountId=ACC9001 currency=USD \" +\r\n"
                + "\"processPayment userId=1001 amount=250 currency=USD paymentMethod=CARD transactionId=TXN001 \" +\r\n"
                + "\"sendNotification userId=1001 messageType=PAYMENT_SUCCESS channel=EMAIL \" +\r\n"
                + "\r\n"
                + "\"getUserById userId=1002 validateSession sessionId=abc124 \" +\r\n"
                + "\"getUserProfile userId=1002 getAccountBalance accountId=ACC9002 currency=USD \" +\r\n"
                + "\"processPayment userId=1002 amount=150 currency=USD paymentMethod=CARD transactionId=TXN002 \" +\r\n"
                + "\"sendNotification userId=1002 messageType=PAYMENT_SUCCESS channel=EMAIL \" +\r\n"
                + "\r\n"
                + "\"getUserById userId=1003 validateSession sessionId=abc125 \" +\r\n"
                + "\"getUserProfile userId=1003 getAccountBalance accountId=ACC9003 currency=USD \" +\r\n"
                + "\"processPayment userId=1003 amount=350 currency=USD paymentMethod=UPI transactionId=TXN003 \" +\r\n"
                + "\"sendNotification userId=1003 messageType=PAYMENT_SUCCESS channel=SMS \" +\r\n"
                + "\r\n"
                + "\"auditLogger eventType=LOGIN userId=1001 timestamp=2026-04-05T10:15:30Z \" +\r\n"
                + "\"auditLogger eventType=PAYMENT userId=1001 transactionId=TXN001 timestamp=2026-04-05T10:16:02Z \" +\r\n"
                + "\"auditLogger eventType=PAYMENT userId=1002 transactionId=TXN002 timestamp=2026-04-05T10:16:50Z \" +\r\n"
                + "\"auditLogger eventType=PAYMENT userId=1003 transactionId=TXN003 timestamp=2026-04-05T10:17:22Z \" +\r\n"
                + "\r\n"
                + "\"generateReport reportType=DAILY_FINANCE_REPORT startDate=2026-04-01 endDate=2026-04-05 currency=USD \" +\r\n"
                + "\"exportToCsv reportType=DAILY_FINANCE_REPORT fileName=daily_finance_report_20260405.csv \" +\r\n"
                + "\"archiveOldRecords archiveType=TRANSACTION_ARCHIVE retentionDays=365 \" +\r\n"
                + "\r\n"
                + "\"systemInstruction After processing all transactions ensure systemIntegrityCheck is executed. \" +\r\n"
                + "\"systemInstruction If any anomalyDetected trigger securityAlert and notifyAdmin. \";";

        SemanticAliasCompressor compressor = new SemanticAliasCompressor();

        // Step 1
        compressor.countFrequency(input);

        // Step 2
        compressor.buildAliases();

        // Debug prints
        compressor.printFrequency();
        compressor.printAliases();

        // Step 3
        String compressed = compressor.compress(input);

        System.out.println("\nOriginal:");
        System.out.println(input);

        System.out.println("\nCompressed:");
        System.out.println(compressed);

        // Step 4
        String decompressed = compressor.decompress(compressed);

        System.out.println("\nDecompressed:");
        System.out.println(decompressed);
    }
}
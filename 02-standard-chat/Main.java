import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Simple terminal chat with a local Ollama model.
 * Run: java Main.java
 */
public class Main {

    private static final String OLLAMA_URL = "http://localhost:11434/api/chat";
    private static final String MODEL = "qwen3:1.7b";
    private static final Duration TIMEOUT = Duration.ofSeconds(240);

    // Matches "content":"...": the text inside the quotes, allowing escaped characters like \"
    private static final Pattern CONTENT = Pattern.compile("\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");

    private static final HttpClient client = HttpClient.newHttpClient();
    private static final List<String> history = new ArrayList<>();   // JSON messages of this session

    public static void main(String[] args) {
        System.out.println("Chat with " + MODEL + ". Type 'exit' to quit.");

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("\nYou: ");
                if (!scanner.hasNextLine()) break;

                String question = scanner.nextLine().trim();
                if (question.equalsIgnoreCase("exit")) break;
                if (question.isEmpty()) continue;

                try {
                    System.out.println("\nAI: " + ask(question));
                } catch (ConnectException e) {
                    System.out.println("\n[Error] Cannot connect to Ollama. Is it running?");
                } catch (Exception e) {
                    System.out.println("\n[Error] " + e.getMessage());
                }
            }
        }
        System.out.println("Goodbye!");
    }

    /** Sends the conversation plus the new question to Ollama and returns the answer. */
    private static String ask(String question) throws Exception {
        List<String> messages = new ArrayList<>(history);
        messages.add(toMessage("user", question));

        String body = String.format(
                "{\"model\":\"%s\",\"stream\":false,\"think\":false,\"messages\":[%s]}",
                MODEL, String.join(",", messages));

        HttpRequest request = HttpRequest.newBuilder(URI.create(OLLAMA_URL))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Ollama returned " + response.statusCode() + ": " + response.body());
        }

        String answer = extractContent(response.body());

        // Save both sides only after a successful answer
        history.add(toMessage("user", question));
        history.add(toMessage("assistant", answer));
        return answer;
    }

    /** Builds one chat message as JSON: {"role":"...","content":"..."} */
    private static String toMessage(String role, String content) {
        return "{\"role\":\"" + role + "\",\"content\":\"" + escape(content) + "\"}";
    }

    /** Reads the answer text from Ollama's JSON response. */
    private static String extractContent(String json) {
        Matcher matcher = CONTENT.matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("Unexpected response: " + json);
        }
        String answer = unescape(matcher.group(1));
        return answer.replaceAll("(?s)<think>.*?</think>", "").trim();   // remove Qwen3 reasoning, if any
    }

    /** Java text -> JSON string content. */
    private static String escape(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }

    /** JSON string content -> Java text (handles \n, \", \\, < and similar). */
    private static String unescape(String text) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '\\') {
                result.append(c);
                continue;
            }
            char next = text.charAt(++i);
            switch (next) {
                case 'n' -> result.append('\n');
                case 'r' -> result.append('\r');
                case 't' -> result.append('\t');
                case 'u' -> {
                    result.append((char) Integer.parseInt(text.substring(i + 1, i + 5), 16));
                    i += 4;
                }
                default -> result.append(next);   // \" \\ \/
            }
        }
        return result.toString();
    }
}

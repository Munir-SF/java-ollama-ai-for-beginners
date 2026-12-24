import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.time.Duration;

/**
 * Offline Java AI Assistant - a terminal chat with a local Ollama model.
 *
 * - Rules (system instructions) come from rules/system-rules.txt
 * - Knowledge comes from TXT and PDF files in knowledge/
 * - Talks only to http://localhost:11434 (no internet, no external libraries)
 *
 * Run from the project folder:   java Main.java [modelName]
 */
public class Main {

    // ---------- Configuration ----------
    static final String OLLAMA_URL = "http://localhost:11434";
    static final String DEFAULT_MODEL = "qwen3:1.7b";
    static final int MAX_KNOWLEDGE_CHARS = 12_000;  // ~3,000 tokens: keeps the prompt small enough for a small model
    static final int MAX_HISTORY_MESSAGES = 10;     // keep the last 5 question/answer pairs
    static final int CONTEXT_TOKENS = 8192;         // context window we ask Ollama to use
    static final Duration CHAT_TIMEOUT = Duration.ofSeconds(240);

    static final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    static final List<String> warnings = new ArrayList<>();
    static boolean pdftotextMissing = false;

    public static void main(String[] args) throws IOException {
        // Model: command-line argument > OLLAMA_MODEL environment variable > default
        String model = args.length > 0 ? args[0]
                : System.getenv().getOrDefault("OLLAMA_MODEL", DEFAULT_MODEL);

        // 1 + 2. Is Ollama running, and is the model installed?
        String tagsJson = getInstalledModels();
        boolean connected = tagsJson != null;
        boolean modelFound = connected && hasModel(tagsJson, model);

        // 3 + 4. Load rules and knowledge from local files
        String rules = loadRules();
        boolean rulesLoaded = rules != null;
        if (!rulesLoaded) rules = "You are a helpful assistant. If you do not know something, say so.";

        List<String> loadedFiles = new ArrayList<>();
        String knowledge = loadKnowledge(loadedFiles);

        printBanner(model, connected, loadedFiles.size(), rulesLoaded);

        if (!connected) {
            System.out.println("ERROR: Cannot reach Ollama at " + OLLAMA_URL);
            System.out.println("Start it with 'ollama serve' (or open the Ollama app) and try again.");
            return;
        }
        if (!modelFound) {
            System.out.println("ERROR: Model '" + model + "' is not installed.");
            System.out.println("Installed models: " + modelNames(tagsJson));
            System.out.println("Run with one of them, e.g.:  java Main.java qwen3:0.6b");
            return;
        }

        // 5. Build the system prompt once (rules + knowledge)
        String systemPrompt = buildSystemPrompt(rules, knowledge);

        // 8 + 10. Chat loop with in-memory history: each entry is {role, content}
        List<String[]> history = new ArrayList<>();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

        while (true) {
            System.out.print("\nYou: ");
            String line = in.readLine();
            if (line == null || line.trim().equalsIgnoreCase("exit")) break;
            if (line.isBlank()) continue;

            history.add(new String[]{"user", line.trim()});
            System.out.println();

            try {
                // 6 + 7. Send to Ollama (spinner runs while we wait) and print the answer
                Thread spinner = startSpinner();
                String answer;
                try {
                    answer = chat(model, systemPrompt, history);
                } finally {
                    stopSpinner(spinner);
                }
                System.out.println("AI: " + answer);
                history.add(new String[]{"assistant", answer});
                // Drop the oldest messages so the prompt doesn't grow forever
                while (history.size() > MAX_HISTORY_MESSAGES) history.remove(0);
            } catch (HttpTimeoutException e) {
                System.out.println("[Error] Request timed out after " + CHAT_TIMEOUT.toSeconds()
                        + "s. Try a shorter question or a smaller model.");
                history.remove(history.size() - 1);   // forget the failed question
            } catch (ConnectException e) {
                System.out.println("[Error] Lost connection to Ollama. Is it still running?");
                history.remove(history.size() - 1);
            } catch (IOException | InterruptedException e) {
                System.out.println("[Error] " + e.getMessage());
                history.remove(history.size() - 1);
            }
        }
        System.out.println("\nGoodbye!");
    }

    // ---------- Ollama checks ----------

    /** GET /api/tags - returns the JSON list of installed models, or null if Ollama is not reachable. */
    static String getInstalledModels() {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(OLLAMA_URL + "/api/tags"))
                    .timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            return res.statusCode() == 200 ? res.body() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Pulls every "name":"..." value out of the /api/tags JSON. */
    static List<String> modelNames(String tagsJson) {
        List<String> names = new ArrayList<>();
        Matcher m = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"").matcher(tagsJson);
        while (m.find()) names.add(m.group(1));
        return names;
    }

    static boolean hasModel(String tagsJson, String model) {
        String fullName = model.contains(":") ? model : model + ":latest";  // "qwen2.5" means "qwen2.5:latest"
        return modelNames(tagsJson).contains(fullName);
    }

    // ---------- Local files ----------

    /** Reads rules/system-rules.txt, or returns null if it is missing or empty. */
    static String loadRules() {
        Path file = Path.of("rules", "system-rules.txt");
        try {
            String text = Files.readString(file).strip();
            if (text.isEmpty()) {
                warnings.add("rules/system-rules.txt is empty - using default rules.");
                return null;
            }
            return text;
        } catch (IOException e) {
            warnings.add("rules/system-rules.txt not found - using default rules.");
            return null;
        }
    }

    /** Reads all .txt and .pdf files in knowledge/ into one string (capped at MAX_KNOWLEDGE_CHARS). */
    static String loadKnowledge(List<String> loadedFiles) {
        Path dir = Path.of("knowledge");
        if (!Files.isDirectory(dir)) {
            warnings.add("Folder 'knowledge' not found - continuing without knowledge.");
            return "";
        }

        StringBuilder sb = new StringBuilder();
        List<Path> files;
        try (var stream = Files.list(dir)) {
            files = stream.sorted().toList();
        } catch (IOException e) {
            warnings.add("Cannot read folder 'knowledge': " + e.getMessage());
            return "";
        }

        for (Path file : files) {
            String name = file.getFileName().toString();
            String lower = name.toLowerCase();
            String text;
            if (lower.endsWith(".txt")) {
                try {
                    text = Files.readString(file);
                } catch (IOException e) {
                    warnings.add("Cannot read " + name + " (is it UTF-8 text?) - skipped.");
                    continue;
                }
            } else if (lower.endsWith(".pdf")) {
                text = readPdf(file);
                if (text == null) continue;   // readPdf already added a warning
            } else {
                continue;                      // ignore other file types
            }

            if (text.isBlank()) {
                warnings.add(name + " contains no readable text (scanned PDF?) - skipped.");
                continue;
            }
            sb.append("--- FILE: ").append(name).append(" ---\n").append(text.strip()).append("\n\n");
            loadedFiles.add(name);
        }

        if (loadedFiles.isEmpty()) warnings.add("No readable knowledge files found in 'knowledge'.");

        // Context limit: small models have small context windows, so cap the total size
        if (sb.length() > MAX_KNOWLEDGE_CHARS) {
            warnings.add("Knowledge is " + sb.length() + " characters; only the first "
                    + MAX_KNOWLEDGE_CHARS + " are sent to the model.");
            sb.setLength(MAX_KNOWLEDGE_CHARS);
            sb.append("\n[...knowledge truncated...]\n");
        }
        return sb.toString();
    }

    /** Extracts PDF text with the locally installed 'pdftotext' tool. Returns null on failure. */
    static String readPdf(Path pdf) {
        if (pdftotextMissing) return null;
        try {
            Process p = new ProcessBuilder("pdftotext", "-layout", "-enc", "UTF-8", pdf.toString(), "-")
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            String text = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (p.waitFor() != 0) {
                warnings.add("pdftotext could not read " + pdf.getFileName() + " - skipped.");
                return null;
            }
            return text;
        } catch (IOException e) {
            // Thrown when the pdftotext program does not exist on this machine
            pdftotextMissing = true;
            warnings.add("'pdftotext' not found - PDF files skipped. Convert them to .txt to use them.");
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    // ---------- Prompt and chat ----------

    static String buildSystemPrompt(String rules, String knowledge) {
        if (knowledge.isBlank()) {
            return rules + "\n\nNo knowledge documents were loaded.";
        }
        return rules
                + "\n\n=== COMPANY KNOWLEDGE (use this to answer) ===\n"
                + knowledge
                + "=== END OF KNOWLEDGE ===";
    }

    /** POST /api/chat with the system prompt + conversation history; returns the assistant's reply. */
    static String chat(String model, String systemPrompt, List<String[]> history)
            throws IOException, InterruptedException {
        StringBuilder messages = new StringBuilder(message("system", systemPrompt));
        for (String[] m : history) messages.append(",").append(message(m[0], m[1]));

        String body = "{\"model\":" + json(model)
                + ",\"stream\":false"
                + ",\"think\":false"                       // Qwen3: skip the slow hidden "thinking" step
                + ",\"options\":{\"num_ctx\":" + CONTEXT_TOKENS + ",\"temperature\":0.2}"
                + ",\"messages\":[" + messages + "]}";

        HttpRequest req = HttpRequest.newBuilder(URI.create(OLLAMA_URL + "/api/chat"))
                .timeout(CHAT_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (res.statusCode() != 200) {
            throw new IOException("Ollama returned HTTP " + res.statusCode() + ": " + res.body());
        }
        String content = extractContent(res.body());
        if (content == null) throw new IOException("Unexpected response from Ollama: " + res.body());
        // Some Ollama versions still return Qwen3's reasoning as <think>...</think>; remove it
        return content.replaceAll("(?s)<think>.*?</think>", "").strip();
    }

    // ---------- Progress indicator ----------

    /** Starts a background thread that shows "Thinking | 3s" until stopSpinner() is called. */
    static Thread startSpinner() {
        Thread spinner = new Thread(() -> {
            String frames = "|/-\\";
            long start = System.currentTimeMillis();
            int i = 0;
            try {
                while (true) {
                    long seconds = (System.currentTimeMillis() - start) / 1000;
                    System.out.print("\rThinking " + frames.charAt(i++ % frames.length()) + " " + seconds + "s ");
                    System.out.flush();
                    Thread.sleep(200);
                }
            } catch (InterruptedException e) {
                System.out.print("\r                         \r");   // clear the spinner line
                System.out.flush();
            }
        });
        spinner.setDaemon(true);   // never keeps the program alive on exit
        spinner.start();
        return spinner;
    }

    /** Stops the spinner and waits until its line is cleared. */
    static void stopSpinner(Thread spinner) throws InterruptedException {
        spinner.interrupt();
        spinner.join();
    }

    // ---------- Minimal JSON helpers (no library needed) ----------

    static String message(String role, String content) {
        return "{\"role\":" + json(role) + ",\"content\":" + json(content) + "}";
    }

    /** Turns a Java string into a JSON string literal, escaping special characters. */
    static String json(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }

    /** Finds "message":{..."content":"..."} in Ollama's reply and decodes the string value. */
    static String extractContent(String json) {
        int msg = json.indexOf("\"message\"");
        if (msg < 0) return null;
        Matcher m = Pattern.compile("\"content\"\\s*:\\s*\"").matcher(json);
        if (!m.find(msg)) return null;

        StringBuilder out = new StringBuilder();
        int i = m.end();
        while (i < json.length()) {
            char c = json.charAt(i++);
            if (c == '"') return out.toString();          // end of the string
            if (c != '\\') { out.append(c); continue; }
            char e = json.charAt(i++);                     // escaped character
            switch (e) {
                case 'n' -> out.append('\n');
                case 't' -> out.append('\t');
                case 'r' -> out.append('\r');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'u' -> { out.append((char) Integer.parseInt(json.substring(i, i + 4), 16)); i += 4; }
                default -> out.append(e);                  // \" \\ \/
            }
        }
        return null;
    }

    // ---------- Output ----------

    static void printBanner(String model, boolean connected, int knowledgeCount, boolean rulesLoaded) {
        System.out.println("=====================================");
        System.out.println("       OFFLINE JAVA AI ASSISTANT");
        System.out.println("=====================================");
        System.out.println();
        System.out.println("Model: " + model);
        System.out.println("Ollama: " + (connected ? "Connected" : "Not reachable"));
        System.out.println();
        System.out.println("Knowledge files loaded: " + knowledgeCount);
        System.out.println("Rules loaded: " + (rulesLoaded ? "Yes" : "No (using default)"));
        for (String w : warnings) System.out.println("WARNING: " + w);
        System.out.println();
        if (connected) {
            System.out.println("Type your question or command.");
            System.out.println("Type 'exit' to quit.");
            System.out.println("-------------------------------------");
        }
    }
}

import java.net.URI;
import java.net.http.*;
import java.util.Scanner;

public class Main {

    static final String URL = "http://localhost:11434/api/chat";
    static final String MODEL = "qwen3:1.7b";

    static HttpClient http = HttpClient.newHttpClient();
    static String history = "";   // all messages so far, as JSON

    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        System.out.println("Welcome! Type 'exit' to quit.");

        while (true) {
            System.out.print("\nAsk AI: ");
            String question = in.nextLine();
            if (question.equals("exit")) break;

            try {
                System.out.println("Response: " + ask(question));
            } catch (Exception e) {
                System.out.println("Error: " + e);
            }
        }
    }

    // 1. Add question -> 2. send -> 3. read answer -> 4. save answer
    static String ask(String question) throws Exception {
        addMessage("user", escape(question));

        String body = "{\"model\":\"" + MODEL + "\",\"stream\":false,\"think\":false,"
                + "\"messages\":[" + history + "]}";
        HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        String reply = http.send(request, HttpResponse.BodyHandlers.ofString()).body();

        String answer = reply.split("\"content\":\"")[1].split("\"},")[0];  // still JSON-escaped
        addMessage("assistant", answer);
        return unescape(answer);
    }

    static void addMessage(String role, String content) {
        if (!history.isEmpty()) history += ",";
        history += "{\"role\":\"" + role + "\",\"content\":\"" + content + "\"}";
    }

    static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    static String unescape(String text) {
        return text.replace("\\n", "\n").replace("\\t", "\t").replace("\\\"", "\"")
                   .replace("\\u003c", "<").replace("\\u003e", ">").replace("\\u0026", "&");
    }
}

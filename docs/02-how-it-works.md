# How the Java Code Talks to the AI

All three versions follow the same idea: **send the conversation as JSON over HTTP, and read the answer from the JSON reply.**

## The big picture

```text
┌──────────────┐   POST /api/chat (JSON)    ┌──────────────────┐
│  Main.java   │ ─────────────────────────► │  Ollama          │
│  (your app)  │                            │  localhost:11434 │
│              │ ◄───────────────────────── │  runs Qwen3 1.7B │
└──────────────┘     answer (JSON)          └──────────────────┘
```

Ollama runs a small web server on your own computer, at port `11434`. Java calls it like any other REST API, using the built-in `java.net.http.HttpClient`, so no libraries are needed.

---

## 1. The request

Each time you ask something, Java sends this:

```json
{
  "model": "qwen3:1.7b",
  "stream": false,
  "think": false,
  "messages": [
    { "role": "system",    "content": "You are a helpful assistant." },
    { "role": "user",      "content": "What is Java?" },
    { "role": "assistant", "content": "Java is a programming language..." },
    { "role": "user",      "content": "Who created it?" }
  ]
}
```

| Field | Meaning |
|---|---|
| `model` | Which installed model to use |
| `stream: false` | Send the whole answer at once (simpler to read) |
| `think: false` | Skip Qwen3's slow reasoning step |
| `messages` | The whole conversation so far |

There are three roles:
- `system`: instructions about how the AI should behave
- `user`: your questions
- `assistant`: the AI's earlier answers

## 2. The reply

```json
{
  "model": "qwen3:1.7b",
  "message": { "role": "assistant", "content": "Java was created by James Gosling at Sun Microsystems." },
  "done": true
}
```

Java reads `message.content` and prints it.

## 3. Memory: the model remembers nothing

The model has no memory between requests. "Who created it?" only makes sense because **Java sends all the earlier messages again** each time. The conversation lives in a Java list (or string), and it disappears when the program exits.

---

## The Java code, step by step (`01-mini-chat`)

```java
static String ask(String question) throws Exception {
    // 1. Add the question to the history
    addMessage("user", escape(question));

    // 2. Build the JSON body and send it
    String body = "{\"model\":\"" + MODEL + "\",\"stream\":false,\"think\":false,"
            + "\"messages\":[" + history + "]}";
    HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
    String reply = http.send(request, HttpResponse.BodyHandlers.ofString()).body();

    // 3. Cut the answer text out of the JSON reply
    String answer = reply.split("\"content\":\"")[1].split("\"},")[0];

    // 4. Save the answer so the next question has context
    addMessage("assistant", answer);
    return unescape(answer);
}
```

### Why escape and unescape?

JSON text is wrapped in quotes, so special characters must be written with a backslash:

| Character | Written in JSON as |
|---|---|
| `"` | `\"` |
| `\` | `\\` |
| new line | `\n` |
| `<` `>` `&` | `\u003c` `\u003e` `\u0026` (Ollama does this) |

- `escape()` converts your question into JSON-safe text.
- `unescape()` converts the answer back into readable text.

### Why no JSON library?

To keep the project **zero-dependency**: one file, `java Main.java`, done. In a real application you'd use **Jackson** or **Gson** instead of `split()`. Version 02 shows a safer middle ground with a regular expression.

---

## How the knowledge assistant adds your documents (`03`)

Version 03 puts your files **into the system message**:

```text
<contents of rules/system-rules.txt>

=== COMPANY KNOWLEDGE (use this to answer) ===
--- FILE: reference.txt ---
...the text of the document...
=== END OF KNOWLEDGE ===
```

The model reads the documents with every question and answers from them. That's the simplest form of "giving an AI your data". It's like handing someone a sheet of paper before asking a question.

**Limit:** small models can only read a limited amount of text at once (their *context window*). The assistant caps the documents at 12,000 characters and asks Ollama for an 8,192-token window. For hundreds of pages, you'd need a technique called **RAG**, which searches for the relevant parts first. That's beyond this beginner project.

---

Next: [Troubleshooting](03-troubleshooting.md)

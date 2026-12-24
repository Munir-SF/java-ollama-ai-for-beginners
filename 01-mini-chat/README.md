# Lesson 1: Mini Chat ("make it work")

**Goal:** chat with a local AI model from Java in about 60 lines.

```text
Welcome! Type 'exit' to quit.

Ask AI: What is Java?
Response: Java is an object-oriented programming language used to build
desktop, web, mobile and enterprise applications.

Ask AI: Who created it?
Response: Java was created by James Gosling at Sun Microsystems in 1995.
```

---

## What you'll learn

- How to call a REST API with Java's built-in `HttpClient`
- How a chat request to Ollama looks in JSON
- Why the AI "remembers" the conversation (it doesn't: your program does)
- Why special characters must be escaped in JSON

## What's new

Everything. This is the starting point: the smallest program that works.

---

## Steps

**Before you start:** complete the [one-time setup](../README.md#one-time-setup) (Java, Ollama, `qwen3:1.7b`).

**Step 1: Open a terminal in this folder**

```bash
cd 01-mini-chat
```

In VS Code: right-click the `01-mini-chat` folder and choose **Open in Integrated Terminal**.

**Step 2: Compile**

```bash
javac Main.java
```

No output means success, and `Main.class` appears in the folder.

**Step 3: Run**

```bash
java Main
```

You should see `Welcome! Type 'exit' to quit.`

**Step 4: Test it**

| # | Type | You should see |
|---|---|---|
| 1 | `What is Java?` | A short answer about Java |
| 2 | `Who created it?` | An answer about Java's creator. This proves the history works, because "it" only makes sense with the previous question |
| 3 | `exit` | The program ends |
| 4 | Close Ollama, run again and ask anything | `Error: java.net.ConnectException`. The program reports the problem instead of crashing |

---

## Code walkthrough

The program has 5 parts. Open `Main.java` and find each one.

| Part | What it does |
|---|---|
| `URL`, `MODEL` | Settings: where Ollama is, and which model to use |
| `main()` | The loop: read a question, call `ask()`, print the answer, stop on `exit` |
| `ask()` | The four steps: **add** the question to the history, **send** it to Ollama, **read** the answer from the JSON, **save** the answer |
| `addMessage()` | Adds one `{"role":"...","content":"..."}` message to the history, with a comma between messages |
| `escape()` / `unescape()` | Make text safe for JSON (`"` becomes `\"`) and turn the reply back into readable text (`\n` becomes a new line) |

The key idea: the `history` string holds the whole conversation as JSON, and **all of it** is sent with every question. That's how follow-up questions work.

---

## Limits of this version

These are the problems that Lesson 2 fixes:

- **Fragile JSON reading:** `split("\"},")` cuts the answer short if the AI replies with text that contains `"},` (for example, JSON code).
- **No timeout:** if the model hangs, the program waits forever.
- **Unclear errors:** you see `java.net.ConnectException` instead of "Ollama isn't running".
- **A failed question stays in the history,** even though it never got an answer.
- **Everything is `static` and packed together:** fine for 60 lines, hard to grow.

---

## Try it yourself

1. **Change the model:** set `MODEL` to `qwen3:0.6b` (run `ollama pull qwen3:0.6b` first). Is it faster? Are the answers worse?
2. **Give it a personality:** before the `while` loop, add
   `addMessage("system", "You are a friendly teacher. Answer in 2 sentences.");`
   Run it again and compare the answers.
3. **Time each answer:** store `System.currentTimeMillis()` before `ask()` and print how many seconds it took.
4. **Print the JSON:** add `System.out.println(body);` inside `ask()` to see exactly what's sent. Watch it grow with every question.

---

**Next: [Lesson 2: Standard Chat →](../02-standard-chat/)**

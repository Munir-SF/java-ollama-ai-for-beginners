# Lesson 2: Standard Chat ("make it right")

**Goal:** the same chat as Lesson 1, written the way a professional developer would write it.

```text
Chat with qwen3:1.7b. Type 'exit' to quit.

You: What is Java?

AI: Java is an object-oriented programming language used to build
desktop, web, mobile and enterprise applications.

You: exit
Goodbye!
```

---

## What you'll learn

- How to organize code into small methods with one job each
- How to read JSON safely with a regular expression
- How to handle errors so the user sees a clear message
- Why "it works" isn't the same as "it's correct"

## What's new compared with Lesson 1

| Lesson 1 | Lesson 2 | Why it matters |
|---|---|---|
| Settings mixed into the code | `private static final` constants at the top | One place to change settings |
| `split("\"},")` to find the answer | A regex that understands escaped quotes | Answers that contain JSON or quotes are no longer cut short |
| `unescape()` handles a few cases | `unescape()` handles every JSON escape (`\n`, `\t`, `\"`, `\\`, `\uXXXX`) | No strange characters in answers |
| `Error: java.net.ConnectException` | `Cannot connect to Ollama. Is it running?` | Users understand what went wrong |
| No HTTP status check | Checks for status `200` and shows Ollama's error otherwise | You see "model not found" instead of a crash |
| Waits forever | 240-second timeout | The program never hangs |
| A failed question stays in the history | Saved only after a successful answer | The conversation stays clean |
| `Scanner` never closed | `try-with-resources` closes it | Good resource habits |
| Empty input is sent to the AI | Empty lines are skipped | No wasted requests |
| `<think>` text could appear | Any `<think>...</think>` block is removed | Clean answers from Qwen3 |

The behaviour is the same as Lesson 1. The difference is quality.

---

## Steps

**Step 1: Open a terminal in this folder**

```bash
cd 02-standard-chat
```

**Step 2: Compile**

```bash
javac Main.java
```

**Step 3: Run**

```bash
java Main
```

You should see `Chat with qwen3:1.7b. Type 'exit' to quit.`

**Step 4: Test it**

| # | Type | You should see |
|---|---|---|
| 1 | `What is Java?` | A short answer about Java |
| 2 | `What did I just ask you?` | It recalls your question about Java (the history works) |
| 3 | Press Enter on an empty line | Nothing is sent; it asks again |
| 4 | `Show a JSON example with a name and age` | A complete JSON example. Lesson 1 might cut this short |
| 5 | `exit` | `Goodbye!` |
| 6 | Close Ollama, run again and ask anything | `[Error] Cannot connect to Ollama. Is it running?` |
| 7 | Change `MODEL` to `qwen3:99b`, compile and run, then ask anything | `[Error] Ollama returned 404: ...not found` |

---

## Code walkthrough

| Part | What it does |
|---|---|
| Constants | `OLLAMA_URL`, `MODEL`, `TIMEOUT`, and the `CONTENT` regex pattern |
| `main()` | The loop, with `try/catch` for friendly errors and `try-with-resources` for the `Scanner` |
| `ask()` | Builds the request with `String.format`, sends it, checks the status code, saves the history only on success |
| `toMessage()` | Builds one JSON message |
| `extractContent()` | Uses the regex to find `"content":"..."` correctly, even with `\"` inside |
| `escape()` / `unescape()` | Full JSON escaping in both directions |

**The regex explained:**

```text
"content"\s*:\s*"((?:\\.|[^"\\])*)"
```

It reads as: find `"content"`, then optional spaces, a colon, optional spaces and a quote. Then capture any mix of *escaped characters* (`\.`) or *normal characters* (`[^"\\]`), until the closing quote. Because `\"` counts as an escaped character, a quote inside the answer doesn't end the match early.

---

## Limits of this version

These are the problems that Lesson 3 solves:

- **It only knows what the model learned in training.** It can't answer questions about *your* company or documents.
- **Its instructions are hard-coded** in the code.
- **It doesn't check at startup** whether Ollama is running or the model is installed.
- **The history grows forever,** so a very long chat eventually exceeds the model's memory (its context window).
- **It looks frozen** while the model thinks.

---

## Try it yourself

1. **Model from the command line:** change `MODEL` so that `java Main qwen3:0.6b` works. Hint: use `args[0]` in `main()` and pass the model to `ask()`.
2. **Add a `/clear` command** that empties the history and prints `Conversation cleared.`
3. **Limit the history:** keep only the last 10 messages (remove the oldest when there are more).
4. **Count words:** print how many words each answer has.

---

**Previous: [← Lesson 1](../01-mini-chat/)** · **Next: [Lesson 3: Knowledge Assistant →](../03-knowledge-assistant/)**

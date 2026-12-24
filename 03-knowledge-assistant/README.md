# Lesson 3: Knowledge Assistant ("make it useful")

**Goal:** an assistant that answers questions from **your own documents**, following **rules you write in a text file**, all offline.

```text
=====================================
       OFFLINE JAVA AI ASSISTANT
=====================================

Model: qwen3:1.7b
Ollama: Connected

Knowledge files loaded: 1
Rules loaded: Yes

Type your question or command.
Type 'exit' to quit.
-------------------------------------

You: How many days of annual leave do I get?

AI: Full-time employees receive 20 working days of paid annual leave per year.
Leave must be requested at least 10 working days in advance through the HR portal.

You: What is the policy on company cars?

AI: That information is not available in the company knowledge.
```

(Model answers will vary.)

---

## What you'll learn

- How to give an AI **instructions** (the rules) and **your own data** (the knowledge)
- What a **context window** is, and why small models need limits
- How to check that a service is available before using it
- How to read files, and how to run another program (`pdftotext`) from Java
- How to use a **background thread** for a progress spinner

## What's new compared with Lesson 2

| Feature | What it does |
|---|---|
| **Rules file** | `rules/system-rules.txt` becomes the AI's instructions. Change the behaviour without touching code. |
| **Knowledge folder** | Every `.txt` file in `knowledge/` is read and sent to the AI. PDFs too, if the `pdftotext` tool is installed. |
| **Startup checks** | Calls `/api/tags` to confirm Ollama is running and the model is installed. If not, lists the models you do have. |
| **Status banner** | Shows the model, the connection, how many files were loaded and whether the rules loaded, plus any warnings. |
| **Context limits** | Documents are capped at 12,000 characters, the history at the last 10 messages, and Ollama is asked for an 8,192-token window. |
| **Configurable model** | `java Main qwen3:0.6b`, or the `OLLAMA_MODEL` environment variable. |
| **Progress spinner** | Shows `Thinking / 7s` while waiting, on a background thread. |
| **More error handling** | Timeouts, a lost connection, a missing rules file, an empty knowledge folder, unreadable PDFs. |

### Rules vs knowledge

| | Rules | Knowledge |
|---|---|---|
| What | *How* to answer | *What* to answer from |
| Example | "Do not invent information." | "Employees get 20 days of leave." |
| File | `rules/system-rules.txt` | `knowledge/*.txt`, `*.pdf` |

Both are put into the **system message** at the start of every request:

```text
<rules>

=== COMPANY KNOWLEDGE (use this to answer) ===
--- FILE: reference.txt ---
...document text...
=== END OF KNOWLEDGE ===
```

---

## Folder layout

```text
03-knowledge-assistant/
├── Main.java
├── knowledge/
│   └── reference.txt       # sample HR policy (fictional company)
└── rules/
    └── system-rules.txt    # how the assistant should behave
```

---

## Steps

**Step 1: Open a terminal in this folder.** This step is important: the program looks for `knowledge/` and `rules/` here.

```bash
cd 03-knowledge-assistant
```

**Step 2: Compile**

```bash
javac Main.java
```

**Step 3: Run**

```bash
java Main                   # default model: qwen3:1.7b
java Main qwen3:0.6b        # or any model from `ollama list`
```

**Step 4: Test it**

| # | Do this | You should see |
|---|---|---|
| 1 | Start it | `Ollama: Connected`, `Knowledge files loaded: 1`, `Rules loaded: Yes` |
| 2 | `How many days of annual leave do I get?` | `Thinking / 3s` while waiting, then **20 working days** |
| 3 | `And how far in advance must I request it?` | **10 working days**, which shows follow-up questions work |
| 4 | `What bonus do I get with a rating of 3?` | **Half a month's salary** |
| 5 | `What is the policy on company cars?` | It says the information isn't available. The "do not invent" rule works |
| 6 | `exit` | `Goodbye!` |
| 7 | Run `java Main qwen3:99b` | `Model 'qwen3:99b' is not installed`, plus your installed models |
| 8 | Rename `rules` to `rules_off`, then run | `Rules loaded: No (using default)` and a warning, but it still runs. Rename it back afterwards |
| 9 | Rename `knowledge` to `knowledge_off`, then run | `Knowledge files loaded: 0` and a warning. Ask about leave: it should say it doesn't know. Rename it back afterwards |

A 1.7B model sometimes misses questions that need several facts combined, such as "Can I be promoted after 2 years with ratings 4 and 5?". That's a good example of why bigger models, or a person reviewing the answers, matter in real systems.

---

## Code walkthrough

The code is grouped into sections. Look for the `// ----------` comments.

| Section | Methods | What they do |
|---|---|---|
| Configuration | constants | Model, limits, timeout |
| `main()` | | Checks, loads files, prints the banner, then the chat loop |
| Ollama checks | `getInstalledModels()`, `modelNames()`, `hasModel()` | `GET /api/tags`, and whether the model is in the list |
| Local files | `loadRules()`, `loadKnowledge()`, `readPdf()` | Read the rules and the documents; run `pdftotext` for PDFs |
| Prompt and chat | `buildSystemPrompt()`, `chat()` | Combine the rules and knowledge; send `POST /api/chat` |
| JSON helpers | `message()`, `json()`, `extractContent()` | Build and read JSON by hand |
| Progress indicator | `startSpinner()`, `stopSpinner()` | A background thread prints `\r` plus the next frame, 5 times a second |
| Output | `printBanner()` | The startup screen |

---

## Use your own documents

1. Delete or replace `knowledge/reference.txt`.
2. Add your own `.txt` files, or `.pdf` files if `pdftotext` is installed.
3. Edit `rules/system-rules.txt`, for example:
   ```text
   You are the IT helpdesk assistant for our team.
   Answer only from the supplied documents.
   If the answer is not in the documents, say "I don't know - please contact IT."
   ```
4. Run it again.

## Settings

These constants are at the top of `Main.java`:

| Constant | Default | Meaning |
|---|---|---|
| `DEFAULT_MODEL` | `qwen3:1.7b` | Model to use |
| `MAX_KNOWLEDGE_CHARS` | `12000` | Maximum document text sent to the model |
| `MAX_HISTORY_MESSAGES` | `10` | How many recent messages to remember |
| `CONTEXT_TOKENS` | `8192` | Context window requested from Ollama |
| `CHAT_TIMEOUT` | `240s` | How long to wait for an answer |

---

## Limits of this version

- **All the documents are sent with every question.** That's fine for a few pages; for hundreds of pages, you'd search for the relevant parts first (a technique called RAG).
- **It answers only when the whole reply is ready.** Streaming (`"stream": true`) would show words as they're generated.
- **Terminal only.** A web page or a REST API would let other people use it.

---

## Try it yourself

1. **Your own topic:** replace the sample document with a manual or FAQ you know well, then test whether the answers are correct.
2. **Change the personality:** edit the rules to make the assistant answer in a short bullet list, or always end with the HR contact email.
3. **Add a `reload` command** that reads the knowledge folder again without restarting.
4. **Show the sources:** change the rules to "Always name the FILE your answer came from." Does the small model follow it?
5. **Advanced:** add streaming, so words appear as the model generates them.

---

**Previous: [← Lesson 2](../02-standard-chat/)** · **Back to the [main README](../README.md)**

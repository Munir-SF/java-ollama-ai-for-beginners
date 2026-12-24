# AI for Beginners: Local AI Chat in Plain Java

Run your own AI assistant on an ordinary **8 GB RAM laptop**, fully offline, using **Java**, **[Ollama](https://ollama.com)** and the lightweight **Qwen3 1.7B** model.

It has no frameworks, no Maven and no API keys, and it costs nothing to run. Each lesson is one `Main.java` file that uses Java's built-in `HttpClient`.

```text
Welcome! Type 'exit' to quit.

Ask AI: Explain what an API is in one sentence.
Response: An API is a set of rules that lets one program ask another program for data or actions.
```
## Screenshots

| Lesson 1: Mini Chat | Lesson 2: Standard Chat | Lesson 3: Knowledge Assistant |
|---|---|---|
| ![Lesson 1](docs/images/mini-chat.png) | ![Lesson 2](docs/images/standard-chat.png) | ![Lesson 3](docs/images/knowledge-assistant.png) |

---

## Why this project

- **Private:** your questions and documents never leave your computer. That suits companies that can't send data to cloud AI services.
- **Offline:** it works with no internet connection once the model is downloaded.
- **Cheap hardware:** Qwen3 1.7B is a 1.4 GB download and runs on a normal 8 GB RAM laptop with no GPU.
- **Learn step by step:** three lessons, and each one builds on the one before.

---

## Learning path

Each folder is a **separate, complete program** with its own `Main.java` and its own README. Do them in order. Every lesson keeps everything from the previous one and adds something new.

```text
 Lesson 1                 Lesson 2                    Lesson 3
 Mini Chat        ──►     Standard Chat       ──►     Knowledge Assistant
 "make it work"           "make it right"             "make it useful"
 59 lines                 128 lines                   ~390 lines
```

| Lesson | Folder | What you build | What's new | You'll learn |
|---|---|---|---|---|
| **1** | [`01-mini-chat`](01-mini-chat/) | A chat with the AI that remembers the conversation | Everything: this is the starting point | Calling a REST API with `HttpClient`, building JSON by hand, keeping chat history |
| **2** | [`02-standard-chat`](02-standard-chat/) | The same chat, written the way professionals do | Constants, small methods with one job each, safe JSON reading with a regex, friendly error messages, a timeout | Clean code structure, error handling, why the quick version can break |
| **3** | [`03-knowledge-assistant`](03-knowledge-assistant/) | A company helpdesk that answers from your own documents | A rules file, a knowledge folder (TXT and PDF), startup checks, context limits, a "Thinking..." spinner | Giving an AI instructions and your own data, small-model limits, background threads |

Start with **[Lesson 1 →](01-mini-chat/)**

---

## One-time setup

You do this once. After that, every lesson runs the same way.

**1. Install Java (JDK 17 or newer, 21 recommended)**

Download a JDK, for example [Eclipse Temurin 21](https://adoptium.net), and install it. Then check it in a new terminal:

```bash
java -version
javac -version
```

Both must work. `javac` is the compiler. If it's missing, you installed a JRE instead of a JDK.

**2. Install Ollama**

Go to [ollama.com/download](https://ollama.com/download), download the installer for your system, and run it like any other program. The detailed guide for 8 GB machines is in [docs/01-install-ollama-8gb.md](docs/01-install-ollama-8gb.md).

**3. Download the model** (about 1.4 GB, one time only)

```bash
ollama pull qwen3:1.7b
ollama list          # should show qwen3:1.7b
```

**4. Get this code**

```bash
git clone https://github.com/<your-username>/java-ollama-ai-for-beginners.git
cd java-ollama-ai-for-beginners
```

Or click **Code → Download ZIP** on GitHub and unzip it.

---

## How to run any lesson

```bash
cd 01-mini-chat        # 1. go into the lesson folder
javac Main.java        # 2. compile (creates Main.class)
java Main              # 3. run (capital M, no .java)
```

Type `exit` to quit. After you change the code, run `javac Main.java` again.

- Type `Main.java` with a capital **M** and a lowercase **`.java`**. Java is case-sensitive, even on Windows.
- **Shortcut:** `java Main.java` compiles and runs in one step.

Each lesson's README has its own **test checklist**, so you can confirm everything works.

---

## How it works (in 30 seconds)

```text
 You type a question
        │
        ▼
 Java builds JSON  ──POST──►  Ollama (http://localhost:11434/api/chat)
                                   │  runs Qwen3 1.7B on your CPU
 Java prints the answer  ◄──JSON───┘
```

1. Java keeps the whole conversation in memory.
2. Each question sends the full conversation to Ollama's local API.
3. Ollama returns the answer as JSON, and Java pulls out the text.

The details, with the JSON shown, are in [docs/02-how-it-works.md](docs/02-how-it-works.md).

---

## Documentation

- [Install Ollama on an 8 GB RAM PC or laptop](docs/01-install-ollama-8gb.md)
- [How the Java code talks to the AI](docs/02-how-it-works.md)
- [Troubleshooting](docs/03-troubleshooting.md)

---

## Things to know

- **Small model, small brain:** a 1.7B model is good at short answers, summaries, explanations and pulling facts from documents. It can be wrong and sound confident. Don't use it for medical, legal or financial decisions without a person checking.
- **Thinking is turned off:** Qwen3 can "think" before answering, which is slow on a laptop CPU. The code sends `"think": false` for fast replies.
- **Sample data:** the documents in `03-knowledge-assistant/knowledge/` belong to a fictional company, for testing only.

---

## After Lesson 3: ideas to go further

- Stream the answer word by word (`"stream": true`)
- Add a simple web page or a Spring Boot REST endpoint
- Extract structured data from text, for example bank SMS messages into JSON
- Search large document sets for the relevant parts first (RAG) instead of sending everything
- Try bigger models if you have 16 GB of RAM: `qwen3:4b`, `llama3.2:3b`

---

## Author

**[Munir Siraj](https://tavrion.cloud)**, Software Engineering leader, Addis Ababa, Ethiopia.
AI integration · workflow automation · Java / Spring Boot · Flutter
🌐 [tavrion.cloud](https://tavrion.cloud)

## License

[MIT](LICENSE). Free to use, learn from and modify.

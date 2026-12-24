# Troubleshooting

## Ollama

| Problem | Fix |
|---|---|
| `Cannot connect to Ollama` / `ConnectException` | Ollama isn't running. On Windows/macOS, open the Ollama app. On Linux, run `ollama serve`. Check with `curl http://localhost:11434/api/tags`. |
| `HTTP 404` / `model not found` | The model name doesn't match. Run `ollama list` and use the exact name, such as `qwen3:1.7b`. |
| `HTTP 500` / out of memory | Close other apps, or use a smaller model: `ollama pull qwen3:0.6b`. |
| `HTTP 400` mentioning `think` | The model doesn't support thinking. Remove `"think":false` from the request. |
| Answers start with long reasoning text | Your Ollama version is old and ignores `"think": false`. Update Ollama, or add `/no_think` to the end of your question. |
| `ollama: command not found` | Reopen the terminal after installing. On Windows, sign out and back in, or reboot. |

## Speed

| Problem | Fix |
|---|---|
| The first answer takes a long time | Normal: the model is loading into memory. Later answers are faster. |
| Every answer is very slow | Close heavy apps, try `qwen3:0.6b`, and ask shorter questions. Version 03: lower `MAX_KNOWLEDGE_CHARS`. |
| `Request timed out` | Increase the timeout (`TIMEOUT` / `CHAT_TIMEOUT` at the top of `Main.java`). |
| The program looks stuck | Use version 03, which shows a `Thinking... 7s` spinner while it waits. |

## Java

| Problem | Fix |
|---|---|
| `'javac' is not recognized` / `javac: command not found` | Only a JRE is installed. Install a JDK (for example Eclipse Temurin 21) and open a new terminal. Or skip compiling and use `java Main.java`. |
| `Class names, 'Main.Java', are only accepted if annotation processing is explicitly requested` | The file extension must be lowercase: `javac Main.java`, not `Main.Java`. Tip: type `javac M` and press Tab. |
| `Could not find or load main class main` | Class names are case-sensitive: run `java Main`, not `java main`. |
| `Could not find or load main class Main` | You're in the wrong folder, or haven't compiled yet. `cd` into the version's folder and run `javac Main.java` first. |
| My code changes don't show up | `java Main` runs the old `Main.class`. Run `javac Main.java` again first. |
| `error: class found on application class path: Main` | A `Main.class` from `javac` conflicts with `java Main.java`. Delete `Main.class`, or run `java Main`. |
| Syntax errors at `->` or `.toList()` | Your Java is too old. Check `java -version` and install Java 17 or newer. |
| `?` instead of accented letters (Windows) | Run `chcp 65001` first, or use `java -Dstdout.encoding=UTF-8 Main.java`. |

## Knowledge assistant (version 03)

| Problem | Fix |
|---|---|
| `Knowledge files loaded: 0` | Run from inside the `03-knowledge-assistant` folder. |
| `'pdftotext' not found` | PDF reading needs the `pdftotext` tool (from poppler-utils). Without it, convert the PDFs to `.txt`. |
| `no readable text (scanned PDF?)` | The PDF is an image. Use a text version. |
| Answers ignore the documents | Small models have limits. Ask specific questions, keep documents short, or try `qwen3:4b` if you have 16 GB of RAM. |

# Install Ollama on an 8 GB RAM PC or Laptop

This guide sets up a local AI model on an ordinary computer with **8 GB of RAM** and **no graphics card (GPU)**.

## What you need

| | Minimum | Notes |
|---|---|---|
| RAM | 8 GB | Qwen3 1.7B needs about 2–3 GB while running |
| Disk space | ~3 GB free | Ollama itself, plus the 1.4 GB model |
| CPU | Any modern 64-bit CPU | A GPU is optional; it just makes answers faster |
| OS | Windows 10/11, macOS or Linux | |
| Java | 17 or newer (21 recommended) | Only needed for the Java examples |
| Internet | Only for installing | Everything runs offline afterwards |

---

## Step 1: Install Ollama

### Windows

1. Go to [ollama.com/download](https://ollama.com/download) and click **Download for Windows**.
2. Double-click the downloaded installer and follow the steps.

Advanced users can install from PowerShell instead: `irm https://ollama.com/install.ps1 | iex`

After installing, Ollama runs in the background. Look for the llama icon in the system tray.

### macOS

```bash
curl -fsSL https://ollama.com/install.sh | sh
```

Or download `Ollama.dmg` from [ollama.com/download](https://ollama.com/download) and drag it to Applications.

### Linux

```bash
curl -fsSL https://ollama.com/install.sh | sh
```

On most distributions, the installer sets Ollama up as a background service.

### Check the installation

```bash
ollama --version
```

---

## Step 2: Download the model

```bash
ollama pull qwen3:1.7b
```

It's a one-time download of about 1.4 GB, and it's stored on your computer.

Check that it's installed:

```bash
ollama list
```

```text
NAME          ID              SIZE      MODIFIED
qwen3:1.7b    8f68893c685c    1.4 GB    1 minute ago
```

---

## Step 3: Test it

```bash
ollama run qwen3:1.7b "Explain what Java is in one sentence. /no_think"
```

`/no_think` tells Qwen3 to answer directly, without its slower "thinking" step.

Then check that the local API is up. This is what the Java code uses:

```bash
curl http://localhost:11434/api/tags
```

On Windows PowerShell, use `curl.exe` instead of `curl`. You should see JSON that lists `qwen3:1.7b`.

**From now on, no internet is needed.**

---

## Choosing a model for your RAM

| Your RAM | Recommended model | Download size | Command |
|---|---|---|---|
| 4 GB | `qwen3:0.6b` | ~0.5 GB | `ollama pull qwen3:0.6b` |
| **8 GB** | **`qwen3:1.7b`** | **1.4 GB** | `ollama pull qwen3:1.7b` |
| 16 GB | `qwen3:4b` | ~2.5 GB | `ollama pull qwen3:4b` |
| 16 GB+ with a GPU | `qwen3:8b` | ~5 GB | `ollama pull qwen3:8b` |

Bigger models give better answers but are slower and need more memory. On 8 GB, `qwen3:1.7b` is the best balance.

---

## Tips for 8 GB machines

- **Close heavy apps first.** Browsers with many tabs, Docker Desktop and IDEs all use RAM.
- **The first answer is slow:** Ollama loads the model into memory (10–30 seconds). Later answers are faster.
- **Expect** roughly 5–15 words per second on a laptop CPU. That's normal without a GPU.
- **Ollama frees memory by itself** about 5 minutes after the last question. To free it immediately:
  ```bash
  ollama stop qwen3:1.7b
  ```
- **See what's loaded** and how much memory it uses:
  ```bash
  ollama ps
  ```
- **Answers too slow?** Try `qwen3:0.6b`. It's faster, but the answers are simpler.

---

## Useful commands

| Command | What it does |
|---|---|
| `ollama list` | Show installed models |
| `ollama pull <model>` | Download a model |
| `ollama run <model>` | Chat in the terminal |
| `ollama ps` | Show models loaded in memory |
| `ollama stop <model>` | Unload a model from memory |
| `ollama rm <model>` | Delete a model from disk |
| `ollama serve` | Start Ollama manually (if it isn't running) |

---

Next: [How the Java code talks to the AI](02-how-it-works.md)

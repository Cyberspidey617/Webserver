# 🔒 SecureChat — Java Bidirectional TLS Chat

A real-time, bidirectional encrypted chat system built with **Java** and `javax.net.ssl`.  
Multiple clients connect to a single server over TLS 1.3. Messages are broadcast to all connected clients simultaneously.

**[▶ Live Demo](https://YOUR_USER.github.io/secure-chat)**

---

## Architecture

```
Client A (Alice)          Server (Port 8443)          Client B (Bob)
     │                          │                           │
     │── TLS Handshake ────────►│◄── TLS Handshake ─────── │
     │── "Alice" (nickname) ───►│◄── "Bob" (nickname) ───── │
     │                          │                           │
     │── "Hello Bob!" ─────────►│── broadcast ─────────────►│
     │◄─ "[you] Hello Bob!" ────│                           │
     │                          │◄── "Hey Alice!" ───────── │
     │◄─ "[Bob] Hey Alice!" ────│──── "[you] Hey Alice!" ──►│
     │                          │                           │
```

**Two threads per client:**
- **Reader thread** — continuously prints messages arriving from the server  
- **Main thread** — reads keyboard input and sends it to the server

---

## Files

```
secure-chat/
├── src/
│   ├── SecureChatServer.java   # Multi-client TLS server (broadcasts messages)
│   └── SecureChatClient.java   # Bidirectional client (reader thread + send loop)
├── docs/
│   └── index.html              # GitHub Pages demo page
└── README.md
```

---

## Quick Start

### 1. Clone

```bash
git clone https://github.com/YOUR_USER/secure-chat.git
cd secure-chat/src
```

### 2. Generate a self-signed TLS certificate

```bash
keytool -genkeypair \
  -alias chat \
  -keyalg RSA \
  -keysize 2048 \
  -validity 365 \
  -keystore keystore.jks \
  -storepass password \
  -dname "CN=localhost, OU=Dev, O=Chat, L=City, S=State, C=US"
```

> `keystore.jks` must be in the same directory you run `java` from.

### 3. Compile

```bash
javac SecureChatServer.java
javac SecureChatClient.java
```

Requires **Java 11+**. No external dependencies.

### 4. Run the server

```bash
java SecureChatServer
```

Output:
```
╔══════════════════════════════════════╗
║  Secure Chat Server — Port 8443     ║
║  TLS Encryption: ACTIVE             ║
╚══════════════════════════════════════╝
Waiting for clients...
```

### 5. Run as many clients as you want

Open a new terminal for each participant:

```bash
java SecureChatClient
```

```
Enter your nickname: Alice

╔══════════════════════════════════════╗
║  Connected to Secure Chat Server    ║
║  Encryption : TLSv1.3 / TLS_AES... ║
║  Type a message and press Enter.    ║
║  Type /quit to disconnect.          ║
╚══════════════════════════════════════╝

[SERVER] Welcome, Alice! You are connected via TLSv1.3.
```

---

## How it works

### Server — `SecureChatServer.java`

| Component | Role |
|-----------|------|
| `SSLServerSocket` | Accepts encrypted connections on port 8443 |
| `ExecutorService` | Gives each client its own thread |
| `ConcurrentHashMap` | Thread-safe set of all connected `PrintWriter` streams |
| `broadcast()` | Sends a message to every client except the sender |
| `ClientHandler` | Reads lines from one client in a loop, calls `broadcast()` |

### Client — `SecureChatClient.java`

| Component | Role |
|-----------|------|
| `SSLSocket` | Encrypted connection to the server |
| **Reader thread** | Daemon thread that blocks on `in.readLine()` and prints anything that arrives |
| **Main thread** | Reads `System.in` (keyboard) and calls `out.println()` to send |
| `TrustAllCerts` | Bypasses certificate validation for self-signed certs (dev only) |

### Message flow

```
User types message → out.println(msg) → [encrypted] → Server receives
  Server → broadcast() → all other clients' out.println()
  Server → echo "[you] ..." back to sender
```

---

## Production notes

- Replace `TrustAllCerts` with a proper `TrustStore` loaded from a CA-signed certificate
- Use `SSLSocket.getSession().getPeerCertificates()` for mutual TLS (mTLS) client auth
- Consider upgrading to WebSockets or gRPC for web-compatible bidirectional streaming

---

## Hosting the demo on GitHub Pages

1. Push this repo to GitHub
2. Go to **Settings → Pages**
3. Set source to **Branch: main**, folder: **/docs**
4. Save — your demo will be live at `https://YOUR_USER.github.io/secure-chat`
5. Update the URL in `docs/index.html` footer and this README

---

## License

MIT

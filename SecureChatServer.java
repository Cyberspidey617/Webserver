import javax.net.ssl.*;
import java.io.*;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.*;

/**
 * SecureChatServer — Bidirectional TLS Chat Server
 *
 * Each connected client gets its own thread.
 * Messages from one client are broadcast to ALL other clients.
 *
 * Generate keystore before running:
 *   keytool -genkeypair -alias chat -keyalg RSA -keysize 2048 \
 *     -validity 365 -keystore keystore.jks -storepass password \
 *     -dname "CN=localhost, OU=Dev, O=Chat, L=City, S=State, C=US"
 *
 * Compile & Run:
 *   javac SecureChatServer.java
 *   java SecureChatServer
 */
public class SecureChatServer {

    private static final int PORT = 8443;
    private static final Set<PrintWriter> clients = ConcurrentHashMap.newKeySet();

    public static void main(String[] args) throws Exception {
        SSLServerSocket serverSocket = createSSLServerSocket();
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║  Secure Chat Server — Port " + PORT + "     ║");
        System.out.println("║  TLS Encryption: ACTIVE              ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println("Waiting for clients...\n");

        ExecutorService pool = Executors.newCachedThreadPool();

        while (true) {
            SSLSocket clientSocket = (SSLSocket) serverSocket.accept();
            pool.execute(new ClientHandler(clientSocket));
        }
    }

    /** Broadcast a message to every connected client except the sender */
    static void broadcast(String message, PrintWriter sender) {
        for (PrintWriter client : clients) {
            if (client != sender) {
                client.println(message);
            }
        }
    }

    static SSLServerSocket createSSLServerSocket() throws Exception {
        char[] password = "password".toCharArray();

        KeyStore ks = KeyStore.getInstance("JKS");
        ks.load(new FileInputStream("keystore.jks"), password);

        KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
        kmf.init(ks, password);

        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(kmf.getKeyManagers(), null, null);

        SSLServerSocketFactory ssf = ctx.getServerSocketFactory();
        return (SSLServerSocket) ssf.createServerSocket(PORT);
    }

    // ── Inner class: one thread per client ──────────────────────────────────
    static class ClientHandler implements Runnable {
        private final SSLSocket socket;
        private PrintWriter out;
        private String nickname;

        ClientHandler(SSLSocket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (
                BufferedReader in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter    out = new PrintWriter(socket.getOutputStream(), true)
            ) {
                this.out = out;
                clients.add(out);

                // First message from client is their nickname
                nickname = in.readLine();
                System.out.println("[+] " + nickname + " connected from "
                    + socket.getInetAddress().getHostAddress());
                broadcast("[SERVER] " + nickname + " joined the chat.", out);
                out.println("[SERVER] Welcome, " + nickname + "! You are connected via "
                    + socket.getSession().getProtocol() + ".");

                // Main message loop — reads until client disconnects
                String line;
                while ((line = in.readLine()) != null) {
                    String msg = "[" + nickname + "] " + line;
                    System.out.println(msg);
                    broadcast(msg, out);   // send to all OTHER clients
                    out.println("[you] " + line); // echo back to sender
                }

            } catch (IOException e) {
                System.out.println("[-] " + nickname + " disconnected: " + e.getMessage());
            } finally {
                if (out != null) clients.remove(out);
                broadcast("[SERVER] " + nickname + " left the chat.", out);
                System.out.println("[-] " + nickname + " removed from client list.");
            }
        }
    }
}

import javax.net.ssl.*;
import java.io.*;
import java.security.cert.X509Certificate;
import java.util.Scanner;

/**
 * SecureChatClient — Bidirectional TLS Chat Client
 *
 * Two threads run concurrently:
 *   • Reader thread — continuously prints messages arriving from the server
 *   • Main thread   — reads user keyboard input and sends to the server
 *
 * Compile & Run:
 *   javac SecureChatClient.java
 *   java SecureChatClient
 *
 * NOTE: Uses a TrustAllCerts manager for self-signed certs (dev only).
 *       In production, load the server's certificate into a proper TrustStore.
 */
public class SecureChatClient {

    private static final String HOST = "localhost";
    private static final int    PORT = 8443;

    public static void main(String[] args) throws Exception {
        Scanner keyboard = new Scanner(System.in);

        System.out.print("Enter your nickname: ");
        String nickname = keyboard.nextLine().trim();
        if (nickname.isEmpty()) nickname = "Anonymous";

        SSLSocket socket = createSSLSocket();

        PrintWriter  out = new PrintWriter(socket.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        System.out.println("\n╔══════════════════════════════════════╗");
        System.out.println("║  Connected to Secure Chat Server     ║");
        System.out.println("║  Encryption : " + socket.getSession().getProtocol()
                + " / " + socket.getSession().getCipherSuite().substring(0, 20) + "...");
        System.out.println("║  Type a message and press Enter.     ║");
        System.out.println("║  Type /quit to disconnect.           ║");
        System.out.println("╚══════════════════════════════════════╝\n");

        // Send nickname as first message so the server can register us
        out.println(nickname);

        // ── Reader thread: prints any message that arrives from the server ──
        Thread reader = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    System.out.println(line);
                }
            } catch (IOException e) {
                System.out.println("[CLIENT] Server closed the connection.");
            }
        });
        reader.setDaemon(true);
        reader.start();

        // ── Main thread: sends keyboard input to the server ─────────────────
        while (keyboard.hasNextLine()) {
            String msg = keyboard.nextLine();
            if (msg.equalsIgnoreCase("/quit")) {
                System.out.println("[CLIENT] Disconnecting...");
                break;
            }
            if (!msg.isBlank()) {
                out.println(msg);   // sent → server → broadcast to others
            }
        }

        socket.close();
        System.out.println("[CLIENT] Connection closed. Goodbye!");
    }

    /** Creates an SSL socket that trusts ALL certificates (dev/testing only) */
    static SSLSocket createSSLSocket() throws Exception {
        TrustManager[] trustAll = new TrustManager[]{
            new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                public void checkClientTrusted(X509Certificate[] c, String a) {}
                public void checkServerTrusted(X509Certificate[] c, String a) {}
            }
        };

        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(null, trustAll, new java.security.SecureRandom());

        SSLSocketFactory factory = ctx.getSocketFactory();
        SSLSocket socket = (SSLSocket) factory.createSocket(HOST, PORT);
        socket.startHandshake();
        return socket;
    }
}

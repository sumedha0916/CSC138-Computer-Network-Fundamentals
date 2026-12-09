import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/** Local integration checks for both the echo server and interactive client. */
public final class TcpEchoIntegrationTest {
    public static void main(String[] args) throws Exception {
        serverEchoesAndClosesOnExit();
        clientSendsInputAndDisplaysReply();
        System.out.println("TcpEchoIntegrationTest: PASS");
    }

    private static void serverEchoesAndClosesOnExit() throws Exception {
        int port;
        try (ServerSocket reservation = new ServerSocket(0)) { port = reservation.getLocalPort(); }
        Process server = new ProcessBuilder("java", "EchoServer.java", Integer.toString(port))
                .redirectErrorStream(true).start();
        try {
            Socket socket = connectEventually(port);
            try (socket;
                 BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter output = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
                output.println("hello");
                check("[ECHO]: hello".equals(input.readLine()), "server echo response");
                output.println("exit");
                check(input.readLine() == null, "server closes after exit");
            }
        } finally {
            server.destroyForcibly();
            server.waitFor(2, TimeUnit.SECONDS);
        }
    }

    private static void clientSendsInputAndDisplaysReply() throws Exception {
        try (ServerSocket fixture = new ServerSocket(0)) {
            fixture.setSoTimeout(5_000);
            Process client = new ProcessBuilder("java", "EchoClient.java", "127.0.0.1",
                    Integer.toString(fixture.getLocalPort())).redirectErrorStream(true).start();
            try {
                client.getOutputStream().write("hello\nexit\n".getBytes(StandardCharsets.UTF_8));
                client.getOutputStream().flush();
                try (Socket socket = fixture.accept();
                     BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter output = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
                    check("hello".equals(input.readLine()), "client sends input line");
                    output.println("[TEST]: hello");
                    check("exit".equals(input.readLine()), "client sends exit command");
                }
                check(client.waitFor(5, TimeUnit.SECONDS), "client process exits");
                String transcript = new String(client.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                check(client.exitValue() == 0, "client exits successfully");
                check(transcript.contains("[TEST]: hello"), "client prints server reply");
            } finally {
                client.destroyForcibly();
            }
        }
    }

    private static Socket connectEventually(int port) throws Exception {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(5));
        while (Instant.now().isBefore(deadline)) {
            try { return new Socket("127.0.0.1", port); }
            catch (java.io.IOException ignored) { Thread.sleep(25); }
        }
        throw new AssertionError("echo server did not start");
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}

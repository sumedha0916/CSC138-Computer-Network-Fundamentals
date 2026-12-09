import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/** Local integration checks using a small fake UDP proxy; no external receiver is needed. */
public final class SenderIntegrationTest {
    public static void main(String[] args) throws Exception {
        transfersTwoSegmentsThroughProxy();
        sendsBeginAndEndForEmptyFile();
        System.out.println("SenderIntegrationTest: PASS");
    }

    private static void transfersTwoSegmentsThroughProxy() throws Exception {
        byte[] contents = new byte[1_037];
        for (int i = 0; i < contents.length; i++) contents[i] = (byte) (i % 251);
        Path file = Files.createTempFile("sender-integration", ".bin");
        Files.write(file, contents);
        try (DatagramSocket proxy = new DatagramSocket(0)) {
            proxy.setSoTimeout(5_000);
            Process sender = startSender(proxy.getLocalPort(), file, "two-segments");
            try {
                DatagramPacket begin = receive(proxy);
                String[] fields = message(begin).split(" ");
                check(fields.length == 5 && fields[0].equals("BEGIN"), "BEGIN control message");
                check(fields[1].equals("two-segments"), "transfer ID in BEGIN");
                check(fields[3].equals("2"), "segment count in BEGIN");

                DatagramPacket first = receive(proxy);
                String[] firstFields = message(first).split(" ", 4);
                check(firstFields.length == 4 && firstFields[0].equals("DATA"), "first DATA message");
                check(firstFields[1].equals("two-segments") && firstFields[2].equals("0"), "first sequence number");
                check(Arrays.equals(Base64.getDecoder().decode(firstFields[3]), Arrays.copyOfRange(contents, 0, 1_000)),
                        "first segment payload");
                sendAck(proxy, first, "two-segments", 0);

                DatagramPacket second = receive(proxy);
                String[] secondFields = message(second).split(" ", 4);
                check(secondFields.length == 4 && secondFields[0].equals("DATA"), "second DATA message");
                check(secondFields[1].equals("two-segments") && secondFields[2].equals("1"), "second sequence number");
                check(Arrays.equals(Base64.getDecoder().decode(secondFields[3]), Arrays.copyOfRange(contents, 1_000, contents.length)),
                        "last partial segment payload");
                sendAck(proxy, second, "two-segments", 1);

                check(message(receive(proxy)).equals("END two-segments"), "END control message");
                String output = finish(sender);
                check(output.contains("COMPLETE segments=2"), "completion summary");
            } finally {
                sender.destroyForcibly();
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void sendsBeginAndEndForEmptyFile() throws Exception {
        Path file = Files.createTempFile("sender-empty", ".bin");
        try (DatagramSocket proxy = new DatagramSocket(0)) {
            proxy.setSoTimeout(5_000);
            Process sender = startSender(proxy.getLocalPort(), file, "empty-file");
            try {
                check(message(receive(proxy)).startsWith("BEGIN empty-file "), "empty-file BEGIN");
                check(message(receive(proxy)).equals("END empty-file"), "empty-file END");
                finish(sender);
            } finally {
                sender.destroyForcibly();
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static Process startSender(int port, Path file, String transferId) throws Exception {
        return new ProcessBuilder("java", "sender.java", "127.0.0.1", Integer.toString(port),
                file.toAbsolutePath().toString(), "--transfer-id", transferId, "--max-window", "2")
                .redirectErrorStream(true).start();
    }

    private static DatagramPacket receive(DatagramSocket socket) throws Exception {
        byte[] bytes = new byte[65_535];
        DatagramPacket packet = new DatagramPacket(bytes, bytes.length);
        socket.receive(packet);
        return packet;
    }

    private static String message(DatagramPacket packet) {
        return new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8);
    }

    private static void sendAck(DatagramSocket proxy, DatagramPacket data, String id, int ack) throws Exception {
        byte[] bytes = ("ACK " + id + " " + ack).getBytes(StandardCharsets.UTF_8);
        proxy.send(new DatagramPacket(bytes, bytes.length, data.getSocketAddress()));
    }

    private static String finish(Process process) throws Exception {
        check(process.waitFor(8, TimeUnit.SECONDS), "sender process timed out");
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        check(process.exitValue() == 0, "sender exited successfully; output: " + output);
        return output;
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}

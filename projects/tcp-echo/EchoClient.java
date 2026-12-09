import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class EchoClient {
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = DEFAULT_PORT;

        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port: " + args[1]);
                return;
            }
        }

        try (Socket socket = new Socket(host, port);
             BufferedReader keyboard = new BufferedReader(
                     new InputStreamReader(System.in));
             BufferedReader serverIn = new BufferedReader(
                     new InputStreamReader(socket.getInputStream()));
             PrintWriter serverOut = new PrintWriter(
                     socket.getOutputStream(), true)) {

            System.out.println("Connected to server at " + host + ":" + port);

            while (true) {
                System.out.print("Enter text: ");
                String message = keyboard.readLine();

                if (message == null) {
                    break;
                }

                serverOut.println(message);

                if (message.equalsIgnoreCase("exit")) {
                    break;
                }

                String response = serverIn.readLine();

                if (response == null) {
                    System.out.println("Server closed the connection.");
                    break;
                }

                System.out.println(response);
            }
        } catch (IOException e) {
            System.err.println("Client error: " + e.getMessage());
        }
    }
}

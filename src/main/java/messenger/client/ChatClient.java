package messenger.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class ChatClient {
    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    public static void main(String[] args) {
        try (
                Socket socket = new Socket(HOST, PORT);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                Scanner scanner = new Scanner(System.in)
        ) {
            Thread listenerThread = new Thread(new ServerListener(in));
            listenerThread.setDaemon(true);
            listenerThread.start();

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                out.println(line);
                if ("QUIT".equalsIgnoreCase(line.trim())) {
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println("Cannot connect to localhost:5000. Is the server running?");
        }
    }
}
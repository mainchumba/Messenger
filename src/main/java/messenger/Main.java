package messenger;

import messenger.dao.Database;
import messenger.server.ChatServer;

public class Main {
    public static void main(String[] args) {
        int port;
        Database database;
        ChatServer server;

        port = 5000;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port '" + args[0] + "', using default " + port);
            }
        }

        database = new Database();
        server = new ChatServer(port, database);
        server.start();
    }
}
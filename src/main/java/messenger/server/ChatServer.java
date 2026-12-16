package messenger.server;

import messenger.dao.Database;
import messenger.dao.MessageDao;
import messenger.dao.RoomDao;
import messenger.dao.UserDao;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ChatServer {
    private int port;
    private Database database;
    private UserDao userDao;
    private RoomDao roomDao;
    private MessageDao messageDao;
    private List<ClientHandler> clients;
    private boolean running;
    private ServerSocket serverSocket;

    public ChatServer(int port, Database database) {
        this.port = port;
        this.database = database;
        this.userDao = new UserDao();
        this.roomDao = new RoomDao();
        this.messageDao = new MessageDao();
        this.clients = new ArrayList<>();
        this.running = false;
        this.serverSocket = null;
    }

    public void start() {
        Socket clientSocket;
        ClientHandler handler;
        Thread clientThread;
        int clientCount;

        running = true;
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("ChatServer listening on port " + port + "...");

            while (running) {
                clientSocket = serverSocket.accept();
                handler = new ClientHandler(clientSocket, this, userDao, roomDao, messageDao);
                addClient(handler);
                clientThread = new Thread(handler);
                clientThread.start();
                clientCount = getClientCount();
                System.out.println("New client connected. Active connections: " + clientCount);
            }
        } catch (IOException e) {
            if (running) {
                System.out.println("Server error: " + e.getMessage());
            } else {
                System.out.println("ChatServer stopped.");
            }
        } finally {
            stop();
        }
    }

    public synchronized void addClient(ClientHandler client) {
        if (client != null && !clients.contains(client)) {
            clients.add(client);
        }
    }

    public synchronized void removeClient(ClientHandler client) {
        if (client != null) {
            clients.remove(client);
            System.out.println("Client disconnected. Active connections: " + clients.size());
        }
    }

    public synchronized int getClientCount() {
        return clients.size();
    }

    public synchronized void broadcastToRoom(int roomId, String message) {
        List<ClientHandler> snapshot;
        ClientHandler current;
        Integer currentRoom;
        int i;

        snapshot = new ArrayList<>(clients);
        i = 0;
        while (i < snapshot.size()) {
            current = snapshot.get(i);
            currentRoom = current.getCurrentRoomId();
            if (current.isAuthenticated() && currentRoom != null && currentRoom.intValue() == roomId) {
                current.sendLine(message);
            }
            i += 1;
        }
    }

    public synchronized boolean sendPrivate(String targetUsername, String message) {
        List<ClientHandler> snapshot;
        ClientHandler current;
        String currentUsername;
        boolean delivered;
        int i;

        delivered = false;
        if (targetUsername != null) {
            snapshot = new ArrayList<>(clients);
            i = 0;
            while (i < snapshot.size()) {
                current = snapshot.get(i);
                currentUsername = current.getUsername();
                if (current.isAuthenticated() && currentUsername != null && currentUsername.equalsIgnoreCase(targetUsername)) {
                    current.sendLine(message);
                    delivered = true;
                }
                i += 1;
            }
        }
        return delivered;
    }

    public synchronized void stop() {
        List<ClientHandler> snapshot;
        int i;

        running = false;
        snapshot = new ArrayList<>(clients);
        i = 0;
        while (i < snapshot.size()) {
            snapshot.get(i).sendLine("Server is shutting down.");
            i += 1;
        }
        clients.clear();

        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                // Ignore close error
            }
        }
    }
}
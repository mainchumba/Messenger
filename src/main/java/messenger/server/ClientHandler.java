package messenger.server;

import messenger.command.Command;
import messenger.command.CommandParser;
import messenger.dao.MessageDao;
import messenger.dao.RoomDao;
import messenger.dao.UserDao;
import messenger.exception.InvalidCommandException;
import messenger.exception.UsernameTakenException;
import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.sql.SQLException;
import java.util.List;

public class ClientHandler implements Runnable {
    private Socket socket;
    private ChatServer server;
    private UserDao userDao;
    private RoomDao roomDao;
    private MessageDao messageDao;
    private CommandParser parser;

    private BufferedReader in;
    private PrintWriter out;
    private User currentUser;
    private Integer currentRoomId;
    private String currentRoomName;
    private boolean connected;

    public ClientHandler(
            Socket socket,
            ChatServer server,
            UserDao userDao,
            RoomDao roomDao,
            MessageDao messageDao
    ) {
        this.socket = socket;
        this.server = server;
        this.userDao = userDao;
        this.roomDao = roomDao;
        this.messageDao = messageDao;
        this.parser = new CommandParser();
        this.currentUser = null;
        this.currentRoomId = null;
        this.currentRoomName = null;
        this.connected = true;
    }

    public boolean isAuthenticated() {
        return currentUser != null;
    }

    public String getUsername() {
        if (currentUser == null) {
            return null;
        }
        return currentUser.getUsername();
    }

    public Integer getCurrentRoomId() {
        return currentRoomId;
    }

    public synchronized void sendLine(String line) {
        if (out != null && connected) {
            out.println(line);
        }
    }

    @Override
    public void run() {
        String line;
        Command cmd;

        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            sendLine("Connected to Messenger Server. Use /register, /login, /join, /msg, /pm, /rooms, /history, or /quit.");

            while (connected && (line = in.readLine()) != null) {
                try {
                    cmd = parser.parse(line);
                    handleCommand(cmd);
                } catch (InvalidCommandException e) {
                    sendLine("ERROR: " + e.getMessage());
                } catch (SQLException e) {
                    sendLine("DB_ERROR: " + e.getMessage());
                }
            }
        } catch (IOException e) {

        } finally {
            close();
        }
    }

    private void handleCommand(Command cmd) throws SQLException {
        String type;
        List<String> args;

        type = cmd.getType();
        args = cmd.getArgs();

        if ("REGISTER".equals(type)) {
            handleRegister(args.get(0), args.get(1));
            return;
        }

        if ("LOGIN".equals(type)) {
            handleLogin(args.get(0), args.get(1));
            return;
        }

        if ("QUIT".equals(type)) {
            sendLine("Goodbye.");
            connected = false;
            return;
        }

        if (!isAuthenticated()) {
            sendLine("ERROR: Please /login or /register first.");
            return;
        }

        if ("JOIN".equals(type)) {
            handleJoin(args.get(0));
        } else if ("MSG".equals(type)) {
            handleRoomMessage(args.get(0));
        } else if ("PM".equals(type)) {
            handlePrivateMessage(args.get(0), args.get(1));
        } else if ("ROOMS".equals(type)) {
            handleRooms();
        } else if ("HISTORY".equals(type)) {
            handleHistory(args.isEmpty() ? null : args.get(0));
        } else {
            sendLine("ERROR: Unsupported command: " + type);
        }
    }

    private void handleRegister(String username, String password) throws SQLException {
        User created;

        try {
            created = userDao.register(username, password);
            this.currentUser = created;
            sendLine("REGISTERED and logged in as " + created.getUsername());
        } catch (UsernameTakenException e) {
            sendLine("ERROR: " + e.getMessage());
        }
    }

    private void handleLogin(String username, String password) throws SQLException {
        User user;

        user = userDao.findByUsername(username);
        if (user == null || !password.equals(user.getPassword())) {
            sendLine("ERROR: Invalid username or password.");
            return;
        }
        this.currentUser = user;
        sendLine("LOGGED_IN as " + user.getUsername());
    }

    private void handleJoin(String roomName) throws SQLException {
        Room room;

        room = roomDao.getOrCreate(roomName);
        this.currentRoomId = room.getId();
        this.currentRoomName = room.getName();
        sendLine("JOINED room #" + room.getName());
        server.broadcastToRoom(room.getId(), "[#" + room.getName() + "] * " + currentUser.getUsername() + " joined *");
    }

    private void handleRoomMessage(String text) throws SQLException {
        Message saved;
        String formatted;

        if (currentRoomId == null) {
            sendLine("ERROR: Join a room first with /join <room>.");
            return;
        }

        saved = messageDao.saveRoomMessage(currentUser.getId(), currentUser.getUsername(), currentRoomId, text);
        formatted = formatMessage("[#" + currentRoomName + "] ", saved, text);
        server.broadcastToRoom(currentRoomId, formatted);
    }

    private void handlePrivateMessage(String targetUsername, String text) throws SQLException {
        User target;
        Message saved;
        String formatted;
        boolean online;

        target = userDao.findByUsername(targetUsername);
        if (target == null) {
            sendLine("ERROR: User '" + targetUsername + "' not found.");
            return;
        }

        saved = messageDao.savePrivateMessage(currentUser.getId(), currentUser.getUsername(), target.getId(), text);
        formatted = formatMessage("[PM] ", saved, text);
        online = server.sendPrivate(target.getUsername(), formatted);
        sendLine(formatted + (online ? "" : " (saved offline)"));
    }

    private void handleRooms() throws SQLException {
        List<Room> rooms;
        int i;

        rooms = roomDao.findAll();
        if (rooms.isEmpty()) {
            sendLine("ROOMS: None");
            return;
        }
        sendLine("ROOMS:");
        i = 0;
        while (i < rooms.size()) {
            sendLine(" - " + rooms.get(i).getName());
            i += 1;
        }
    }

    private void handleHistory(String roomArg) throws SQLException {
        String targetRoomName;
        Integer targetRoomId;
        Room room;
        List<Message> history;
        int i;

        targetRoomName = (roomArg != null) ? roomArg : currentRoomName;
        if (targetRoomName == null) {
            sendLine("ERROR: Specify a room (/history <room>) or join one first.");
            return;
        }

        room = roomDao.findByName(targetRoomName);
        if (room == null) {
            sendLine("ERROR: Room '" + targetRoomName + "' does not exist.");
            return;
        }

        targetRoomId = room.getId();
        history = messageDao.getRoomHistory(targetRoomId, 20);
        sendLine("--- History for #" + room.getName() + " ---");
        i = 0;
        while (i < history.size()) {
            sendLine(history.get(i).format());
            i += 1;
        }
    }

    private String formatMessage(String prefix, Message saved, String fallbackText) {
        if (saved != null) {
            return prefix + saved.format();
        }
        return prefix + currentUser.getUsername() + ": " + fallbackText;
    }

    private void close() {
        connected = false;
        server.removeClient(this);
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            // Ignore
        }
    }
}
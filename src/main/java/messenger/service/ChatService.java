package messenger.service;

import messenger.dao.MessageDao;
import messenger.dao.RoomDao;
import messenger.dao.UserDao;
import messenger.exception.UsernameTakenException;
import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ChatService {
    private final UserDao userDao;
    private final RoomDao roomDao;
    private final MessageDao messageDao;


    private final Map<String, String> onlineUsers = new HashMap<>();

    private final Map<String, Set<String>> roomMembers = new HashMap<>();

    public ChatService(UserDao userDao, RoomDao roomDao, MessageDao messageDao) {
        this.userDao = userDao;
        this.roomDao = roomDao;
        this.messageDao = messageDao;
    }

    public synchronized User register(String username, String password)
            throws SQLException, UsernameTakenException {
        validateCredentials(username, password);
        return userDao.register(username, password);
    }

    public synchronized boolean login(String username, String password) throws SQLException {
        if (username == null || password == null || onlineUsers.containsKey(username)) {
            return false;
        }
        User user = userDao.findByUsername(username);
        if (user == null || !password.equals(user.getPassword())) {
            return false;
        }
        onlineUsers.put(username, null);
        return true;
    }

    public synchronized void logout(String username) {
        if (username == null) {
            return;
        }
        String currentRoom = onlineUsers.remove(username);
        if (currentRoom != null) {
            Set<String> members = roomMembers.get(currentRoom);
            if (members != null) {
                members.remove(username);
                if (members.isEmpty()) {
                    roomMembers.remove(currentRoom);
                }
            }
        }
    }

    public synchronized boolean isOnline(String username) {
        return username != null && onlineUsers.containsKey(username);
    }

    public synchronized List<String> getOnlineUsers() {
        return new ArrayList<>(onlineUsers.keySet());
    }

    public synchronized String getCurrentRoom(String username) {
        return onlineUsers.get(username);
    }

    public synchronized List<String> getRoomMembers(String roomName) {
        Set<String> members = roomMembers.get(roomName);
        if (members == null) {
            return Collections.emptyList();
        }
        return new ArrayList<>(members);
    }

    public synchronized Room joinRoom(String username, String roomName) throws SQLException {
        if (!onlineUsers.containsKey(username)) {
            throw new IllegalStateException("You must be logged in first.");
        }
        if (roomName == null || roomName.isBlank()) {
            throw new IllegalArgumentException("Room name cannot be empty.");
        }

        Room room = roomDao.getOrCreate(roomName);

        String previousRoom = onlineUsers.get(username);
        if (previousRoom != null && !previousRoom.equals(roomName)) {
            Set<String> oldMembers = roomMembers.get(previousRoom);
            if (oldMembers != null) {
                oldMembers.remove(username);
            }
        }

        onlineUsers.put(username, roomName);
        roomMembers.computeIfAbsent(roomName, k -> new HashSet<>()).add(username);
        return room;
    }

    public Message sendRoomMessage(String senderUsername, String text) throws SQLException {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty.");
        }

        String roomName;
        synchronized (this) {
            if (!onlineUsers.containsKey(senderUsername)) {
                throw new IllegalStateException("You must be logged in first.");
            }
            roomName = onlineUsers.get(senderUsername);
            if (roomName == null) {
                throw new IllegalStateException("Join a room first.");
            }
        }

        User sender = userDao.findByUsername(senderUsername);
        Room room = roomDao.findByName(roomName);
        if (sender == null || room == null) {
            throw new IllegalStateException("User or room does not exist.");
        }

        return messageDao.saveRoomMessage(sender.getId(), sender.getUsername(), room.getId(), text);
    }

    public Message sendPrivateMessage(String senderUsername, String receiverUsername, String text)
            throws SQLException {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty.");
        }

        synchronized (this) {
            if (!onlineUsers.containsKey(senderUsername)) {
                throw new IllegalStateException("You must be logged in first.");
            }
        }

        User sender = userDao.findByUsername(senderUsername);
        User receiver = userDao.findByUsername(receiverUsername);
        if (sender == null || receiver == null) {
            throw new IllegalArgumentException("Sender or receiver not found.");
        }

        return messageDao.savePrivateMessage(sender.getId(), sender.getUsername(), receiver.getId(), text);
    }

    public List<Message> getRoomHistory(String roomName, int limit) throws SQLException {
        Room room = roomDao.findByName(roomName);
        if (room == null) {
            return Collections.emptyList();
        }
        return messageDao.getRoomHistory(room.getId(), limit);
    }

    public List<Message> getPrivateHistory(String userA, String userB, int limit) throws SQLException {
        User a = userDao.findByUsername(userA);
        User b = userDao.findByUsername(userB);
        if (a == null || b == null) {
            return Collections.emptyList();
        }
        return messageDao.getPrivateHistory(a.getId(), b.getId(), limit);
    }

    private void validateCredentials(String username, String password) {
        if (username == null || username.isBlank() || username.length() < 3 || username.length() > 20) {
            throw new IllegalArgumentException("Username must be 3-20 characters.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        if (!password.matches(".*\\d.*")) {
            throw new IllegalArgumentException("Password must include at least one number.");
        }
    }
}
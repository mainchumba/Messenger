package messenger.dao;

import messenger.model.Message;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MessageDao {

    public Message saveRoomMessage(int senderId, String senderName, int roomId, String text) throws SQLException {
        String insertSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet keys;
        int newId;
        LocalDateTime now;

        insertSql = "INSERT INTO messages (sender_id, room_id, receiver_id, text) VALUES (?, ?, NULL, ?)";
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
            try {
                statement.setInt(1, senderId);
                statement.setInt(2, roomId);
                statement.setString(3, text);
                statement.executeUpdate();

                keys = statement.getGeneratedKeys();
                newId = 0;
                if (keys.next()) {
                    newId = keys.getInt(1);
                }
                keys.close();

                now = LocalDateTime.now();
                return new Message(newId, senderId, senderName, roomId, null, text, now);
            } finally {
                statement.close();
            }
        } finally {
            connection.close();
        }
    }

    public Message savePrivateMessage(int senderId, String senderName, int receiverId, String text) throws SQLException {
        String insertSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet keys;
        int newId;
        LocalDateTime now;

        insertSql = "INSERT INTO messages (sender_id, room_id, receiver_id, text) VALUES (?, NULL, ?, ?)";
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
            try {
                statement.setInt(1, senderId);
                statement.setInt(2, receiverId);
                statement.setString(3, text);
                statement.executeUpdate();

                keys = statement.getGeneratedKeys();
                newId = 0;
                if (keys.next()) {
                    newId = keys.getInt(1);
                }
                keys.close();

                now = LocalDateTime.now();
                return new Message(newId, senderId, senderName, null, receiverId, text, now);
            } finally {
                statement.close();
            }
        } finally {
            connection.close();
        }
    }

    public List<Message> getRoomHistory(int roomId, int limit) throws SQLException {
        String selectSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet results;
        List<Message> messages;

        selectSql = "SELECT m.id, m.sender_id, u.username AS sender_name, m.room_id, m.receiver_id, m.text, m.sent_at "
                + "FROM messages m "
                + "JOIN users u ON m.sender_id = u.id "
                + "WHERE m.room_id = ? "
                + "ORDER BY m.id DESC "
                + "LIMIT ?";
        messages = new ArrayList<>();
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(selectSql);
            try {
                statement.setInt(1, roomId);
                statement.setInt(2, limit);
                results = statement.executeQuery();
                try {
                    while (results.next()) {
                        messages.add(mapMessage(results));
                    }
                } finally {
                    results.close();
                }
            } finally {
                statement.close();
            }
        } finally {
            connection.close();
        }
        return messages;
    }

    public List<Message> getPrivateHistory(int userAId, int userBId, int limit) throws SQLException {
        String selectSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet results;
        List<Message> messages;

        selectSql = "SELECT m.id, m.sender_id, u.username AS sender_name, m.room_id, m.receiver_id, m.text, m.sent_at "
                + "FROM messages m "
                + "JOIN users u ON m.sender_id = u.id "
                + "WHERE ((m.sender_id = ? AND m.receiver_id = ?) OR (m.sender_id = ? AND m.receiver_id = ?)) "
                + "ORDER BY m.id DESC "
                + "LIMIT ?";
        messages = new ArrayList<>();
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(selectSql);
            try {
                statement.setInt(1, userAId);
                statement.setInt(2, userBId);
                statement.setInt(3, userBId);
                statement.setInt(4, userAId);
                statement.setInt(5, limit);
                results = statement.executeQuery();
                try {
                    while (results.next()) {
                        messages.add(mapMessage(results));
                    }
                } finally {
                    results.close();
                }
            } finally {
                statement.close();
            }
        } finally {
            connection.close();
        }
        return messages;
    }

    private Message mapMessage(ResultSet results) throws SQLException {
        int id;
        int senderId;
        String senderName;
        int rawRoomId;
        Integer roomId;
        int rawReceiverId;
        Integer receiverId;
        String text;
        Timestamp sentTimestamp;
        LocalDateTime sentAt;

        id = results.getInt("id");
        senderId = results.getInt("sender_id");
        senderName = results.getString("sender_name");

        rawRoomId = results.getInt("room_id");
        roomId = null;
        if (!results.wasNull()) {
            roomId = Integer.valueOf(rawRoomId);
        }

        rawReceiverId = results.getInt("receiver_id");
        receiverId = null;
        if (!results.wasNull()) {
            receiverId = Integer.valueOf(rawReceiverId);
        }

        text = results.getString("text");
        sentTimestamp = results.getTimestamp("sent_at");
        sentAt = null;
        if (sentTimestamp != null) {
            sentAt = sentTimestamp.toLocalDateTime();
        }

        return new Message(id, senderId, senderName, roomId, receiverId, text, sentAt);
    }
}
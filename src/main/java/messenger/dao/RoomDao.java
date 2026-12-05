package messenger.dao;

import messenger.model.Room;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RoomDao {

    public Room getOrCreate(String name) throws SQLException {
        Room existing;
        String insertSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet keys;
        int newId;
        LocalDateTime now;

        existing = findByName(name);
        if (existing != null) {
            return existing;
        }

        insertSql = "INSERT INTO rooms (name) VALUES (?)";
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
            try {
                statement.setString(1, name);
                statement.executeUpdate();

                keys = statement.getGeneratedKeys();
                newId = 0;
                if (keys.next()) {
                    newId = keys.getInt(1);
                }
                keys.close();

                now = LocalDateTime.now();
                return new Room(newId, name, now);
            } finally {
                statement.close();
            }
        } finally {
            connection.close();
        }
    }

    public Room findByName(String name) throws SQLException {
        String selectSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet results;
        Room foundRoom;

        selectSql = "SELECT id, name, created_at FROM rooms WHERE name = ?";
        foundRoom = null;
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(selectSql);
            try {
                statement.setString(1, name);
                results = statement.executeQuery();
                try {
                    if (results.next()) {
                        foundRoom = mapRoom(results);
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
        return foundRoom;
    }

    public Room findById(int id) throws SQLException {
        String selectSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet results;
        Room foundRoom;

        selectSql = "SELECT id, name, created_at FROM rooms WHERE id = ?";
        foundRoom = null;
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(selectSql);
            try {
                statement.setInt(1, id);
                results = statement.executeQuery();
                try {
                    if (results.next()) {
                        foundRoom = mapRoom(results);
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
        return foundRoom;
    }

    public List<Room> findAll() throws SQLException {
        String selectSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet results;
        List<Room> rooms;

        selectSql = "SELECT id, name, created_at FROM rooms ORDER BY name ASC";
        rooms = new ArrayList<>();
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(selectSql);
            try {
                results = statement.executeQuery();
                try {
                    while (results.next()) {
                        rooms.add(mapRoom(results));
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
        return rooms;
    }

    private Room mapRoom(ResultSet results) throws SQLException {
        int id;
        String name;
        Timestamp createdTimestamp;
        LocalDateTime createdAt;

        id = results.getInt("id");
        name = results.getString("name");
        createdTimestamp = results.getTimestamp("created_at");
        createdAt = null;
        if (createdTimestamp != null) {
            createdAt = createdTimestamp.toLocalDateTime();
        }
        return new Room(id, name, createdAt);
    }
}
package messenger.dao;

import messenger.exception.UsernameTakenException;
import messenger.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    public User register(String username, String password) throws SQLException, UsernameTakenException {
        String insertSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet keys;
        int newId;
        LocalDateTime now;

        if (findByUsername(username) != null) {
            throw new UsernameTakenException("Username is already taken: " + username);
        }

        insertSql = "INSERT INTO users (username, password) VALUES (?, ?)";
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
            try {
                statement.setString(1, username);
                statement.setString(2, password);
                statement.executeUpdate();

                keys = statement.getGeneratedKeys();
                newId = 0;
                if (keys.next()) {
                    newId = keys.getInt(1);
                }
                keys.close();

                now = LocalDateTime.now();
                return new User(newId, username, password, now);
            } finally {
                statement.close();
            }
        } finally {
            connection.close();
        }
    }

    public User findByUsername(String username) throws SQLException {
        String selectSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet results;
        User foundUser;

        selectSql = "SELECT id, username, password, created_at FROM users WHERE username = ?";
        foundUser = null;
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(selectSql);
            try {
                statement.setString(1, username);
                results = statement.executeQuery();
                try {
                    if (results.next()) {
                        foundUser = mapUser(results);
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
        return foundUser;
    }

    public User findById(int id) throws SQLException {
        String selectSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet results;
        User foundUser;

        selectSql = "SELECT id, username, password, created_at FROM users WHERE id = ?";
        foundUser = null;
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(selectSql);
            try {
                statement.setInt(1, id);
                results = statement.executeQuery();
                try {
                    if (results.next()) {
                        foundUser = mapUser(results);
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
        return foundUser;
    }

    public List<User> findAll() throws SQLException {
        String selectSql;
        Connection connection;
        PreparedStatement statement;
        ResultSet results;
        List<User> users;
        int index;

        selectSql = "SELECT id, username, password, created_at FROM users ORDER BY username ASC";
        users = new ArrayList<>();
        connection = Database.getConnection();
        try {
            statement = connection.prepareStatement(selectSql);
            try {
                results = statement.executeQuery();
                try {
                    while (results.next()) {
                        users.add(mapUser(results));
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
        index = 0;
        return users;
    }

    private User mapUser(ResultSet results) throws SQLException {
        int id;
        String username;
        String password;
        Timestamp createdTimestamp;
        LocalDateTime createdAt;

        id = results.getInt("id");
        username = results.getString("username");
        password = results.getString("password");
        createdTimestamp = results.getTimestamp("created_at");
        createdAt = null;
        if (createdTimestamp != null) {
            createdAt = createdTimestamp.toLocalDateTime();
        }
        return new User(id, username, password, createdAt);
    }
}
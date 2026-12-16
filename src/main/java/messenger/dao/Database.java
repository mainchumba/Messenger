package messenger.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {
    private static final String HOST = "localhost";
    private static final String PORT = "3306";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "Ml.Chumba.Pass";

    private static String databaseName = "messenger";

    public static void useDatabase(String dbName) {
        databaseName = dbName;
    }

    public static String getDatabaseName() {
        return databaseName;
    }

    public static Connection getConnection() throws SQLException {
        String url;
        Connection connection;

        url = "jdbc:mysql://" + HOST + ":" + PORT + "/" + databaseName + "?serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true";
        connection = DriverManager.getConnection(url, USERNAME, PASSWORD);
        return connection;
    }
}
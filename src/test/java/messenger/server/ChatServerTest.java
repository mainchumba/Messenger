package messenger.server;

import messenger.dao.Database;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.Socket;
import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class ChatServerTest {

    private static final int TEST_PORT = 5556;
    private ChatServer server;

    @BeforeEach
    void setUp() throws Exception {
        Database.useDatabase("messenger_test");
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
        server = new ChatServer(TEST_PORT, null);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
        Database.useDatabase("messenger");
    }

    @Test
    void addsAndRemovesClientsWithoutDuplicates() {
        assertEquals(0, server.getClientCount());

        ClientHandler c1 = new ClientHandler(new Socket(), server, null, null, null);
        ClientHandler c2 = new ClientHandler(new Socket(), server, null, null, null);

        server.addClient(c1);
        server.addClient(c1); // duplicate should not increase count
        server.addClient(c2);
        assertEquals(2, server.getClientCount());

        server.removeClient(c1);
        assertEquals(1, server.getClientCount());

        server.removeClient(c2);
        assertEquals(0, server.getClientCount());
    }

    @Test
    void sendPrivateReturnsFalseWhenUserNotConnected() {
        assertFalse(server.sendPrivate("nonexistent_user", "PRIVATE hi"));
    }

    @Test
    void serverStartsAcceptsSocketConnectionAndStopsCleanly() throws Exception {
        Thread serverThread = new Thread(() -> server.start());
        serverThread.setDaemon(true);
        serverThread.start();

        Thread.sleep(200);

        try (Socket clientSocket = new Socket("127.0.0.1", TEST_PORT)) {
            assertTrue(clientSocket.isConnected());
            Thread.sleep(150);
            assertTrue(server.getClientCount() >= 1);
        }

        Thread.sleep(150);
        assertEquals(0, server.getClientCount());

        server.stop();
        serverThread.join(1000);
    }
}
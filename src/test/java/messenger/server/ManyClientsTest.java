package messenger.server;

import messenger.dao.Database;
import messenger.dao.UserDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ManyClientsTest {

    private static final int TEST_PORT = 5557;
    private static final int CLIENT_COUNT = 10;
    private static final int MESSAGES_PER_CLIENT = 100;
    private static final int TOTAL_EXPECTED = CLIENT_COUNT * MESSAGES_PER_CLIENT;

    private ChatServer server;
    private Thread serverThread;

    @BeforeEach
    void setUp() throws Exception {
        Database.useDatabase("messenger_test");
        cleanTestDatabase();

        server = new ChatServer(TEST_PORT, null);
        serverThread = new Thread(() -> server.start());
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(250);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (server != null) {
            server.stop();
        }
        if (serverThread != null) {
            serverThread.join(1000);
        }
        Database.useDatabase("messenger");
    }

    private void cleanTestDatabase() throws Exception {
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    private int countMessagesInDb() throws Exception {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM messages");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void tenClientsSend100MessagesEachConcurrently() throws Exception {
        UserDao userDao = new UserDao();
        for (int i = 0; i < CLIENT_COUNT; i++) {
            userDao.register("stress_user_" + i, "1234");
        }

        List<Socket> sockets = new ArrayList<>();
        List<PrintWriter> outs = new ArrayList<>();
        List<BufferedReader> ins = new ArrayList<>();
        List<AtomicInteger> receivedCounts = new ArrayList<>();
        List<Thread> readerThreads = new ArrayList<>();

        try {
            for (int i = 0; i < CLIENT_COUNT; i++) {
                Socket s = new Socket("127.0.0.1", TEST_PORT);
                PrintWriter out = new PrintWriter(s.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                AtomicInteger counter = new AtomicInteger(0);

                // Drain initial prompts/lines
                s.setSoTimeout(200);
                try {
                    while (in.readLine() != null) {
                        // drained
                    }
                } catch (Exception ignored) {
                }
                s.setSoTimeout(0);

                out.println("/login stress_user_" + i + " 1234");
                out.println("/join general");
                Thread.sleep(50);

                // Drain login/join responses before sending burst
                s.setSoTimeout(200);
                try {
                    while (in.readLine() != null) {
                        // drained
                    }
                } catch (Exception ignored) {
                }
                s.setSoTimeout(0);

                Thread reader = new Thread(() -> {
                    try {
                        String line;
                        while ((line = in.readLine()) != null) {
                            if (line.contains("burst ")) {
                                counter.incrementAndGet();
                            }
                        }
                    } catch (Exception ignored) {
                    }
                });
                reader.setDaemon(true);
                reader.start();

                sockets.add(s);
                outs.add(out);
                ins.add(in);
                receivedCounts.add(counter);
                readerThreads.add(reader);
            }

            assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
                ExecutorService pool = Executors.newFixedThreadPool(CLIENT_COUNT);
                CountDownLatch startGate = new CountDownLatch(1);
                List<Future<Void>> futures = new ArrayList<>();

                for (int i = 0; i < CLIENT_COUNT; i++) {
                    final int idx = i;
                    Callable<Void> sender = () -> {
                        startGate.await();
                        PrintWriter out = outs.get(idx);
                        for (int m = 0; m < MESSAGES_PER_CLIENT; m++) {
                            out.println("/msg burst " + idx + "-" + m);
                        }
                        return null;
                    };
                    futures.add(pool.submit(sender));
                }

                startGate.countDown();
                for (Future<Void> f : futures) {
                    f.get();
                }
                pool.shutdown();
                assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

                long deadline = System.currentTimeMillis() + 5000;
                while (System.currentTimeMillis() < deadline) {
                    int dbCount = countMessagesInDb();
                    boolean allReceived = receivedCounts.stream().allMatch(c -> c.get() >= TOTAL_EXPECTED);
                    if (dbCount >= TOTAL_EXPECTED && allReceived) {
                        break;
                    }
                    Thread.sleep(50);
                }

                assertEquals(TOTAL_EXPECTED, countMessagesInDb());
                for (int i = 0; i < CLIENT_COUNT; i++) {
                    assertEquals(TOTAL_EXPECTED, receivedCounts.get(i).get(),
                            "Client " + i + " expected " + TOTAL_EXPECTED + " messages");
                }
            });
        } finally {
            for (Socket s : sockets) {
                try {
                    s.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}
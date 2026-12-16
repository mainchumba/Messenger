package messenger.dao;

import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MessageDaoTest {

    private MessageDao messageDao;
    private UserDao userDao;
    private RoomDao roomDao;

    private User luka;
    private User nino;
    private Room general;

    @BeforeEach
    void setUp() throws Exception {
        Database.useDatabase("messenger_test");
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
        messageDao = new MessageDao();
        userDao = new UserDao();
        roomDao = new RoomDao();

        luka = userDao.register("luka", "1234");
        nino = userDao.register("nino", "1234");
        general = roomDao.getOrCreate("general");
    }

    @AfterEach
    void tearDown() {
        Database.useDatabase("messenger");
    }

    @Test
    void savesRoomMessageAndReadsRoomHistoryWithLimit() throws Exception {
        messageDao.saveRoomMessage(luka.getId(), luka.getUsername(), general.getId(), "first");
        messageDao.saveRoomMessage(nino.getId(), nino.getUsername(), general.getId(), "second");
        messageDao.saveRoomMessage(luka.getId(), luka.getUsername(), general.getId(), "third");

        List<Message> history = messageDao.getRoomHistory(general.getId(), 2);

        assertEquals(2, history.size());
        assertEquals("third", history.get(0).getText());
        assertEquals("luka", history.get(0).getSenderName());
        assertEquals(general.getId(), history.get(0).getRoomId());
        assertNull(history.get(0).getReceiverId());
        assertEquals("second", history.get(1).getText());
    }

    @Test
    void savesPrivateMessageAndReadsBidirectionalHistory() throws Exception {
        messageDao.savePrivateMessage(luka.getId(), luka.getUsername(), nino.getId(), "hi nino");
        messageDao.savePrivateMessage(nino.getId(), nino.getUsername(), luka.getId(), "hey luka");

        List<Message> lukaToNino = messageDao.getPrivateHistory(luka.getId(), nino.getId(), 10);
        List<Message> ninoToLuka = messageDao.getPrivateHistory(nino.getId(), luka.getId(), 10);

        assertEquals(2, lukaToNino.size());
        assertEquals(2, ninoToLuka.size());
        assertEquals("hey luka", lukaToNino.get(0).getText());
        assertEquals(luka.getId(), lukaToNino.get(0).getReceiverId());
        assertNull(lukaToNino.get(0).getRoomId());
    }
}
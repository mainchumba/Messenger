package messenger.dao;

import messenger.model.Room;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomDaoTest {

    private RoomDao roomDao;

    @BeforeEach
    void setUp() throws Exception {
        Database.useDatabase("messenger_test");
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
        roomDao = new RoomDao();
    }

    @AfterEach
    void tearDown() {
        Database.useDatabase("messenger");
    }

    @Test
    void generalRoomExistsByDefault() throws Exception {
        Room general = roomDao.findByName("general");
        assertNotNull(general);
        assertEquals("general", general.getName());
        assertTrue(general.getId() > 0);
    }

    @Test
    void getOrCreateIsIdempotentForSameRoomName() throws Exception {
        Room first = roomDao.getOrCreate("games");
        Room second = roomDao.getOrCreate("games");

        assertNotNull(first);
        assertNotNull(second);
        assertTrue(first.getId() > 0);
        assertEquals(first.getId(), second.getId());
        assertEquals("games", second.getName());
    }

    @Test
    void findByIdReturnsRoomOrNull() throws Exception {
        assertNull(roomDao.findById(-1));

        Room created = roomDao.getOrCreate("java");
        Room found = roomDao.findById(created.getId());

        assertNotNull(found);
        assertEquals("java", found.getName());
    }

    @Test
    void findAllReturnsRoomsSortedAlphabetically() throws Exception {
        roomDao.getOrCreate("zebra");
        roomDao.getOrCreate("alpha");

        List<Room> rooms = roomDao.findAll();
        List<String> names = rooms.stream().map(Room::getName).toList();

        assertEquals(List.of("alpha", "general", "zebra"), names);
    }
}
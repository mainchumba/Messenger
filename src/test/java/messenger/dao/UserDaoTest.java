package messenger.dao;

import messenger.exception.UsernameTakenException;
import messenger.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserDaoTest {

    private UserDao userDao;

    @BeforeEach
    void setUp() throws Exception {
        userDao = new UserDao();
        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM messages");
            stmt.executeUpdate("DELETE FROM users");
        }
    }

    @Test
    void registersAndFindsUserByUsernameAndId() throws Exception {
        User created = userDao.register("luka", "secret123");

        assertTrue(created.getId() > 0);
        assertEquals("luka", created.getUsername());
        assertEquals("secret123", created.getPassword());
        assertNotNull(created.getCreatedAt());

        User byUsername = userDao.findByUsername("luka");
        assertNotNull(byUsername);
        assertEquals(created.getId(), byUsername.getId());
        assertEquals("luka", byUsername.getUsername());
        assertEquals("secret123", byUsername.getPassword());
        assertNotNull(byUsername.getCreatedAt());

        User byId = userDao.findById(created.getId());
        assertNotNull(byId);
        assertEquals("luka", byId.getUsername());
    }

    @Test
    void throwsWhenRegisteringDuplicateUsername() throws Exception {
        userDao.register("nino", "pass1");

        assertThrows(UsernameTakenException.class, () -> userDao.register("nino", "pass2"));
    }

    @Test
    void returnsNullWhenUserDoesNotExist() throws Exception {
        assertNull(userDao.findByUsername("missing_user"));
        assertNull(userDao.findById(999999));
    }

    @Test
    void findAllReturnsUsersOrderedByUsernameAscending() throws Exception {
        userDao.register("zura", "p1");
        userDao.register("ana", "p2");
        userDao.register("giorgi", "p3");

        List<User> users = userDao.findAll();

        assertEquals(3, users.size());
        assertEquals("ana", users.get(0).getUsername());
        assertEquals("giorgi", users.get(1).getUsername());
        assertEquals("zura", users.get(2).getUsername());
    }
}
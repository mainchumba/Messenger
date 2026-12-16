package messenger.model;

import messenger.exception.InvalidCommandException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    @Test
    void userStoresFieldsCorrectly() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 17, 0);
        User user = new User(1, "alice", "pass123", now);

        assertEquals(1, user.getId());
        assertEquals("alice", user.getUsername());
        assertEquals("pass123", user.getPassword());
        assertEquals(now, user.getCreatedAt());
    }

    @Test
    void roomStoresFieldsCorrectly() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 17, 0);
        Room room = new Room(2, "general", now);

        assertEquals(2, room.getId());
        assertEquals("general", room.getName());
        assertEquals(now, room.getCreatedAt());
    }

    @Test
    void messageHandlesRoomAndPrivateFormatting() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 17, 0);

        Message roomMsg = new Message(10, 1, "alice", 2, null, "hello room", now);
        assertEquals(10, roomMsg.getId());
        assertEquals(1, roomMsg.getSenderId());
        assertEquals("alice", roomMsg.getSenderName());
        assertEquals(Integer.valueOf(2), roomMsg.getRoomId());
        assertNull(roomMsg.getReceiverId());
        assertEquals("hello room", roomMsg.getText());
        assertEquals(now, roomMsg.getSentAt());
        assertFalse(roomMsg.isPrivate());
        assertEquals("[alice]: hello room", roomMsg.format());

        Message pm = new Message(11, 1, "alice", null, 3, "secret hi", now);
        assertNull(pm.getRoomId());
        assertEquals(Integer.valueOf(3), pm.getReceiverId());
        assertTrue(pm.isPrivate());
        assertEquals("[PM from alice]: secret hi", pm.format());
    }

    @Test
    void invalidCommandExceptionPreservesMessage() {
        InvalidCommandException ex = new InvalidCommandException("bad command");
        assertEquals("bad command", ex.getMessage());
    }
}
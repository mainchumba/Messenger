package messenger.command;

import messenger.exception.InvalidCommandException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommandParserTest {

    private CommandParser parser;

    @BeforeEach
    void setUp() {
        parser = new CommandParser();
    }

    @Test
    void parsesValidCommandsAndCaseInsensitivity() throws InvalidCommandException {
        Command reg = parser.parse("register luka 1234");
        assertEquals("REGISTER", reg.getType());
        assertEquals("luka", reg.getArg(0));
        assertEquals("1234", reg.getArg(1));

        Command login = parser.parse("/LOGIN luka 1234");
        assertEquals("LOGIN", login.getType());
        assertEquals("luka", login.getArg(0));
        assertEquals("1234", login.getArg(1));

        Command join = parser.parse("join general");
        assertEquals("JOIN", join.getType());
        assertEquals("general", join.getArg(0));

        assertEquals("ROOMS", parser.parse("rooms").getType());
        assertEquals("USERS", parser.parse("users").getType());
        assertEquals("HISTORY", parser.parse("history").getType());
        assertEquals("QUIT", parser.parse("quit").getType());
    }

    @Test
    void preservesSpacesInMsgAndWhisper() throws InvalidCommandException {
        Command msg = parser.parse("MSG hello world from luka");
        assertEquals("MSG", msg.getType());
        assertEquals("hello world from luka", msg.getArg(0));

        Command pm = parser.parse("W nino hey there nino");
        assertEquals("PM", pm.getType());
        assertEquals("nino", pm.getArg(0));
        assertEquals("hey there nino", pm.getArg(1));
    }

    @Test
    void throwsOnInvalidInputsOrWrongArgCounts() {
        assertThrows(InvalidCommandException.class, () -> parser.parse(""));
        assertThrows(InvalidCommandException.class, () -> parser.parse("   "));
        assertThrows(InvalidCommandException.class, () -> parser.parse("BADCMD"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("REGISTER luka"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("LOGIN luka 1234 extra"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("JOIN"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("MSG"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("W nino"));
    }
}
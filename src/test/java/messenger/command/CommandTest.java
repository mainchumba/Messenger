package messenger.command;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandTest {

    @Test
    void storesFieldsAndSupportsSafeArgAccess() {
        List<String> args = new ArrayList<>();
        args.add("bob");
        args.add("hello there");

        Command cmd = new Command("PM", args, "/pm bob hello there");

        assertEquals("PM", cmd.getType());
        assertEquals(args, cmd.getArgs());
        assertEquals("/pm bob hello there", cmd.getRawText());
        assertEquals("bob", cmd.getArg(0));
        assertEquals("hello there", cmd.getArg(1));
        assertNull(cmd.getArg(-1));
        assertNull(cmd.getArg(2));
    }

    @Test
    void copyArgsReturnsIndependentListAndHandlesNullArgs() {
        List<String> original = new ArrayList<>();
        original.add("general");

        Command cmd = new Command("JOIN", original, "/join general");
        List<String> copied = cmd.copyArgs();
        copied.add("extra");

        assertEquals(List.of("general"), cmd.getArgs());
        assertEquals(List.of("general", "extra"), copied);

        Command nullArgsCmd = new Command("ROOMS", null, "/rooms");
        assertNotNull(nullArgsCmd.copyArgs());
        assertTrue(nullArgsCmd.copyArgs().isEmpty());
        assertNull(nullArgsCmd.getArg(0));
    }
}
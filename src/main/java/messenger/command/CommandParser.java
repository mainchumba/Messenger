package messenger.command;

import messenger.exception.InvalidCommandException;

import java.util.ArrayList;
import java.util.List;

public class CommandParser {

    public Command parse(String line) throws InvalidCommandException {
        String trimmed;
        String[] parts;
        String rawType;
        String type;
        List<String> args;
        String msgText;
        String pmText;
        int idx;

        if (line == null) {
            throw new InvalidCommandException("Command cannot be null.");
        }

        trimmed = line.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidCommandException("Command cannot be empty.");
        }

        parts = trimmed.split("\\s+");
        rawType = parts[0].toUpperCase();
        args = new ArrayList<>();

        if (rawType.equals("/REGISTER") || rawType.equals("REGISTER")) {
            type = "REGISTER";
            requireArgCount(parts, 3, "Usage: /register <username> <password>");
            args.add(parts[1]);
            args.add(parts[2]);
            return new Command(type, args, line);
        }

        if (rawType.equals("/LOGIN") || rawType.equals("LOGIN")) {
            type = "LOGIN";
            requireArgCount(parts, 3, "Usage: /login <username> <password>");
            args.add(parts[1]);
            args.add(parts[2]);
            return new Command(type, args, line);
        }

        if (rawType.equals("/JOIN") || rawType.equals("JOIN")) {
            type = "JOIN";
            requireArgCount(parts, 2, "Usage: /join <room>");
            args.add(parts[1]);
            return new Command(type, args, line);
        }

        if (rawType.equals("/MSG") || rawType.equals("MSG") || rawType.equals("/SAY") || rawType.equals("SAY")) {
            type = "MSG";
            if (parts.length < 2) {
                throw new InvalidCommandException("Usage: /msg <message>");
            }
            msgText = joinTokensFrom(parts, 1);
            args.add(msgText);
            return new Command(type, args, line);
        }

        if (rawType.equals("/PM") || rawType.equals("PM") || rawType.equals("/WHISPER") || rawType.equals("WHISPER")) {
            type = "PM";
            if (parts.length < 3) {
                throw new InvalidCommandException("Usage: /pm <username> <message>");
            }
            pmText = joinTokensFrom(parts, 2);
            args.add(parts[1]);
            args.add(pmText);
            return new Command(type, args, line);
        }

        if (rawType.equals("/ROOMS") || rawType.equals("ROOMS")) {
            type = "ROOMS";
            return new Command(type, args, line);
        }

        if (rawType.equals("/HISTORY") || rawType.equals("HISTORY")) {
            type = "HISTORY";
            if (parts.length >= 2) {
                args.add(parts[1]);
            }
            return new Command(type, args, line);
        }

        if (rawType.equals("/QUIT") || rawType.equals("QUIT") || rawType.equals("/EXIT") || rawType.equals("EXIT")) {
            type = "QUIT";
            return new Command(type, args, line);
        }

        idx = 0;
        if (idx == 0) {
            throw new InvalidCommandException("Unknown command: " + parts[0]);
        }
        return null;
    }

    private void requireArgCount(String[] parts, int expectedLength, String usage) throws InvalidCommandException {
        if (parts.length != expectedLength) {
            throw new InvalidCommandException(usage);
        }
    }

    private String joinTokensFrom(String[] tokens, int startIndex) {
        StringBuilder sb;
        int i;

        sb = new StringBuilder();
        i = startIndex;
        while (i < tokens.length) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(tokens[i]);
            i += 1;
        }
        return sb.toString();
    }
}
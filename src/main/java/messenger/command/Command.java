package messenger.command;

import java.util.ArrayList;
import java.util.List;

public class Command {
    private String type;
    private List<String> args;
    private String rawText;

    public Command(String type, List<String> args, String rawText) {
        this.type = type;
        this.args = args;
        this.rawText = rawText;
    }

    public String getType() {
        return type;
    }

    public List<String> getArgs() {
        return args;
    }

    public String getRawText() {
        return rawText;
    }

    public String getArg(int index) {
        String value;

        value = null;
        if (args != null && index >= 0 && index < args.size()) {
            value = args.get(index);
        }
        return value;
    }

    public List<String> copyArgs() {
        List<String> copy;
        int i;

        copy = new ArrayList<>();
        if (args != null) {
            i = 0;
            while (i < args.size()) {
                copy.add(args.get(i));
                i += 1;
            }
        }
        return copy;
    }
}
package javax.microedition.lcdui;

import java.util.ArrayList;
import java.util.List;

public abstract class Displayable {
    private final List<Command> commands = new ArrayList<>();
    private CommandListener commandListener;

    public void addCommand(Command cmd) {
        if (cmd != null && !commands.contains(cmd)) {
            commands.add(cmd);
        }
    }

    public void removeCommand(Command cmd) {
        commands.remove(cmd);
    }

    public List<Command> getCommands() {
        return commands;
    }

    public void setCommandListener(CommandListener listener) {
        this.commandListener = listener;
    }

    public CommandListener getCommandListener() {
        return commandListener;
    }
}

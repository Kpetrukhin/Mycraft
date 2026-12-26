package javax.microedition.lcdui;

public class TextBox extends Displayable {
    private String title;
    private String text;
    private int maxSize;
    private int constraints;

    public TextBox(String title, String text, int maxSize, int constraints) {
        this.title = title != null ? title : "";
        this.text = text != null ? text : "";
        this.maxSize = maxSize > 0 ? maxSize : 256;
        this.constraints = constraints;
    }

    public String getTitle() { return title; }
    public String getString() { return text; }
    public void setString(String s) {
        String val = s != null ? s : "";
        if (val.length() > maxSize) val = val.substring(0, maxSize);
        this.text = val;
    }
    public int getMaxSize() { return maxSize; }
    public int getConstraints() { return constraints; }

    public void submitCommand(int commandType) {
        CommandListener listener = getCommandListener();
        if (listener == null) return;
        for (Command cmd : getCommands()) {
            if (cmd.getCommandType() == commandType) {
                listener.commandAction(cmd, this);
                return;
            }
        }
    }
}

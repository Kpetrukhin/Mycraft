import javax.microedition.midlet.MIDlet;
import javax.microedition.lcdui.*;

public class MainMidlet extends MIDlet implements CommandListener {
    private GameCanvas canvas;
    private TextBox activeBox;
    private Command cmdOk = new Command("OK", Command.OK, 1);
    private Command cmdCancel = new Command(MenuUI.isEn() ? "Cancel" : "Отмена", Command.CANCEL, 2);
    private boolean cmdCancelEn = MenuUI.isEn();
    private int inputTarget = 0;

    public void startApp() {
        if (canvas == null) {
            canvas = new GameCanvas(this);
            Display.getDisplay(this).setCurrent(canvas);
            new Thread(canvas).start();
        }
    }

    public void openInput(String title, String initial, int maxLen, boolean numeric, int target) {
        this.inputTarget = target;
        if (!MenuUI.SINGLE_LANG && cmdCancelEn != MenuUI.isEn()) {
            cmdCancelEn = MenuUI.isEn();
            cmdCancel = new Command(cmdCancelEn ? "Cancel" : "Отмена", Command.CANCEL, 2);
        }
        int mode = numeric ? TextField.NUMERIC : TextField.ANY;
        activeBox = new TextBox(title, initial, maxLen, mode);
        activeBox.addCommand(cmdOk);
        activeBox.addCommand(cmdCancel);
        activeBox.setCommandListener(this);
        Display.getDisplay(this).setCurrent(activeBox);
    }

    public void commandAction(Command c, Displayable d) {
        if (c == cmdOk && activeBox != null && canvas != null) {
            canvas.onTextResult(inputTarget, activeBox.getString());
        }
        if (canvas != null) {
            Display.getDisplay(this).setCurrent(canvas);
        }
        activeBox = null;
    }

    public void pauseApp() {}

    public void destroyApp(boolean unconditional) {
        if (canvas != null) {
            canvas.saveWorldState();
            canvas.running = false;
        }
        notifyDestroyed();
    }
}
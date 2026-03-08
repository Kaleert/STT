package pro.kaleert.stt;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.KeyEvent;

public final class TextOutputService {
    public void insert(String text, AppConfig.OutputMode outputMode) {
        if (outputMode == AppConfig.OutputMode.DISABLED || text.isBlank()) {
            return;
        }

        try {
            if (outputMode == AppConfig.OutputMode.AUTO) {
                paste(text, AppConfig.OutputMode.CTRL_V);
                return;
            }
            paste(text, outputMode);
        } catch (AWTException exception) {
            throw new IllegalStateException("Cannot inject text into the active input field", exception);
        }
    }

    public void paste(String text, AppConfig.OutputMode outputMode) throws AWTException {
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        Transferable previous = clipboard.getContents(null);
        clipboard.setContents(new StringSelection(text), null);

        Robot robot = new Robot();
        robot.setAutoDelay(20);
        if (outputMode == AppConfig.OutputMode.CTRL_SHIFT_V) {
            press(robot, KeyEvent.VK_CONTROL, KeyEvent.VK_SHIFT, KeyEvent.VK_V);
        } else {
            press(robot, KeyEvent.VK_CONTROL, KeyEvent.VK_V);
        }

        if (previous != null) {
            Thread.ofPlatform().name("clipboard-restore").start(() -> {
                try {
                    Thread.sleep(800);
                    clipboard.setContents(previous, null);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                } catch (IllegalStateException ignored) {
                }
            });
        }
    }

    private void press(Robot robot, int... keys) {
        for (int key : keys) {
            robot.keyPress(key);
        }
        for (int index = keys.length - 1; index >= 0; index--) {
            robot.keyRelease(keys[index]);
        }
    }
}

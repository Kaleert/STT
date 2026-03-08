package pro.kaleert.stt;

import java.io.IOException;

public final class DesktopNotifier {
    public void info(String title, String body) {
        notify("low", title, body);
    }

    public void error(String title, String body) {
        notify("normal", title, body);
    }

    private void notify(String urgency, String title, String body) {
        try {
            new ProcessBuilder("notify-send", "-u", urgency, "-a", "pro.kaleert.stt", title, body)
                    .redirectErrorStream(true)
                    .start();
        } catch (IOException ignored) {
        }
    }
}

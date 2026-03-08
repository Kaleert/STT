package pro.kaleert.stt;

import com.github.kwhat.jnativehook.NativeHookException;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;

public final class DaemonApp {
    private final ConfigManager configManager = new ConfigManager();

    public void run(boolean initialToggle) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("GUI session is required. Run the app inside X11 or XWayland.");
        }
        AppConfig config = configManager.load();
        try (SingleInstanceGuard ignored = requireSingleInstance();
             DictationController controller = new DictationController(configManager, config);
             DaemonServer daemonServer = new DaemonServer(command -> SwingUtilities.invokeLater(() -> handleCommand(controller, command)))) {
            GlobalHotkeyManager hotkeyManager = startHotkeyManager(config, controller);
            daemonServer.start();
            if (initialToggle) {
                SwingUtilities.invokeLater(controller::toggle);
            } else {
                controller.initialShow();
            }
            try (hotkeyManager) {
                new CountDownLatch(1).await();
            }
        }
    }

    private SingleInstanceGuard requireSingleInstance() throws IOException {
        SingleInstanceGuard guard = SingleInstanceGuard.tryAcquire();
        if (guard == null) {
            throw new IllegalStateException("Daemon is already running.");
        }
        return guard;
    }

    private GlobalHotkeyManager startHotkeyManager(AppConfig config, DictationController controller) throws IOException {
        String desktop = System.getenv("XDG_CURRENT_DESKTOP");
        boolean isKde = desktop != null && desktop.toLowerCase().contains("kde");
        try {
            GlobalHotkeyManager manager = new GlobalHotkeyManager(
                    config.hotkey(),
                    () -> SwingUtilities.invokeLater(controller::toggle),
                    () -> SwingUtilities.invokeLater(controller::handleEnterKey),
                    () -> SwingUtilities.invokeLater(controller::cancelCurrentAction)
            );
            manager.start();
            return manager;
        } catch (NativeHookException | RuntimeException exception) {
            if (isKde) {
                // On KDE we prefer kglobalaccel shortcuts; if native hook fails, don't fail startup.
                return null;
            }
            throw new IOException("Global hotkey hook failed: " + exception.getMessage(), exception);
        }
    }

    private void handleCommand(DictationController controller, String command) {
        switch (command) {
            case "toggle" -> controller.toggle();
            case "stop" -> controller.handleEnterKey();
            case "cancel" -> controller.cancelCurrentAction();
            default -> {
            }
        }
    }
}

package pro.kaleert.stt;

import java.io.IOException;
import java.util.Map;

public final class App {
    private final ConfigManager configManager = new ConfigManager();

    public static void main(String[] args) throws Exception {
        new App().run(args);
    }

    private void run(String[] args) throws Exception {
        if (args.length == 0 || "help".equalsIgnoreCase(args[0]) || "--help".equalsIgnoreCase(args[0])) {
            System.out.println(HelpPrinter.text());
            return;
        }

        String command = args[0];
        switch (command) {
            case "daemon" -> new DaemonApp().run(false);
            case "toggle" -> runToggle();
            case "stop" -> runCommand("stop");
            case "cancel" -> runCommand("cancel");
            case "install-kde-shortcuts" -> runInstallKdeShortcuts();
            case "config" -> handleConfig(args);
            default -> throw new IllegalArgumentException("Unknown command: " + command + "\n\n" + HelpPrinter.text());
        }
    }

    private void runToggle() throws Exception {
        if (DaemonServer.sendCommand("toggle")) {
            return;
        }
        new DaemonApp().run(true);
    }

    private void runCommand(String command) {
        DaemonServer.sendCommand(command);
    }

    private void runInstallKdeShortcuts() throws Exception {
        AppConfig config = configManager.load();
        new KdeShortcutInstaller().install(config);
        System.out.println("Installed KDE shortcuts: " + config.hotkey() + " for toggle, Ctrl+Shift+H for cancel");
    }

    private void handleConfig(String[] args) throws IOException {
        if (args.length < 2) {
            throw new IllegalArgumentException("Missing config subcommand.");
        }

        AppConfig config = configManager.load();
        switch (args[1]) {
            case "show" -> printConfig(config);
            case "set" -> {
                if (args.length < 4) {
                    throw new IllegalArgumentException("Usage: config set <key> <value>");
                }
                AppConfig updated = config.withValue(args[2], joinArgs(args, 3));
                configManager.save(updated);
                printConfig(updated);
            }
            case "reset" -> {
                if (args.length < 3) {
                    throw new IllegalArgumentException("Usage: config reset <key>");
                }
                AppConfig updated = config.resetValue(args[2]);
                configManager.save(updated);
                printConfig(updated);
            }
            default -> throw new IllegalArgumentException("Unknown config subcommand: " + args[1]);
        }
    }

    private void printConfig(AppConfig config) {
        for (Map.Entry<String, String> entry : config.asDisplayMap().entrySet()) {
            System.out.println(entry.getKey() + "=" + entry.getValue());
        }
    }

    private String joinArgs(String[] args, int startIndex) {
        StringBuilder builder = new StringBuilder();
        for (int index = startIndex; index < args.length; index++) {
            if (index > startIndex) {
                builder.append(' ');
            }
            builder.append(args[index]);
        }
        return builder.toString();
    }
}

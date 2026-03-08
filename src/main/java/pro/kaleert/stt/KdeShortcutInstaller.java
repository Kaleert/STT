package pro.kaleert.stt;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class KdeShortcutInstaller {
    public void install(AppConfig config) throws IOException, InterruptedException {
        Path applicationsDir = Paths.get(System.getProperty("user.home"), ".local", "share", "applications");
        Files.createDirectories(applicationsDir);

        Path toggleDesktop = applicationsDir.resolve("pro.kaleert.stt-toggle.desktop");
        Path cancelDesktop = applicationsDir.resolve("pro.kaleert.stt-cancel.desktop");

        Files.writeString(toggleDesktop, desktopFile("STT Toggle", "Start or stop STT dictation", scriptPath() + " toggle", config.hotkey()));
        Files.writeString(cancelDesktop, desktopFile("STT Cancel", "Cancel pending STT dictation", scriptPath() + " cancel", "Ctrl+Shift+H"));

        run("kbuildsycoca6");
        try {
            run("kquitapp6", "kglobalaccel");
        } catch (IOException ignored) {
        }
        new ProcessBuilder("/usr/lib/kglobalacceld")
                .redirectErrorStream(true)
                .start();
    }

    private String desktopFile(String name, String comment, String exec, String shortcut) {
        return """
                [Desktop Entry]
                Type=Application
                Version=1.0
                Name=%s
                Comment=%s
                Exec=%s
                X-KDE-Shortcuts=%s
                Terminal=false
                NoDisplay=true
                StartupNotify=false
                """.formatted(name, comment, exec, shortcut);
    }

    private String scriptPath() {
        return Paths.get(System.getProperty("user.dir"), "stt").toAbsolutePath().toString();
    }

    private void run(String... command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command)
                .redirectErrorStream(true)
                .start();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IOException("Command failed: " + String.join(" ", command));
        }
    }
}

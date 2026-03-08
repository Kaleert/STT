package pro.kaleert.stt;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ConfigManager {
    public AppConfig load() throws IOException {
        Path path = AppConfig.configPath();
        if (!Files.exists(path)) {
            return AppConfig.defaults();
        }

        Properties properties = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            properties.load(inputStream);
        }
        return AppConfig.fromProperties(properties);
    }

    public AppConfig save(AppConfig config) throws IOException {
        Files.createDirectories(AppConfig.configDir());
        Properties properties = config.toProperties();
        try (OutputStream outputStream = Files.newOutputStream(AppConfig.configPath())) {
            properties.store(outputStream, "pro.kaleert.stt");
        }
        return config;
    }

    public AppConfig updatePosition(int x, int y) throws IOException {
        AppConfig current = load();
        AppConfig updated = current.withValue("windowX", Integer.toString(x))
                .withValue("windowY", Integer.toString(y));
        return save(updated);
    }
}

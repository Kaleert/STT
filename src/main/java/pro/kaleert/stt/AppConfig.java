package pro.kaleert.stt;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public record AppConfig(
        String accountId,
        String apiToken,
        String model,
        String language,
        String prompt,
        String hotkey,
        OutputMode outputMode,
        boolean followLayoutLanguage,
        int sampleRate,
        int windowX,
        int windowY
) {
    public static final String DEFAULT_MODEL = "@cf/openai/whisper-large-v3-turbo";
    public static final String DEFAULT_LANGUAGE = "ru";
    public static final String DEFAULT_HOTKEY = "Control+H";
    public static final int DEFAULT_SAMPLE_RATE = 16_000;
    public static final int DEFAULT_WINDOW_X = 120;
    public static final int DEFAULT_WINDOW_Y = 120;
    public static final String DEFAULT_PROMPT = "";

    public static AppConfig defaults() {
        return new AppConfig(
                "",
                "",
                DEFAULT_MODEL,
                DEFAULT_LANGUAGE,
                DEFAULT_PROMPT,
                DEFAULT_HOTKEY,
                OutputMode.AUTO,
                true,
                DEFAULT_SAMPLE_RATE,
                DEFAULT_WINDOW_X,
                DEFAULT_WINDOW_Y
        );
    }

    public static AppConfig fromProperties(Properties properties) {
        AppConfig defaults = defaults();
        return new AppConfig(
                properties.getProperty("accountId", defaults.accountId()),
                properties.getProperty("apiToken", defaults.apiToken()),
                properties.getProperty("model", defaults.model()),
                properties.getProperty("language", defaults.language()),
                properties.getProperty("prompt", defaults.prompt()),
                properties.getProperty("hotkey", defaults.hotkey()),
                OutputMode.fromValue(properties.getProperty(
                        "outputMode",
                        properties.getProperty("pasteMode", defaults.outputMode().value())
                )),
                parseBoolean(properties.getProperty("followLayoutLanguage"), defaults.followLayoutLanguage()),
                parseInt(properties.getProperty("sampleRate"), defaults.sampleRate()),
                parseInt(properties.getProperty("windowX"), defaults.windowX()),
                parseInt(properties.getProperty("windowY"), defaults.windowY())
        );
    }

    public Properties toProperties() {
        Properties properties = new Properties();
        properties.setProperty("accountId", accountId);
        properties.setProperty("apiToken", apiToken);
        properties.setProperty("model", model);
        properties.setProperty("language", language);
        properties.setProperty("prompt", prompt);
        properties.setProperty("hotkey", hotkey);
        properties.setProperty("outputMode", outputMode.value());
        properties.setProperty("followLayoutLanguage", Boolean.toString(followLayoutLanguage));
        properties.setProperty("sampleRate", Integer.toString(sampleRate));
        properties.setProperty("windowX", Integer.toString(windowX));
        properties.setProperty("windowY", Integer.toString(windowY));
        return properties;
    }

    public Map<String, String> asDisplayMap() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("configPath", configPath().toString());
        values.put("accountId", accountId);
        values.put("apiToken", apiToken.isBlank() ? "" : mask(apiToken));
        values.put("model", model);
        values.put("language", language);
        values.put("prompt", prompt);
        values.put("hotkey", hotkey);
        values.put("outputMode", outputMode.value());
        values.put("followLayoutLanguage", Boolean.toString(followLayoutLanguage));
        values.put("sampleRate", Integer.toString(sampleRate));
        values.put("windowX", Integer.toString(windowX));
        values.put("windowY", Integer.toString(windowY));
        return values;
    }

    public AppConfig withValue(String key, String value) {
        return switch (key) {
            case "accountId" -> new AppConfig(value, apiToken, model, language, prompt, hotkey, outputMode, followLayoutLanguage, sampleRate, windowX, windowY);
            case "apiToken" -> new AppConfig(accountId, value, model, language, prompt, hotkey, outputMode, followLayoutLanguage, sampleRate, windowX, windowY);
            case "model" -> new AppConfig(accountId, apiToken, value, language, prompt, hotkey, outputMode, followLayoutLanguage, sampleRate, windowX, windowY);
            case "language" -> new AppConfig(accountId, apiToken, model, value, prompt, hotkey, outputMode, followLayoutLanguage, sampleRate, windowX, windowY);
            case "prompt" -> new AppConfig(accountId, apiToken, model, language, value, hotkey, outputMode, followLayoutLanguage, sampleRate, windowX, windowY);
            case "hotkey" -> new AppConfig(accountId, apiToken, model, language, prompt, value, outputMode, followLayoutLanguage, sampleRate, windowX, windowY);
            case "pasteMode", "outputMode" -> new AppConfig(accountId, apiToken, model, language, prompt, hotkey, OutputMode.fromValue(value), followLayoutLanguage, sampleRate, windowX, windowY);
            case "followLayoutLanguage" -> new AppConfig(accountId, apiToken, model, language, prompt, hotkey, outputMode, parseBoolean(value), sampleRate, windowX, windowY);
            case "sampleRate" -> new AppConfig(accountId, apiToken, model, language, prompt, hotkey, outputMode, followLayoutLanguage, positiveInt("sampleRate", value), windowX, windowY);
            case "windowX" -> new AppConfig(accountId, apiToken, model, language, prompt, hotkey, outputMode, followLayoutLanguage, sampleRate, parseInteger("windowX", value), windowY);
            case "windowY" -> new AppConfig(accountId, apiToken, model, language, prompt, hotkey, outputMode, followLayoutLanguage, sampleRate, windowX, parseInteger("windowY", value));
            default -> throw new IllegalArgumentException("Unknown config key: " + key);
        };
    }

    public AppConfig resetValue(String key) {
        AppConfig defaults = defaults();
        return switch (key) {
            case "accountId" -> withValue(key, defaults.accountId());
            case "apiToken" -> withValue(key, defaults.apiToken());
            case "model" -> withValue(key, defaults.model());
            case "language" -> withValue(key, defaults.language());
            case "prompt" -> withValue(key, defaults.prompt());
            case "hotkey" -> withValue(key, defaults.hotkey());
            case "pasteMode", "outputMode" -> withValue(key, defaults.outputMode().value());
            case "followLayoutLanguage" -> withValue(key, Boolean.toString(defaults.followLayoutLanguage()));
            case "sampleRate" -> withValue(key, Integer.toString(defaults.sampleRate()));
            case "windowX" -> withValue(key, Integer.toString(defaults.windowX()));
            case "windowY" -> withValue(key, Integer.toString(defaults.windowY()));
            default -> throw new IllegalArgumentException("Unknown config key: " + key);
        };
    }

    public void validateForTranscription() {
        if (accountId.isBlank()) {
            throw new IllegalStateException("Set accountId via CLI before starting dictation.");
        }
        if (apiToken.isBlank()) {
            throw new IllegalStateException("Set apiToken via CLI before starting dictation.");
        }
    }

    public static Path configDir() {
        String xdgConfigHome = System.getenv("XDG_CONFIG_HOME");
        if (xdgConfigHome != null && !xdgConfigHome.isBlank()) {
            return Paths.get(xdgConfigHome, "pro.kaleert.stt");
        }
        return Paths.get(System.getProperty("user.home"), ".config", "pro.kaleert.stt");
    }

    public static Path configPath() {
        return configDir().resolve("config.properties");
    }

    public static Path socketPath() {
        return configDir().resolve("control.sock");
    }

    public static Path lockPath() {
        return configDir().resolve("daemon.lock");
    }

    private static String mask(String value) {
        if (value.length() <= 8) {
            return "********";
        }
        return value.substring(0, 4) + "..." + value.substring(value.length() - 4);
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static boolean parseBoolean(String value, boolean fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return parseBoolean(value);
    }

    private static boolean parseBoolean(String value) {
        return switch (value.trim().toLowerCase()) {
            case "true", "1", "yes", "on" -> true;
            case "false", "0", "no", "off" -> false;
            default -> throw new IllegalArgumentException("Boolean value expected: " + value);
        };
    }

    private static int positiveInt(String key, String value) {
        int parsed = parseInteger(key, value);
        if (parsed <= 0) {
            throw new IllegalArgumentException(key + " must be > 0");
        }
        return parsed;
    }

    private static int parseInteger(String key, String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " must be an integer", exception);
        }
    }

    public enum OutputMode {
        AUTO("AUTO"),
        CTRL_V("CTRL_V"),
        CTRL_SHIFT_V("CTRL_SHIFT_V"),
        DISABLED("DISABLED");

        private final String value;

        OutputMode(String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }

        public static OutputMode fromValue(String value) {
            for (OutputMode mode : values()) {
                if (mode.value.equalsIgnoreCase(value)) {
                    return mode;
                }
            }
            throw new IllegalArgumentException("Unknown outputMode: " + value);
        }
    }
}

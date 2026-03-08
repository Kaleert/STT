package pro.kaleert.stt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LayoutLanguageResolver {
    private static final Pattern INDEX_PATTERN = Pattern.compile("(\\d+)");
    private static final Pattern LAYOUT_PATTERN = Pattern.compile("\"([a-zA-Z_]+)\"");

    public String resolve(AppConfig config) {
        if (!config.followLayoutLanguage()) {
            return config.language();
        }
        try {
            String desktop = System.getenv("XDG_CURRENT_DESKTOP");
            if (desktop != null && desktop.toLowerCase(Locale.ROOT).contains("kde")) {
                String layout = resolveKdeLayout();
                if (layout != null) {
                    return mapLayoutToLanguage(layout, config.language());
                }
            }
        } catch (Exception ignored) {
        }
        return config.language();
    }

    private String resolveKdeLayout() throws IOException, InterruptedException {
        int index = parseIndex(run("qdbus6", "org.kde.keyboard", "/Layouts", "org.kde.KeyboardLayouts.getLayout"));
        List<String> layouts = parseLayouts(run("qdbus6", "--literal", "org.kde.keyboard", "/Layouts", "org.kde.KeyboardLayouts.getLayoutsList"));
        if (index < 0 || index >= layouts.size()) {
            return null;
        }
        return layouts.get(index);
    }

    private int parseIndex(String value) {
        Matcher matcher = INDEX_PATTERN.matcher(value);
        if (!matcher.find()) {
            return -1;
        }
        return Integer.parseInt(matcher.group(1));
    }

    private List<String> parseLayouts(String value) {
        Matcher matcher = LAYOUT_PATTERN.matcher(value);
        List<String> entries = new ArrayList<>();
        while (matcher.find()) {
            entries.add(matcher.group(1));
        }

        List<String> layouts = new ArrayList<>();
        for (int index = 0; index < entries.size(); index += 3) {
            layouts.add(entries.get(index));
        }
        return layouts;
    }

    private String mapLayoutToLanguage(String layout, String fallback) {
        String normalized = layout.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "us", "gb" -> "en";
            case "ru" -> "ru";
            case "ua", "uk" -> "uk";
            case "de" -> "de";
            case "fr" -> "fr";
            case "es" -> "es";
            case "it" -> "it";
            case "pt", "br" -> "pt";
            case "tr" -> "tr";
            case "pl" -> "pl";
            case "cz", "cs" -> "cs";
            case "sk" -> "sk";
            case "fi" -> "fi";
            case "se", "sv" -> "sv";
            case "nl" -> "nl";
            default -> normalized.length() == 2 ? normalized : fallback;
        };
    }

    private String run(String... command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command)
                .redirectErrorStream(true)
                .start();
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
            }
        }
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IOException("Command failed: " + String.join(" ", command));
        }
        return output.toString();
    }
}

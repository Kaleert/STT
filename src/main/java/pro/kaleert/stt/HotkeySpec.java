package pro.kaleert.stt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record HotkeySpec(List<String> modifiers, String key) {
    public static HotkeySpec parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Hotkey is empty");
        }

        String[] tokens = value.split("\\+");
        if (tokens.length < 2) {
            throw new IllegalArgumentException("Hotkey must contain modifiers and a key, for example Control+Alt+Space");
        }

        List<String> modifiers = new ArrayList<>();
        for (int index = 0; index < tokens.length - 1; index++) {
            modifiers.add(normalize(tokens[index]));
        }
        return new HotkeySpec(modifiers, normalize(tokens[tokens.length - 1]));
    }

    private static String normalize(String value) {
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Empty hotkey token");
        }
        String lower = normalized.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "ctrl" -> "Control";
            case "control" -> "Control";
            case "alt" -> "Alt";
            case "meta", "super", "win", "mod4" -> "Meta";
            case "shift" -> "Shift";
            case "space" -> "space";
            case "enter", "return" -> "Return";
            case "esc", "escape" -> "Escape";
            default -> normalized.length() == 1 ? normalized.toLowerCase(Locale.ROOT) : normalized;
        };
    }
}

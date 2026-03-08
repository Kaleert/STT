package pro.kaleert.stt;

public final class HelpPrinter {
    private HelpPrinter() {
    }

    public static String text() {
        return """
                pro.kaleert.stt

                Usage:
                  ./stt daemon
                  ./stt toggle
                  ./stt cancel
                  ./stt install-kde-shortcuts
                  ./stt config show
                  ./stt config set accountId <value>
                  ./stt config set apiToken <value>
                  ./stt config reset hotkey
                  ./stt help

                Commands:
                  daemon                Start background daemon.
                  toggle                Toggle dictation. If daemon is not running, starts it and begins recording.
                  cancel                Cancel active recording or pending insertion.
                  install-kde-shortcuts Install KDE-native shortcuts to avoid leaking hotkeys into apps.
                  config show           Print current config.
                  config set K V        Update one config value. Remaining args are joined with spaces.
                  config reset K        Reset one config value to default.
                  help                  Show this help.

                Config keys:
                  accountId             Cloudflare account id.
                  apiToken              Cloudflare API token with Workers AI access.
                  model                 Workers AI model, default @cf/openai/whisper-large-v3-turbo.
                  language              Whisper language code, default ru.
                  prompt                Optional prompt for recognition context.
                  hotkey                Global combo, default Control+H.
                  outputMode            AUTO, CTRL_V, CTRL_SHIFT_V or DISABLED.
                  followLayoutLanguage  true/false, default true on KDE.
                  sampleRate            Microphone sample rate, default 16000.
                  windowX               Floating window X position.
                  windowY               Floating window Y position.

                Notes:
                  - On KDE, install native shortcuts so hotkeys do not leak into Telegram or search fields.
                  - Recommended KDE shortcuts: toggle on Control+H, cancel on Control+Shift+H.
                  - On KDE, the STT language follows the active keyboard layout by default.
                  - The capture UI stays hidden during recording to preserve focus and selection.
                """;
    }
}

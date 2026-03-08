package pro.kaleert.stt;

import javax.sound.sampled.LineUnavailableException;
import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicLong;

public final class DictationController implements AutoCloseable {
    private final ConfigManager configManager;
    private final CloudflareWorkersAiClient client;
    private final TextOutputService textOutputService;
    private final LayoutLanguageResolver layoutLanguageResolver;
    private final FloatingWindow window;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicReference<State> state = new AtomicReference<>(State.IDLE);
    private final AtomicReference<AudioRecorder.RecordingSession> recordingSession = new AtomicReference<>();
    private final AtomicLong sessionToken = new AtomicLong();
    private volatile AppConfig config;
    private volatile String activeLanguage;
    private volatile Future<?> inFlightTask;

    public DictationController(ConfigManager configManager, AppConfig config) {
        this.configManager = Objects.requireNonNull(configManager);
        this.config = Objects.requireNonNull(config);
        this.client = new CloudflareWorkersAiClient();
        this.textOutputService = new TextOutputService();
        this.layoutLanguageResolver = new LayoutLanguageResolver();
        this.window = new FloatingWindow(this::saveWindowPosition);
        this.window.setHideAction(this::hideWindow);
        // when the floating window is focused, consume Ctrl+H/Ctrl+Shift+H/Ctrl+Alt+H
        this.window.setShortcutHandler(this::toggle);
        this.activeLanguage = layoutLanguageResolver.resolve(config);
    }

    public void initialShow() {
        config = reloadConfig();
        activeLanguage = layoutLanguageResolver.resolve(config);
        window.hide();
        // show initial idle window instead of desktop notification
        window.showIdle(config.windowX(), config.windowY(), activeLanguage);
    }

    public void toggle() {
        State current = state.get();
        if (current == State.IDLE) {
            startRecording();
            return;
        }
        if (current == State.RECORDING) {
            stopRecordingAndTranscribe();
            return;
        }
        if (window.isVisible()) {
            hideWindow();
        }
    }

    public void hideWindow() {
        if (state.get() == State.RECORDING) {
            stopRecordingAndTranscribe();
            return;
        }
        window.hide();
    }

    public void handleEnterKey() {
        State current = state.get();
        if (current == State.RECORDING) {
            stopRecordingAndTranscribe();
            return;
        }
        if (current == State.IDLE && window.isVisible()) {
            window.hide();
        }
    }

    public void cancelCurrentAction() {
        long cancelledToken = sessionToken.incrementAndGet();
        State current = state.get();
        if (current == State.RECORDING) {
            AudioRecorder.RecordingSession session = recordingSession.getAndSet(null);
            if (session != null) {
                session.close();
            }
            state.set(State.IDLE);
            showCancelledAndHide();
            return;
        }
        if (current == State.PROCESSING) {
            Future<?> task = inFlightTask;
            if (task != null) {
                task.cancel(true);
            }
            state.set(State.IDLE);
            showCancelledAndHide();
            return;
        }
        if (current == State.IDLE && window.isVisible()) {
            // if nothing was recording/processing, just hide the window silently
            window.hide();
        }
    }

    @Override
    public void close() {
        AudioRecorder.RecordingSession session = recordingSession.getAndSet(null);
        if (session != null) {
            session.close();
        }
        Future<?> task = inFlightTask;
        if (task != null) {
            task.cancel(true);
        }
        executor.shutdownNow();
    }

    private void startRecording() {
        try {
            config = reloadConfig();
            config.validateForTranscription();
            activeLanguage = layoutLanguageResolver.resolve(config);
            AudioRecorder recorder = new AudioRecorder(config.sampleRate());
            AudioRecorder.RecordingSession session = recorder.start();
            recordingSession.set(session);
            sessionToken.incrementAndGet();
            state.set(State.RECORDING);
            // show persistent recording window (do not use desktop notifications)
            window.showRecording(config.windowX(), config.windowY(), activeLanguage, this::stopRecordingAndTranscribe, this::cancelCurrentAction);
        } catch (LineUnavailableException exception) {
            fail("Микрофон недоступен: " + exception.getMessage());
        } catch (IllegalStateException exception) {
            fail(exception.getMessage());
        }
    }

    private void stopRecordingAndTranscribe() {
        if (!state.compareAndSet(State.RECORDING, State.PROCESSING)) {
            return;
        }
        AudioRecorder.RecordingSession session = recordingSession.getAndSet(null);
        if (session == null) {
            state.set(State.IDLE);
            return;
        }

        long token = sessionToken.get();
        // show processing state in window
        window.showWorking(config.windowX(), config.windowY(), activeLanguage);
        inFlightTask = executor.submit(() -> {
            try {
                byte[] wav = session.finish();
                if (token != sessionToken.get()) {
                    state.set(State.IDLE);
                    showCancelledAndHide();
                    return;
                }
                String text = client.transcribe(config, wav, activeLanguage);
                if (text.isBlank()) {
                    fail("Workers AI вернул пустой текст.");
                    return;
                }
                if (token != sessionToken.get()) {
                    state.set(State.IDLE);
                    showCancelledAndHide();
                    return;
                }
                // hide floating window so the active application regains focus
                window.hide();
                try {
                    Thread.sleep(80);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                // send Escape to close possible search/replace panels (VSCode, browsers)
                try {
                    java.awt.Robot escRobot = new java.awt.Robot();
                    escRobot.setAutoDelay(10);
                    escRobot.keyPress(java.awt.event.KeyEvent.VK_ESCAPE);
                    escRobot.keyRelease(java.awt.event.KeyEvent.VK_ESCAPE);
                } catch (Exception ignored) {
                }
                try {
                    Thread.sleep(120);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                System.out.println("[stt] Transcribed text: " + shortenForNotification(text));
                System.out.flush();
                textOutputService.insert(text, config.outputMode());
                System.out.println("[stt] Inserted text into active window");
                System.out.flush();
                // do not show result window — just keep the text pasted
                state.set(State.IDLE);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                showCancelledAndHide();
            } catch (Exception exception) {
                fail(exception.getMessage());
            } finally {
                inFlightTask = null;
            }
        });
    }

    private void fail(String message) {
        state.set(State.IDLE);
        window.showError(config.windowX(), config.windowY(), message == null ? "Неизвестная ошибка" : message);
    }

    private void showCancelledAndHide() {
        window.showCancelled(config.windowX(), config.windowY());
        executor.submit(() -> {
            try {
                Thread.sleep(1200);
                window.hide();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private AppConfig reloadConfig() {
        try {
            return configManager.load();
        } catch (IOException exception) {
            throw new IllegalStateException(exception.getMessage(), exception);
        }
    }

    private void saveWindowPosition(int x, int y) {
        executor.submit(() -> {
            try {
                config = configManager.updatePosition(x, y);
            } catch (IOException ignored) {
            }
        });
    }

    private String shortenForNotification(String text) {
        String normalized = text.replace('\n', ' ').trim();
        if (normalized.length() <= 90) {
            return normalized;
        }
        return normalized.substring(0, 87) + "...";
    }

    private enum State {
        IDLE,
        RECORDING,
        PROCESSING
    }
}

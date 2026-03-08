package pro.kaleert.stt;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AudioRecorder {
    private final int sampleRate;

    public AudioRecorder(int sampleRate) {
        this.sampleRate = sampleRate;
    }

    public RecordingSession start() throws LineUnavailableException {
        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        TargetDataLine line = (TargetDataLine) AudioSystem.getLine(info);
        line.open(format);
        line.start();
        return new RecordingSession(line, format);
    }

    public static final class RecordingSession implements AutoCloseable {
        private final TargetDataLine line;
        private final AudioFormat format;
        private final AtomicBoolean closed = new AtomicBoolean();
        private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        private final Thread captureThread;

        private RecordingSession(TargetDataLine line, AudioFormat format) {
            this.line = line;
            this.format = format;
            this.captureThread = Thread.ofPlatform()
                    .name("audio-capture")
                    .start(this::captureLoop);
        }

        public byte[] finish() {
            close();
            try {
                captureThread.join();
                byte[] raw = pcm.toByteArray();
                ByteArrayOutputStream wav = new ByteArrayOutputStream();
                try (AudioInputStream inputStream =
                             new AudioInputStream(new ByteArrayInputStream(raw), format, raw.length / format.getFrameSize())) {
                    AudioSystem.write(inputStream, AudioFileFormat.Type.WAVE, wav);
                }
                return wav.toByteArray();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while finishing recording", exception);
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot encode WAV", exception);
            }
        }

        @Override
        public void close() {
            if (closed.compareAndSet(false, true)) {
                line.stop();
                line.close();
            }
        }

        private void captureLoop() {
            byte[] buffer = new byte[4096];
            while (!closed.get()) {
                int read = line.read(buffer, 0, buffer.length);
                if (read > 0) {
                    pcm.write(buffer, 0, read);
                }
            }
        }
    }
}

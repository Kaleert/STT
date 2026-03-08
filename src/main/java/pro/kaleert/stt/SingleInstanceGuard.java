package pro.kaleert.stt;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;

public final class SingleInstanceGuard implements AutoCloseable {
    private final FileChannel channel;
    private final FileLock lock;

    private SingleInstanceGuard(FileChannel channel, FileLock lock) {
        this.channel = channel;
        this.lock = lock;
    }

    public static SingleInstanceGuard tryAcquire() throws IOException {
        Files.createDirectories(AppConfig.configDir());
        FileChannel channel = FileChannel.open(
                AppConfig.lockPath(),
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE
        );
        FileLock lock = channel.tryLock();
        if (lock == null) {
            channel.close();
            return null;
        }
        return new SingleInstanceGuard(channel, lock);
    }

    @Override
    public void close() throws IOException {
        lock.release();
        channel.close();
    }
}

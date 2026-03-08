package pro.kaleert.stt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.SocketAddress;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public final class DaemonServer implements AutoCloseable {
    private final ServerSocketChannel server;
    private final CommandHandler commandHandler;
    private volatile boolean running = true;
    private Thread acceptThread;

    public DaemonServer(CommandHandler commandHandler) throws IOException {
        this.commandHandler = commandHandler;
        Files.createDirectories(AppConfig.configDir());
        Files.deleteIfExists(AppConfig.socketPath());
        SocketAddress address = UnixDomainSocketAddress.of(AppConfig.socketPath());
        server = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
        server.bind(address);
    }

    public void start() {
        acceptThread = Thread.ofPlatform().name("daemon-ipc").start(this::acceptLoop);
    }

    @Override
    public void close() throws IOException {
        running = false;
        server.close();
        Files.deleteIfExists(AppConfig.socketPath());
    }

    public static boolean sendCommand(String command) {
        if (!Files.exists(AppConfig.socketPath())) {
            return false;
        }

        try (SocketChannel socketChannel = SocketChannel.open(UnixDomainSocketAddress.of(AppConfig.socketPath()));
             Writer writer = new OutputStreamWriter(Channels.newOutputStream(socketChannel), StandardCharsets.UTF_8)) {
            writer.write(command + "\n");
            writer.flush();
            return true;
        } catch (IOException exception) {
            return false;
        }
    }

    private void acceptLoop() {
        while (running) {
            try (SocketChannel client = server.accept();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(Channels.newInputStream(client), StandardCharsets.UTF_8))) {
                String command = reader.readLine();
                if (command != null && !command.isBlank()) {
                    commandHandler.handle(command.trim().toLowerCase());
                }
            } catch (IOException exception) {
                if (running) {
                    break;
                }
            }
        }
    }

    @FunctionalInterface
    public interface CommandHandler {
        void handle(String command);
    }
}

package algoduel.net;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * One open connection to the other player. Sends and receives lines.
 * Receiving runs in its own thread: every line goes to the listener, and when the connection
 * ends (the other player closed it, or the network broke) "onClosed" is called once.
 */
public final class NetSession implements AutoCloseable {

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;
    private volatile boolean closed;

    NetSession(Socket socket) throws IOException {
        this.socket = socket;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    /** Sends one line. Safe to call from several threads. */
    public synchronized void send(String line) {
        if (!closed) {
            out.println(line);
            if (out.checkError()) { // PrintWriter hides exceptions; this tells if the write failed
                close();
            }
        }
    }

    /** Reads one line, at most Protocol.MAX_LINE characters. Returns null at the end of the stream. */
    String readLine() throws IOException {
        StringBuilder line = new StringBuilder();
        int c;
        while ((c = in.read()) >= 0) {
            if (c == '\n') {
                return line.toString().trim();
            }
            if (line.length() >= Protocol.MAX_LINE) {
                throw new IOException("Line is too long");
            }
            line.append((char) c);
        }
        return line.isEmpty() ? null : line.toString().trim();
    }

    /** Starts the receiving thread. Call once. */
    public void listen(Consumer<String> onLine, Runnable onClosed) {
        Thread reader = new Thread(() -> {
            try {
                socket.setSoTimeout(0); // after the login a quiet opponent is normal (thinking)
                String line;
                while (!closed && (line = readLine()) != null) {
                    if (!line.isEmpty()) {
                        onLine.accept(line);
                    }
                }
            } catch (IOException e) {
                // the connection broke: handled below like a normal end
            } finally {
                close();
                onClosed.run();
            }
        }, "algoduel-net-reader");
        reader.setDaemon(true);
        reader.start();
    }

    public boolean isClosed() {
        return closed;
    }

    @Override
    public void close() {
        closed = true;
        try {
            socket.close(); // also ends the blocked read in the reader thread
        } catch (IOException e) {
            // already closed
        }
    }

    Socket socket() {
        return socket;
    }
}

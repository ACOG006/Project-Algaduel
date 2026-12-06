package algoduel.net;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.function.Consumer;

/**
 * The local server of the player who hosts a game. It waits for ONE guest to log in with the PIN.
 * A guest with a wrong PIN or a bad nickname is refused and the host keeps waiting.
 *
 * The waiting runs in a background thread, so the window stays responsive. Call cancel() to stop waiting.
 */
public final class GameHost {

    /** What the host learns when a guest has logged in. */
    public record Guest(NetSession session, String nick) {
    }

    private final String game;
    private final int hostSide;
    private final String hostNick;
    private final String pin;
    private final int seconds;
    private final SecureRandom random = new SecureRandom();
    private volatile ServerSocket server;
    private volatile boolean cancelled;
    private volatile int localPort;

    /**
     * @param game     "chess" or "checkers"
     * @param hostSide 0 = the host plays white, 1 = black
     * @param seconds  time for each player, 0 = no clock; the guest gets this value at login
     */
    public GameHost(String game, int hostSide, String hostNick, String pin, int seconds) {
        if (!Protocol.validNick(hostNick) || !Protocol.validPin(pin) || (hostSide != 0 && hostSide != 1)
                || !Protocol.validSeconds(seconds)) {
            throw new IllegalArgumentException("Bad nickname, PIN, side or time");
        }
        this.seconds = seconds;
        this.game = game;
        this.hostSide = hostSide;
        this.hostNick = hostNick;
        this.pin = pin;
    }

    /**
     * Opens the port and waits in a background thread. "port" 0 means any free port (used by tests).
     * Throws IOException at once if the port cannot be opened (for example it is already used).
     * The listener methods are called from the background thread.
     */
    public void start(int port, Consumer<Guest> onGuest, Consumer<String> onFailed) throws IOException {
        ServerSocket opened = new ServerSocket();
        opened.setReuseAddress(true);
        try {
            opened.bind(new InetSocketAddress(port)); // all network cards: Wi-Fi, hotspot, Bluetooth PAN
        } catch (IOException e) {
            opened.close();
            throw e;
        }
        server = opened;
        localPort = opened.getLocalPort();
        Thread waiter = new Thread(() -> waitForGuest(opened, onGuest, onFailed), "algoduel-host");
        waiter.setDaemon(true);
        waiter.start();
    }

    public int port() {
        return localPort;
    }

    public void cancel() {
        cancelled = true;
        ServerSocket current = server;
        if (current != null) {
            try {
                current.close(); // ends accept()
            } catch (IOException e) {
                // already closed
            }
        }
    }

    private void waitForGuest(ServerSocket opened, Consumer<Guest> onGuest, Consumer<String> onFailed) {
        try (opened) {
            while (!cancelled) {
                Socket socket = opened.accept();
                Guest guest = tryLogin(socket);
                if (guest != null) {
                    onGuest.accept(guest);
                    return; // one guest is enough; the port is closed by try-with-resources
                }
            }
        } catch (IOException e) {
            if (!cancelled) {
                onFailed.accept(String.valueOf(e.getMessage()));
            }
        }
    }

    /** The login talk. Returns the guest, or null if the guest was refused (the socket is closed then). */
    private Guest tryLogin(Socket socket) {
        NetSession session = null;
        try {
            socket.setSoTimeout(Protocol.LOGIN_TIMEOUT_MS); // a silent client must not block the host
            session = new NetSession(socket);
            byte[] bytes = new byte[16];
            random.nextBytes(bytes);
            String nonce = HexFormat.of().formatHex(bytes);
            session.send("HELLO " + nonce + " " + game + " " + (1 - hostSide) + " " + hostNick + " " + seconds);

            String[] parts = String.valueOf(session.readLine()).split(" ");
            boolean good = parts.length == 3 && parts[0].equals("LOGIN") && Protocol.validNick(parts[1])
                    && Protocol.sameProof(Protocol.proof(nonce, pin), parts[2]);
            if (!good) {
                session.send("DENIED");
                session.close();
                return null;
            }
            session.send("OK");
            return new Guest(session, parts[1]);
        } catch (IOException e) {
            if (session != null) {
                session.close();
            } else {
                try {
                    socket.close();
                } catch (IOException ignored) {
                    // nothing more to do
                }
            }
            return null;
        }
    }
}

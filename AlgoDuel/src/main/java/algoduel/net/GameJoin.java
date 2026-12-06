package algoduel.net;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/** The guest side: connects to a host and logs in with a nickname and the PIN. */
public final class GameJoin {

    /** What the guest learns after a good login. */
    public record Joined(NetSession session, String game, int mySide, String hostNick, int seconds) {
    }

    private static final int CONNECT_TIMEOUT_MS = 5_000;

    private GameJoin() {
    }

    private static boolean isSeconds(String text) {
        return text.matches("\\d{1,4}") && Protocol.validSeconds(Integer.parseInt(text));
    }

    /**
     * Blocks until logged in, so call it from a background thread.
     * @throws IOException with a short reason if the host cannot be reached or the login was refused
     */
    public static Joined connect(String address, int port, String nick, String pin) throws IOException {
        if (!Protocol.validNick(nick) || !Protocol.validPin(pin) || !Protocol.validPort(port)
                || address == null || address.isBlank()) {
            throw new IllegalArgumentException("Bad address, port, nickname or PIN");
        }
        Socket socket = new Socket();
        NetSession session = null;
        try {
            socket.connect(new InetSocketAddress(address.trim(), port), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(Protocol.LOGIN_TIMEOUT_MS);
            session = new NetSession(socket);

            String[] hello = String.valueOf(session.readLine()).split(" ");
            if (hello.length != 6 || !hello[0].equals("HELLO") || !Protocol.validNick(hello[4])
                    || !(hello[3].equals("0") || hello[3].equals("1")) || !isSeconds(hello[5])) {
                throw new IOException("This is not an AlgoDuel host");
            }
            session.send("LOGIN " + nick + " " + Protocol.proof(hello[1], pin));
            if (!"OK".equals(session.readLine())) {
                throw new LoginRefusedException();
            }
            return new Joined(session, hello[2], Integer.parseInt(hello[3]), hello[4], Integer.parseInt(hello[5]));
        } catch (IOException | RuntimeException e) {
            if (session != null) {
                session.close();
            } else {
                socket.close();
            }
            throw e;
        }
    }
}
